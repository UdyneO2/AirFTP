//! Antarmuka Android dengan egui. Semua aksi dikirim ke Kotlin lewat antrean string.

use crate::state::State;
use airftp_core::i18n::{self, tr};
use airftp_core::model::Entry;
use airftp_core::{
    base_name, fmt_date, fmt_eta, fmt_size, folder_title, is_image_ext, lower_ext, qr,
    tail_ellipsis, url_encode,
};
use egui::{
    Align, Button, Color32, Context, CornerRadius, Direction, Frame, Layout, Margin, Pos2,
    RichText, ScrollArea, Sense, Stroke, Ui, Vec2,
};

const OK_LIGHT: Color32 = Color32::from_rgb(36, 138, 61);
const WARN: Color32 = Color32::from_rgb(180, 85, 0);
const ERR: Color32 = Color32::from_rgb(215, 0, 21);
const OK_DARK: Color32 = Color32::from_rgb(48, 209, 88);

#[derive(Clone)]
pub struct CtxMenu {
    pub pos: Pos2,
    pub blank: bool,
}

pub struct UiState {
    pub grid: bool,
    pub fm_tabs: Vec<String>,
    pub fm_cur: usize,
    pub fm_wait: String,
    pub fm_wait_frames: i32,
    pub show_qr: bool,
    pub last_dark: Option<bool>,
    pub ctx: Option<CtxMenu>,
    pub hdr_menu: bool,
    pub pv_zoom: f32,
    pub pv_pan: Vec2,
    pub pv_drag_start: Option<Pos2>,
    pub pv_drag_last: Option<Pos2>,
}

impl Default for UiState {
    fn default() -> Self {
        UiState {
            grid: false,
            fm_tabs: vec![String::new()],
            fm_cur: 0,
            fm_wait: String::new(),
            fm_wait_frames: 0,
            show_qr: false,
            last_dark: None,
            ctx: None,
            hdr_menu: false,
            pv_zoom: 1.0,
            pv_pan: Vec2::ZERO,
            pv_drag_start: None,
            pv_drag_last: None,
        }
    }
}

const PRESETS: &[(&str, &str)] = &[
    ("Internal", "/sdcard"),
    ("Download", "/sdcard/Download"),
    ("DCIM", "/sdcard/DCIM"),
    ("Pictures", "/sdcard/Pictures"),
    ("Data", "/sdcard/Android/data"),
    ("OBB", "/sdcard/Android/obb"),
    ("AirFTP", "/sdcard/AirFTP"),
];

const VERSION: &str = "v1.2";

fn accent(dark: bool) -> Color32 {
    if dark {
        Color32::from_rgb(10, 132, 255)
    } else {
        Color32::from_rgb(0, 122, 255)
    }
}

fn ok_color(dark: bool) -> Color32 {
    if dark {
        OK_DARK
    } else {
        OK_LIGHT
    }
}

fn err_color(dark: bool) -> Color32 {
    if dark {
        Color32::from_rgb(255, 105, 97)
    } else {
        ERR
    }
}

pub fn apply_theme(ctx: &Context, dark: bool) {
    let mut v = if dark {
        egui::Visuals::dark()
    } else {
        egui::Visuals::light()
    };
    let acc = accent(dark);
    v.selection.bg_fill = acc.linear_multiply(0.35);
    v.selection.stroke = Stroke::new(1.0_f32, acc);
    v.widgets.hovered.bg_stroke = Stroke::new(1.0_f32, acc);
    v.window_corner_radius = CornerRadius::same(16);
    v.menu_corner_radius = CornerRadius::same(16);
    ctx.set_visuals(v);
    ctx.style_mut(|st| {
        st.spacing.item_spacing = egui::vec2(8.0, 8.0);
        st.spacing.button_padding = egui::vec2(10.0, 6.0);
        st.spacing.scroll.bar_width = 4.0;
    });
}

fn act(acts: &mut Vec<String>, a: impl Into<String>) {
    acts.push(a.into());
}

/// Isi placeholder `%d` / `%s` pada template terjemahan, berurutan.
fn fill(template: &str, args: &[&str]) -> String {
    let mut out = String::new();
    let mut idx = 0usize;
    let mut chars = template.chars().peekable();
    while let Some(c) = chars.next() {
        if c == '%' {
            if let Some(&n) = chars.peek() {
                if n == 'd' || n == 's' {
                    chars.next();
                    if let Some(a) = args.get(idx) {
                        out.push_str(a);
                        idx += 1;
                    } else {
                        out.push('%');
                        out.push(n);
                    }
                    continue;
                }
            }
        }
        out.push(c);
    }
    out
}

fn dim_label(ui: &mut Ui, text: impl Into<String>) {
    ui.label(RichText::new(text).weak());
}

fn h2(ui: &mut Ui, dark: bool, text: &str) {
    ui.add_space(8.0);
    ui.label(RichText::new(text).strong().size(14.0).color(if dark {
        Color32::from_gray(160)
    } else {
        Color32::from_gray(105)
    }));
}

fn sel_indices(v: &[Entry]) -> String {
    let mut out = String::new();
    for (i, e) in v.iter().enumerate() {
        if e.sel {
            if !out.is_empty() {
                out.push(',');
            }
            out.push_str(&i.to_string());
        }
    }
    out
}

fn count_sel(v: &[Entry]) -> usize {
    v.iter().filter(|e| e.sel).count()
}

fn size_sel_items(v: &[airftp_core::model::Item]) -> i64 {
    v.iter().filter(|x| x.sel).map(|x| x.size).sum()
}

fn idx_sel_items(v: &[airftp_core::model::Item]) -> String {
    let mut out = String::new();
    for (i, e) in v.iter().enumerate() {
        if e.sel {
            if !out.is_empty() {
                out.push(',');
            }
            out.push_str(&i.to_string());
        }
    }
    out
}

fn progress_block(ui: &mut Ui, busy: bool, done: i64, total: i64, speed: f64, cur: &str) {
    if !(busy || total > 0) {
        return;
    }
    let pct = if total > 0 {
        (done as f64 / total as f64).clamp(0.0, 1.0) as f32
    } else {
        0.0
    };
    ui.add(egui::ProgressBar::new(pct));
    if !cur.is_empty() {
        ui.label(tr(cur));
    }
    let eta = if speed > 1.0 {
        (total - done) as f64 / speed
    } else {
        -1.0
    };
    let tail = if busy { fmt_eta(eta) } else { tr("selesai") };
    ui.label(format!(
        "{} / {} | {}/s | ETA {}",
        fmt_size(done as f64),
        fmt_size(total as f64),
        fmt_size(speed),
        tail
    ));
}

fn quick_access(
    ui: &mut Ui,
    s: &mut State,
    dark: bool,
    prefix: &str,
    cur_path: &str,
    allow_pin: bool,
    acts: &mut Vec<String>,
) {
    let acc = accent(dark);
    ui.horizontal_wrapped(|ui| {
        for (label, path) in PRESETS {
            let on = cur_path == *path;
            let mut b = Button::new(*label);
            if on {
                b = b.fill(acc).stroke(Stroke::new(1.0_f32, acc));
            }
            if ui.add(b).clicked() {
                act(acts, format!("{}|GO|{}", prefix, path));
            }
        }
        for (i, bm) in s.bookmarks.clone().iter().enumerate() {
            let on = cur_path == bm;
            let label = format!("{}##bm{}{}", tail_ellipsis(base_name(bm), 14), prefix, i);
            let mut b = Button::new(label);
            if on {
                b = b.fill(acc).stroke(Stroke::new(1.0_f32, acc));
            }
            if ui.add(b).clicked() {
                act(acts, format!("{}|GO|{}", prefix, bm));
            }
        }
        if allow_pin {
            let is_bm = s.bookmarks.iter().any(|b| b == cur_path);
            let label = if is_bm {
                tr("Lepas sematan")
            } else {
                tr("Sematkan folder ini")
            };
            if ui.button(label).clicked() {
                act(acts, format!("BM|{}", cur_path));
            }
        }
    });
}

fn fm_tab_sync(s: &mut State, us: &mut UiState) {
    if us.fm_cur >= us.fm_tabs.len() {
        us.fm_cur = 0;
    }
    if us.fm_wait_frames > 0 {
        us.fm_wait_frames -= 1;
        if us.fm_wait_frames == 0 {
            us.fm_wait.clear();
        }
    }
    if !us.fm_wait.is_empty() && s.fm_path == us.fm_wait {
        us.fm_wait.clear();
    }
    if us.fm_wait.is_empty() && !s.fm_path.is_empty() {
        us.fm_tabs[us.fm_cur] = s.fm_path.clone();
    }
}

fn fm_go_tab(s: &State, us: &mut UiState, i: usize, acts: &mut Vec<String>) {
    us.fm_cur = i;
    if us.fm_tabs[i].is_empty() {
        us.fm_tabs[i] = s.fm_path.clone();
    } else if us.fm_tabs[i] != s.fm_path {
        us.fm_wait = us.fm_tabs[i].clone();
        us.fm_wait_frames = 90;
        act(acts, format!("FM|GO|{}", us.fm_tabs[i]));
    }
}

fn tab_chips(ui: &mut Ui, s: &State, us: &mut UiState, dark: bool, acts: &mut Vec<String>) {
    if us.fm_tabs.len() < 2 {
        return;
    }
    let acc = accent(dark);
    ui.horizontal_wrapped(|ui| {
        for i in 0..us.fm_tabs.len() {
            let on = i == us.fm_cur;
            let label = folder_title(&us.fm_tabs[i]);
            let mut b = Button::new(RichText::new(label).color(if on {
                Color32::WHITE
            } else {
                ui.visuals().text_color()
            }));
            if on {
                b = b.fill(acc);
            }
            if ui.add(b).clicked() && !on {
                fm_go_tab(s, us, i, acts);
            }
        }
    });
}

// ---------- Halaman file manager ----------

fn draw_files(ui: &mut Ui, s: &mut State, us: &mut UiState, dark: bool, acts: &mut Vec<String>) {
    fm_tab_sync(s, us);
    tab_chips(ui, s, us, dark, acts);
    ui.add_space(2.0);

    // Kolom cari.
    let has = !s.fm_filter.is_empty();
    let label = if has {
        fill(&tr("Cari: %s (hapus)"), &[&s.fm_filter])
    } else {
        tr("Cari")
    };
    if ui
        .add_sized([ui.available_width(), 38.0], Button::new(label))
        .clicked()
    {
        act(acts, if has { "FM|FINDX" } else { "FM|FIND" });
    }

    egui::CollapsingHeader::new(tr("Akses cepat"))
        .default_open(false)
        .show(ui, |ui| {
            quick_access(ui, s, dark, "FM", &s.fm_path.clone(), true, acts);
        });

    let n_sel = count_sel(&s.fm);
    ui.horizontal(|ui| {
        ui.label(
            RichText::new(if s.fm_filter.is_empty() {
                tr("Isi folder")
            } else {
                tr("Hasil pencarian")
            })
            .strong(),
        );
        ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
            dim_label(ui, fill(&tr("%d item"), &[&s.fm.len().to_string()]));
        });
    });

    let footer = if s.m_busy || s.m_total > 0 {
        150.0
    } else {
        10.0
    };
    let h = (ui.available_height() - footer).max(120.0);
    ScrollArea::vertical()
        .id_salt("fm_list")
        .max_height(h)
        .auto_shrink([false, false])
        .show(ui, |ui| {
            if !s.fm_err.is_empty() {
                ui.colored_label(err_color(dark), tr(&s.fm_err));
            } else if s.fm.is_empty() {
                dim_label(
                    ui,
                    if s.fm_filter.is_empty() {
                        tr("Folder ini kosong.")
                    } else {
                        tr("Tidak ada yang cocok dengan pencarian.")
                    },
                );
            }

            if us.grid {
                ui.horizontal_wrapped(|ui| {
                    let n = s.fm.len();
                    for i in 0..n {
                        let (name, dir, is_sel, size) =
                            (s.fm[i].name.clone(), s.fm[i].dir, s.fm[i].sel, s.fm[i].size);
                        let icon = if dir { "[D]" } else { file_tag(&name) };
                        let sub = if dir {
                            String::new()
                        } else {
                            fmt_size(size as f64)
                        };
                        let text = format!("{}\n{}\n{}", icon, tail_ellipsis(&name, 22), sub);
                        let mut b = Button::new(text);
                        if is_sel {
                            b = b
                                .fill(accent(dark).linear_multiply(0.35))
                                .stroke(Stroke::new(1.0_f32, accent(dark)));
                        }
                        let resp = ui.add_sized([104.0, 86.0], b);
                        if resp.long_touched() || resp.secondary_clicked() {
                            if !s.fm[i].sel {
                                for e in s.fm.iter_mut() {
                                    e.sel = false;
                                }
                                s.fm[i].sel = true;
                            }
                            us.ctx = Some(CtxMenu {
                                pos: resp.interact_pointer_pos().unwrap_or(Pos2::ZERO),
                                blank: false,
                            });
                            act(acts, "HAPTIC");
                        } else if resp.clicked() {
                            if dir && count_sel(&s.fm) == 0 {
                                act(acts, format!("FM|OPEN|{}", i));
                            } else {
                                s.fm[i].sel = !s.fm[i].sel;
                            }
                        }
                    }
                });
            } else {
                let n = s.fm.len();
                for i in 0..n {
                    let dir = s.fm[i].dir;
                    let name = s.fm[i].name.clone();
                    let size = s.fm[i].size;
                    let mtime = s.fm[i].mtime;
                    let mut sel_now = s.fm[i].sel;
                    let mut toggle = false;
                    let mut open = false;
                    let mut long = false;
                    let mut pos = Pos2::ZERO;
                    ui.horizontal(|ui| {
                        if ui.checkbox(&mut sel_now, "").changed() {
                            toggle = true;
                        }
                        let tag = if dir { "[D]" } else { file_tag(&name) };
                        let mut info = if dir {
                            String::new()
                        } else {
                            fmt_size(size as f64)
                        };
                        if mtime > 0 {
                            if !info.is_empty() {
                                info.push_str("   ");
                            }
                            info.push_str(&fmt_date(mtime));
                        }
                        let label = format!("{} {}   {}", tag, tail_ellipsis(&name, 40), info);
                        let resp = ui.selectable_label(s.fm[i].sel, label);
                        if resp.clicked() {
                            if dir && count_sel(&s.fm) == 0 {
                                open = true;
                            } else {
                                toggle = true;
                            }
                        }
                        if resp.long_touched() || resp.secondary_clicked() {
                            long = true;
                            pos = resp.interact_pointer_pos().unwrap_or(Pos2::ZERO);
                        }
                    });
                    if toggle {
                        s.fm[i].sel = !s.fm[i].sel;
                    }
                    if open {
                        act(acts, format!("FM|OPEN|{}", i));
                    }
                    if long {
                        if !s.fm[i].sel {
                            for e in s.fm.iter_mut() {
                                e.sel = false;
                            }
                            s.fm[i].sel = true;
                        }
                        us.ctx = Some(CtxMenu { pos, blank: false });
                        act(acts, "HAPTIC");
                    }
                    if !dir {
                        let _ = name;
                    }
                    ui.separator();
                }
            }
            // Area kosong di bawah daftar: tekan lama membuka menu latar.
            let rest = ui.available_height().max(36.0);
            let (rect, resp) =
                ui.allocate_exact_size(Vec2::new(ui.available_width(), rest), Sense::click());
            if resp.long_touched() || resp.secondary_clicked() {
                us.ctx = Some(CtxMenu {
                    pos: resp.interact_pointer_pos().unwrap_or(rect.center()),
                    blank: true,
                });
                act(acts, "HAPTIC");
            }
        });

    if s.m_busy {
        if ui
            .add_sized([ui.available_width(), 42.0], Button::new(tr("BATALKAN")))
            .clicked()
        {
            act(acts, "FM_CANCEL");
        }
    }
    let cur = s.m_cur.clone();
    progress_block(ui, s.m_busy, s.m_done, s.m_total, s.m_speed, &cur);

    let _ = n_sel;
    ctx_menu_window(ui.ctx(), s, us, dark, acts);
}

fn file_tag(name: &str) -> &'static str {
    match lower_ext(name).as_str() {
        "apk" | "xapk" | "apks" | "apkm" => "[APK]",
        "jpg" | "jpeg" | "png" | "webp" | "gif" | "bmp" | "heic" | "heif" => "[IMG]",
        "mp4" | "mkv" | "mov" | "avi" | "webm" => "[VID]",
        "mp3" | "m4a" | "flac" | "wav" | "ogg" => "[AUD]",
        "zip" | "rar" | "7z" | "tar" | "gz" | "obb" => "[ZIP]",
        "pdf" => "[PDF]",
        "txt" | "md" | "json" | "xml" => "[TXT]",
        _ => "[FILE]",
    }
}

fn ctx_menu_window(
    ctx: &Context,
    s: &mut State,
    us: &mut UiState,
    dark: bool,
    acts: &mut Vec<String>,
) {
    let Some(menu) = us.ctx.clone() else {
        s.ctx_open = false;
        return;
    };
    let errc = err_color(dark);
    let mut close = false;
    let was_open = s.ctx_open;
    if s.ctx_close {
        s.ctx_close = false;
        us.ctx = None;
        s.ctx_open = false;
        return;
    }
    let screen = ctx.screen_rect();
    let pos = Pos2::new(
        menu.pos.x.min(screen.max.x - 230.0).max(6.0),
        menu.pos.y.min(screen.max.y - 300.0).max(6.0),
    );
    let resp = egui::Window::new("ctx_menu")
        .title_bar(false)
        .resizable(false)
        .collapsible(false)
        .fixed_pos(pos)
        .order(egui::Order::Foreground)
        .show(ctx, |ui| {
            ui.set_min_width(200.0);
            if menu.blank {
                if s.clip_count > 0 {
                    let l = tr("Tempel (%d)").replace("%d", &s.clip_count.to_string());
                    if ui.button(l).clicked() {
                        act(acts, "FM|PASTE");
                        close = true;
                    }
                }
                if ui.button(tr("Folder baru")).clicked() {
                    act(acts, "FM|NEW");
                    close = true;
                }
                if ui.button(tr("Semua")).clicked() {
                    for e in s.fm.iter_mut() {
                        e.sel = true;
                    }
                    close = true;
                }
                if ui.button(tr("Segarkan")).clicked() {
                    act(acts, "FM|REF");
                    close = true;
                }
            } else {
                let n_sel = count_sel(&s.fm);
                let n_file = s.fm.iter().filter(|e| e.sel && !e.dir).count();
                let one_idx = s.fm.iter().position(|e| e.sel);
                let one_dir = one_idx.map(|i| s.fm[i].dir).unwrap_or(false);
                let ext = one_idx
                    .filter(|_| n_sel == 1)
                    .map(|i| lower_ext(&s.fm[i].name))
                    .unwrap_or_default();
                let sel = sel_indices(&s.fm);
                if n_sel == 1 {
                    if one_dir {
                        if ui.button(tr("Buka folder")).clicked() {
                            act(acts, format!("FM|OPEN|{}", sel));
                            close = true;
                        }
                    } else {
                        if ui.button(tr("Buka")).clicked() {
                            act(acts, format!("FM|VIEW|{}", sel));
                            close = true;
                        }
                        if is_image_ext(&ext) && ui.button(tr("Pratinjau")).clicked() {
                            act(acts, format!("FM|PREVIEW|{}", sel));
                            close = true;
                        }
                        if (ext == "apk"
                            || ((ext == "xapk" || ext == "apks" || ext == "apkm") && s.shizuku))
                            && ui.button(tr("Pasang")).clicked()
                        {
                            act(acts, format!("FM|INSTALL|{}", sel));
                            close = true;
                        }
                        if ext == "zip" && s.shizuku && ui.button(tr("Ekstrak")).clicked() {
                            act(acts, format!("FM|UNZIP|{}", sel));
                            close = true;
                        }
                    }
                    ui.separator();
                }
                if n_sel > 0 {
                    if ui.button(tr("Salin")).clicked() {
                        act(acts, format!("FM|COPY|{}", sel));
                        close = true;
                    }
                    if ui.button(tr("Potong")).clicked() {
                        act(acts, format!("FM|CUT|{}", sel));
                        close = true;
                    }
                }
                if s.clip_count > 0 {
                    let l = tr("Tempel (%d)").replace("%d", &s.clip_count.to_string());
                    if ui.button(l).clicked() {
                        act(acts, "FM|PASTE");
                        close = true;
                    }
                }
                ui.separator();
                if n_sel == 1 && ui.button(tr("Ubah nama")).clicked() {
                    act(acts, format!("FM|REN|{}", sel));
                    close = true;
                }
                if n_sel > 0 && ui.button(RichText::new(tr("Hapus")).color(errc)).clicked() {
                    act(acts, format!("FM|DEL|{}", sel));
                    close = true;
                }
                ui.separator();
                if n_sel > 0 && s.shizuku && ui.button(tr("Arsipkan")).clicked() {
                    act(acts, format!("FM|ZIP|{}", sel));
                    close = true;
                }
                if n_file > 0 && n_file == n_sel && ui.button(tr("Bagikan")).clicked() {
                    act(acts, format!("FM|SHARE|{}", sel));
                    close = true;
                }
                if n_sel > 0 {
                    if ui.button(tr("Kirim")).clicked() {
                        act(acts, format!("FM|SEND|{}", sel));
                        close = true;
                    }
                    if ui.button(tr("Properti")).clicked() {
                        act(acts, format!("FM|PROP|{}", sel));
                        close = true;
                    }
                }
            }
        });
    if close {
        us.ctx = None;
        s.ctx_open = false;
        return;
    }
    s.ctx_open = true;
    if was_open {
        let rect = resp.map(|r| r.response.rect).unwrap_or(egui::Rect::NOTHING);
        let clicked_out = ctx.input(|i| {
            i.pointer.any_pressed()
                && i.pointer
                    .interact_pos()
                    .map_or(false, |p| !rect.contains(p))
        });
        if clicked_out || ctx.input(|i| i.key_pressed(egui::Key::Escape)) {
            us.ctx = None;
            s.ctx_open = false;
        }
    }
}

// ---------- Halaman backup aplikasi ----------

fn draw_apk(ui: &mut Ui, s: &mut State, dark: bool, acts: &mut Vec<String>) {
    let acc = accent(dark);
    let n = s.apps.iter().filter(|a| a.sel).count();
    ui.horizontal_wrapped(|ui| {
        if ui.button(tr("< Kembali ke file manager")).clicked() {
            s.apk_open = false;
        }
    });
    ui.label(RichText::new(tr("Backup aplikasi")).strong().color(acc));
    ui.add_enabled_ui(!s.a_busy, |ui| {
        ui.label(RichText::new(tr("Format backup")).weak());
        ui.horizontal_wrapped(|ui| {
            if ui.selectable_label(s.apk_fmt == 0, tr("XAPK (satu file)")).clicked() {
                s.apk_fmt = 0;
            }
            if ui.selectable_label(s.apk_fmt == 1, tr("APK + split (folder)")).clicked() {
                s.apk_fmt = 1;
            }
            ui.add_enabled_ui(s.apk_fmt == 0, |ui| {
                if ui.checkbox(&mut s.apk_obb, tr("Sertakan OBB game")).changed() {}
                if ui.checkbox(&mut s.apk_data, tr("Sertakan DATA game")).changed() {}
            });
        });
        if s.apk_fmt == 0 && s.apk_data {
            dim_label(ui, tr("DATA bisa sangat besar dan bukan bagian standar XAPK; hanya terbaca installer yang mendukungnya."));
        }
        dim_label(ui, fill(&tr("Tujuan: %s"), &[&tail_ellipsis(&s.xapk_dir, 48)]));
        ui.horizontal_wrapped(|ui| {
            let find_l = if s.apk_filter.is_empty() { tr("Cari...") } else { fill(&tr("Cari: %s (hapus)"), &[&s.apk_filter]) };
            if ui.button(find_l).clicked() {
                act(acts, if s.apk_filter.is_empty() { "APK|FIND" } else { "APK|FINDX" });
            }
            let sys_l = if s.apk_system { tr("Sembunyikan app sistem") } else { tr("Tampilkan app sistem") };
            if ui.button(sys_l).clicked() {
                s.apk_system = !s.apk_system;
                act(acts, format!("APK|SYS|{}", if s.apk_system { "1" } else { "0" }));
            }
            let all = n == s.apps.len() && n > 0;
            if ui.button(if all { tr("Batal pilih") } else { tr("Pilih semua") }).clicked() {
                for a in s.apps.iter_mut() {
                    a.sel = !all;
                }
            }
            if ui.button(tr("Segarkan")).clicked() {
                act(acts, "APK|REF");
            }
        });
    });

    let footer = if s.a_busy || s.a_total > 0 {
        200.0
    } else {
        110.0
    };
    let h = (ui.available_height() - footer).max(120.0);
    ScrollArea::vertical()
        .id_salt("apk_list")
        .max_height(h)
        .auto_shrink([false, false])
        .show(ui, |ui| {
            if s.apps.is_empty() {
                dim_label(ui, tr("Tidak ada aplikasi."));
            }
            for i in 0..s.apps.len() {
                let mut sel = s.apps[i].sel;
                let name = s.apps[i].name.clone();
                let sub = s.apps[i].sub.clone();
                let size = s.apps[i].size;
                let mut changed = false;
                ui.horizontal(|ui| {
                    if ui.checkbox(&mut sel, "").changed() {
                        changed = true;
                    }
                    let text = format!("{}   {}   ({})", name, sub, fmt_size(size as f64));
                    if ui.selectable_label(s.apps[i].sel, text).clicked() {
                        changed = true;
                    }
                });
                if changed {
                    s.apps[i].sel = !s.apps[i].sel;
                }
                ui.separator();
            }
        });

    dim_label(
        ui,
        fill(
            &tr("%d aplikasi  |  %d dipilih (%s)"),
            &[
                &s.apps.len().to_string(),
                &n.to_string(),
                &fmt_size(size_sel_items(&s.apps) as f64),
            ],
        ),
    );
    if !s.a_busy {
        let can = s.shizuku && n > 0;
        let label = if s.apk_fmt == 0 {
            tr("BACKUP %d APLIKASI KE XAPK").replace("%d", &n.to_string())
        } else {
            tr("BACKUP %d APLIKASI").replace("%d", &n.to_string())
        };
        let b = Button::new(RichText::new(label).color(Color32::WHITE)).fill(acc);
        if ui.add_enabled(can, b).clicked() {
            let flags = (s.apk_obb as i32) | ((s.apk_data as i32) << 1);
            let idx = idx_sel_items(&s.apps);
            act(acts, format!("APK_GO|{}|{}|{}", s.apk_fmt, flags, idx));
            s.a_busy = true;
            s.a_done = 0;
            s.a_total = 0;
            s.a_speed = 0.0;
            s.a_cur = "Menyiapkan...".into();
        }
    } else if ui
        .add_sized([ui.available_width(), 48.0], Button::new(tr("BATALKAN")))
        .clicked()
    {
        act(acts, "APK_CANCEL");
    }
    let cur = s.a_cur.clone();
    progress_block(ui, s.a_busy, s.a_done, s.a_total, s.a_speed, &cur);
}

// ---------- Halaman Wi-Fi ----------

fn draw_net(ui: &mut Ui, s: &mut State, us: &mut UiState, dark: bool, acts: &mut Vec<String>) {
    let acc = accent(dark);
    let okc = ok_color(dark);
    let warnc = WARN;

    // Pesan izin, terjemahkan per baris.
    let mut shown = String::new();
    for line in s.perm_msg.split('\n') {
        if !shown.is_empty() {
            shown.push('\n');
        }
        shown.push_str(&tr(line));
    }
    ui.horizontal(|ui| {
        let (rect, _) = ui.allocate_exact_size(Vec2::splat(14.0), Sense::hover());
        ui.painter()
            .circle_filled(rect.center(), 4.0, if s.perm_ok { okc } else { warnc });
        ui.colored_label(if s.perm_ok { okc } else { warnc }, shown);
    });
    if !s.perm_ok
        && ui
            .add_sized(
                [ui.available_width(), 44.0],
                Button::new(tr("Berikan izin / periksa ulang")),
            )
            .clicked()
    {
        act(acts, "NET_PERM");
    }
    if !s.shizuku {
        dim_label(ui, tr("Shizuku harus terhubung dulu."));
    }

    ui.add_enabled_ui(s.perm_ok && s.shizuku, |ui| {
        h2(ui, dark, &tr("Terima"));
        ui.horizontal(|ui| {
            let label = if s.listening {
                tr("Matikan Terima")
            } else {
                tr("Nyalakan Terima")
            };
            if ui.button(label).clicked() {
                act(acts, if s.listening { "RX_OFF" } else { "RX_ON" });
            }
            let state_l = if s.listening {
                tr("Terima AKTIF - terlihat oleh perangkat lain")
            } else {
                tr("Terima MATI")
            };
            ui.colored_label(
                if s.listening {
                    okc
                } else {
                    ui.visuals().weak_text_color()
                },
                state_l,
            );
        });
        let recv_show = if s.recv_dir.is_empty() {
            tr("(belum dipilih)")
        } else {
            s.recv_dir.clone()
        };
        ui.label(fill(&tr("Folder simpan: %s"), &[&recv_show]));
        ui.add_enabled_ui(!s.listening, |ui| {
            if ui.button(tr("Ubah folder simpan")).clicked() {
                act(acts, "BPURPOSE|2");
            }
        });
        let mut browse = s.allow_browse;
        if ui
            .checkbox(&mut browse, tr("Izinkan jelajah FTP ke /sdcard"))
            .changed()
        {
            s.allow_browse = browse;
            act(
                acts,
                format!("RX_BROWSE|{}", if browse { "1" } else { "0" }),
            );
        }

        if s.listening {
            ui.label(fill(&tr("Alamat: %s"), &[&s.addr]));
            ui.horizontal(|ui| {
                ui.label("PIN:");
                ui.label(RichText::new(&s.pin).size(28.0).strong().color(warnc));
            });
            let qr_label = if us.show_qr {
                tr("Sembunyikan QR")
            } else {
                tr("Tampilkan QR")
            };
            if ui.button(qr_label).clicked() {
                us.show_qr = !us.show_qr;
            }
            if us.show_qr {
                draw_qr(ui, s, dark);
            }
        }

        if s.rx_busy {
            let cur = s.rx_cur.clone();
            progress_block(ui, s.rx_busy, s.rx_done, s.rx_total, s.rx_speed, &cur);
            if ui
                .add_sized([ui.available_width(), 48.0], Button::new(tr("BATALKAN")))
                .clicked()
            {
                act(acts, "RX_CANCEL");
            }
        }

        h2(ui, dark, &tr("Perangkat aktif"));
        ui.horizontal_wrapped(|ui| {
            if ui.button(tr("Segarkan")).clicked() {
                act(acts, "NET_SCAN");
            }
            if ui.button(tr("IP manual")).clicked() {
                act(acts, "NET_MANUAL");
            }
            if ui.button(tr("Pindai QR")).clicked() {
                act(acts, "SCAN_QR");
            }
        });
        if s.peers.is_empty() {
            dim_label(
                ui,
                tr("Belum ada. Nyalakan Terima di perangkat lain (satu Wi-Fi)."),
            );
        } else {
            dim_label(ui, tr("Ketuk perangkat, lalu masukkan PIN dari layarnya."));
        }
        for (i, peer) in s.peers.clone().iter().enumerate() {
            if ui
                .add_sized(
                    [ui.available_width(), 40.0],
                    Button::new(format!("●  {}", peer)),
                )
                .clicked()
            {
                act(acts, format!("NET_PAIR|{}", i));
            }
        }

        if !s.targets.is_empty() {
            h2(ui, dark, &tr("Kirim"));
            let mut selected = 0;
            let mut failed = 0;
            ui.add_enabled_ui(!s.net_busy, |ui| {
                for i in 0..s.targets.len() {
                    let t = s.targets[i].clone();
                    if t.on {
                        selected += 1;
                    }
                    if t.state == 3 {
                        failed += 1;
                    }
                    ui.horizontal(|ui| {
                        let mut on = t.on;
                        if ui.checkbox(&mut on, "").changed() {
                            s.targets[i].on = on;
                            act(acts, format!("NET_TSEL|{}", i));
                        }
                        let nm = if i as i32 == s.target_active {
                            format!("{}  (FTP)", t.name)
                        } else {
                            t.name.clone()
                        };
                        if ui.selectable_label(false, nm).clicked() {
                            act(acts, format!("NET_ACTIVE|{}", i));
                        }
                        let st = match t.state {
                            1 => tr("Mengirim"),
                            2 => tr("Selesai"),
                            3 => tr("Gagal"),
                            _ => String::new(),
                        };
                        if !st.is_empty() {
                            let c = if t.state == 2 {
                                okc
                            } else if t.state == 3 {
                                err_color(dark)
                            } else {
                                acc
                            };
                            ui.colored_label(c, st);
                        }
                        if ui.button("x").clicked() {
                            act(acts, format!("NET_DISCONNECT|{}", i));
                        }
                    });
                }
            });
            dim_label(
                ui,
                tr("Centang perangkat yang dikirimi; ketuk nama untuk dipakai di tab FTP."),
            );
            ui.add_enabled_ui(!s.net_busy, |ui| {
                ui.horizontal_wrapped(|ui| {
                    if ui.button(format!("+ {}", tr("File / folder"))).clicked() {
                        act(acts, "BPURPOSE|1");
                    }
                    if ui.button(tr("Kosongkan")).clicked() {
                        s.send_list.clear();
                        act(acts, "NET_CLEAR");
                    }
                });
            });
            if s.send_list.is_empty() {
                dim_label(ui, tr("Belum ada file/folder dipilih."));
            }
            for it in s.send_list.iter().take(6) {
                ui.label(RichText::new(&it.name).size(13.0));
            }
            if s.send_list.len() > 6 {
                dim_label(
                    ui,
                    fill(
                        &tr("... dan %d lainnya"),
                        &[&(s.send_list.len() - 6).to_string()],
                    ),
                );
            }
            if !s.net_busy {
                let can = !s.send_list.is_empty() && selected > 0;
                let label = if selected > 1 {
                    fill(&tr("KIRIM KE %d PERANGKAT"), &[&selected.to_string()])
                } else {
                    tr("KIRIM SEKARANG")
                };
                let b = Button::new(RichText::new(label).color(Color32::WHITE)).fill(acc);
                if ui.add_enabled(can, b).clicked() {
                    act(acts, "NET_SEND");
                    s.net_busy = true;
                    s.net_done = 0;
                    s.net_total = 0;
                    s.net_speed = 0.0;
                    s.net_cur = "Menyiapkan...".into();
                }
                if failed > 0 && ui.button(tr("Ulangi yang gagal")).clicked() {
                    act(acts, "NET_RETRY");
                    s.net_busy = true;
                    s.net_done = 0;
                    s.net_total = 0;
                    s.net_speed = 0.0;
                    s.net_cur = "Menyiapkan...".into();
                }
            } else if ui
                .add_sized([ui.available_width(), 48.0], Button::new(tr("BATALKAN")))
                .clicked()
            {
                act(acts, "NET_CANCEL");
            }
        }
    });

    let cur = s.net_cur.clone();
    progress_block(ui, s.net_busy, s.net_done, s.net_total, s.net_speed, &cur);
    ui.add_space(16.0);
}

fn draw_qr(ui: &mut Ui, s: &State, dark: bool) {
    let Some(c) = s.addr.rfind(':') else { return };
    let url = format!(
        "airftp://pair?h={}&p={}&pin={}&n={}",
        &s.addr[..c],
        &s.addr[c + 1..],
        s.pin,
        url_encode(&s.dev_name)
    );
    let mat = qr::encode(&url);
    let n = mat.len();
    if n == 0 {
        dim_label(ui, tr("QR tidak bisa dibuat."));
        return;
    }
    let quiet = 3usize;
    let avail = ui.available_width().min(240.0);
    let cell = (avail / (n + 2 * quiet) as f32).floor().max(2.0);
    let side = cell * (n + 2 * quiet) as f32;
    let (rect, _) = ui.allocate_exact_size(Vec2::splat(side), Sense::hover());
    let p = ui.painter();
    p.rect_filled(rect, 0.0, Color32::WHITE);
    for (y, row) in mat.iter().enumerate() {
        for (x, &on) in row.iter().enumerate() {
            if on {
                let p0 = rect.min + Vec2::new((x + quiet) as f32 * cell, (y + quiet) as f32 * cell);
                p.rect_filled(
                    egui::Rect::from_min_size(p0, Vec2::splat(cell)),
                    0.0,
                    Color32::BLACK,
                );
            }
        }
    }
    dim_label(
        ui,
        tr("Pindai dengan kamera di perangkat pengirim; AirFTP terbuka dan memasangkan otomatis."),
    );
    let _ = dark;
}

// ---------- Halaman FTP ----------

fn draw_pane(
    ui: &mut Ui,
    s: &mut State,
    us: &mut UiState,
    idx: usize,
    h: f32,
    dark: bool,
    acts: &mut Vec<String>,
) {
    let acc = accent(dark);
    let is_active = s.active == idx;
    let stroke = if is_active {
        Stroke::new(2.0_f32, acc)
    } else {
        Stroke::new(1.0_f32, ui.visuals().widgets.noninteractive.bg_stroke.color)
    };
    Frame::group(ui.style()).stroke(stroke).show(ui, |ui| {
        ui.set_min_height(h);
        if idx == 0 {
            ui.label(RichText::new(tr("HP ini")).strong().color(acc));
        } else {
            ui.horizontal_wrapped(|ui| {
                if ui
                    .selectable_label(!s.panes[1].remote, tr("HP ini"))
                    .clicked()
                {
                    act(acts, "FP|1|SRC|0");
                }
                let remote_label = if s.paired_name.is_empty() {
                    tr("Perangkat lain")
                } else {
                    tail_ellipsis(&s.paired_name, 14)
                };
                if ui
                    .add_enabled(!s.paired_name.is_empty(), Button::new(remote_label))
                    .clicked()
                {
                    act(acts, "FP|1|SRC|1");
                }
            });
        }
        dim_label(ui, tail_ellipsis(&s.panes[idx].path, 34));
        if idx == 1 && s.paired_name.is_empty() && !s.panes[1].remote {
            dim_label(ui, tr("Pairing dulu di tab Wi-Fi."));
        }
        if !s.panes[idx].err.is_empty() {
            ui.colored_label(err_color(dark), &s.panes[idx].err);
        }
        let list_h = (h - 90.0).max(80.0);
        ScrollArea::vertical()
            .id_salt(("pane", idx))
            .max_height(list_h)
            .auto_shrink([false, false])
            .show(ui, |ui| {
                if s.panes[idx].entries.is_empty() && s.panes[idx].err.is_empty() {
                    dim_label(ui, tr("Kosong"));
                }
                for r in 0..s.panes[idx].entries.len() {
                    let e_dir = s.panes[idx].entries[r].dir;
                    let name = s.panes[idx].entries[r].name.clone();
                    let size = s.panes[idx].entries[r].size;
                    let mut sel = s.panes[idx].entries[r].sel;
                    let mut toggle = false;
                    let mut open = false;
                    let mut clicked_row = false;
                    ui.horizontal(|ui| {
                        if ui.checkbox(&mut sel, "").changed() {
                            toggle = true;
                            clicked_row = true;
                        }
                        let tag = if e_dir { "[D]" } else { file_tag(&name) };
                        let text = if e_dir {
                            format!("{} {}", tag, tail_ellipsis(&name, 26))
                        } else {
                            format!(
                                "{} {}  {}",
                                tag,
                                tail_ellipsis(&name, 24),
                                fmt_size(size as f64)
                            )
                        };
                        if ui
                            .selectable_label(s.panes[idx].entries[r].sel, text)
                            .clicked()
                        {
                            clicked_row = true;
                            if e_dir {
                                open = true;
                            } else {
                                toggle = true;
                            }
                        }
                    });
                    if clicked_row {
                        s.active = idx;
                    }
                    if toggle {
                        s.panes[idx].entries[r].sel = !s.panes[idx].entries[r].sel;
                    }
                    if open {
                        act(acts, format!("FP|{}|OPEN|{}", idx, r));
                    }
                }
            });
        let _ = us;
    });
}

fn draw_ftp(ui: &mut Ui, s: &mut State, us: &mut UiState, dark: bool, acts: &mut Vec<String>) {
    let acc = accent(dark);
    let ai = s.active.to_string();
    let prefix = format!("FP|{}", ai);
    let side = if s.active == 0 {
        tr("kiri")
    } else {
        tr("kanan")
    };
    ui.label(RichText::new(fill(&tr("Panel aktif: %s"), &[&side])).color(acc));
    quick_access(
        ui,
        s,
        dark,
        &prefix,
        &s.panes[s.active].path.clone(),
        false,
        acts,
    );

    ui.horizontal_wrapped(|ui| {
        if ui.button(tr("Naik")).clicked() {
            act(acts, format!("FP|{}|UP", ai));
        }
        if ui.button(tr("Segarkan")).clicked() {
            act(acts, format!("FP|{}|REF", ai));
        }
        if ui
            .add_enabled(!s.panes[s.active].remote, Button::new(tr("Folder baru")))
            .clicked()
        {
            act(acts, format!("FP_MKDIR|{}", ai));
        }
        let is_bm = s.bookmarks.iter().any(|b| b == &s.panes[s.active].path);
        if ui
            .button(if is_bm {
                tr("Lepas sematan")
            } else {
                tr("Sematkan folder")
            })
            .clicked()
        {
            act(acts, format!("BM|{}", s.panes[s.active].path));
        }
    });
    ui.separator();

    let remote = s.panes[1].remote;
    if remote {
        s.f_move = 0;
    }
    let pane_h = (ui.available_height() - 170.0).max(130.0);
    ui.columns(2, |cols| {
        draw_pane(&mut cols[0], s, us, 0, pane_h, dark, acts);
        draw_pane(&mut cols[1], s, us, 1, pane_h, dark, acts);
    });

    let n_l = count_sel(&s.panes[0].entries);
    let n_r = count_sel(&s.panes[1].entries);
    ui.add_enabled_ui(!s.f_busy, |ui| {
        ui.horizontal(|ui| {
            ui.radio_value(&mut s.f_move, 0, tr("Salin"));
            ui.add_enabled_ui(!remote, |ui| {
                ui.radio_value(&mut s.f_move, 1, tr("Pindah"));
            });
            dim_label(
                ui,
                fill(
                    &tr("Dipilih: kiri %d, kanan %d"),
                    &[&n_l.to_string(), &n_r.to_string()],
                ),
            );
        });
    });

    if !s.f_busy {
        let bw = (ui.available_width() - 8.0) * 0.5;
        ui.horizontal(|ui| {
            let can_l = s.shizuku && n_l > 0;
            let b1 = Button::new(RichText::new("Kiri  >>  Kanan").color(Color32::WHITE)).fill(acc);
            if ui
                .add_enabled(can_l, b1.min_size(Vec2::new(bw, 44.0)))
                .clicked()
            {
                act(
                    acts,
                    format!(
                        "FP_XFER|0|{}|{}",
                        s.f_move,
                        sel_indices(&s.panes[0].entries)
                    ),
                );
                s.f_busy = true;
                s.f_done = 0;
                s.f_total = 0;
                s.f_speed = 0.0;
                s.f_cur = "Menyiapkan...".into();
            }
            let can_r = s.shizuku && n_r > 0;
            let b2 = Button::new(RichText::new("Kiri  <<  Kanan").color(Color32::WHITE)).fill(acc);
            if ui
                .add_enabled(can_r, b2.min_size(Vec2::new(bw, 44.0)))
                .clicked()
            {
                act(
                    acts,
                    format!(
                        "FP_XFER|1|{}|{}",
                        s.f_move,
                        sel_indices(&s.panes[1].entries)
                    ),
                );
                s.f_busy = true;
                s.f_done = 0;
                s.f_total = 0;
                s.f_speed = 0.0;
                s.f_cur = "Menyiapkan...".into();
            }
        });
    } else if ui
        .add_sized([ui.available_width(), 46.0], Button::new(tr("BATALKAN")))
        .clicked()
    {
        act(acts, "FTP_CANCEL");
    }
    let cur = s.f_cur.clone();
    progress_block(ui, s.f_busy, s.f_done, s.f_total, s.f_speed, &cur);
}

// ---------- Halaman pengaturan ----------

struct Rilis {
    ver: &'static str,
    judul: &'static str,
    info: &'static str,
    butir: &'static [&'static str],
}

const RILIS: &[Rilis] = &[
    Rilis {
        ver: "v1.0",
        judul: "Rilis pertama",
        info: "16 Nov 2026",
        butir: &[
            "Kirim file lewat Wi-Fi dengan PIN atau QR, bisa ke beberapa perangkat sekaligus",
            "FTP dua panel, file manager multi-tab, pratinjau gambar, arsip ZIP",
            "Pasang APK/XAPK/APKS/APKM, cadangkan aplikasi, akses Android/data lewat Shizuku",
            "Tema terang dan gelap, Bahasa Indonesia dan Inggris",
        ],
    },
    Rilis {
        ver: "v1.1",
        judul: "Tampilan baru",
        info: "18 Nov 2026",
        butir: &[
            "Tampilan bergaya iOS: bar bawah melayang, kartu berkelompok, saklar dan tombol baru",
            "File manager punya mode daftar dan grid, folder biru, dan kolom cari",
            "Tab file manager jadi chip di bawah header; bilah aksi melayang untuk item terpilih",
            "Menu tekan-lama lebih bulat, tema gelap dirapikan",
            "Ikon aplikasi baru",
        ],
    },
    Rilis {
        ver: "v1.2",
        judul: "Dialog kaca",
        info: "20 Nov 2026",
        butir: &[
            "Menu dan dialog jadi kaca transparan dengan blur",
            "Tab Log dan terminal dihapus, bar bawah kini empat tab",
            "Dialog input, konfirmasi, dan pembaruan mengikuti tema terang atau gelap",
        ],
    },
];

const BATASAN: &[&str] = &[
    "Data Wi-Fi tidak dienkripsi, hanya dijaga PIN",
    "Nama non-Latin bisa tampil sebagai '?'",
    "Router dengan client isolation memblokir koneksi antar-perangkat",
    "XAPK dengan isi di atas 4 GB belum didukung (batas ZIP)",
];

fn toggle_setting(ui: &mut Ui, label: &str, sub: &str, value: bool) -> bool {
    let mut v = value;
    let changed = ui.checkbox(&mut v, label).changed();
    if !sub.is_empty() {
        dim_label(ui, sub);
    }
    changed.then_some(v).unwrap_or(value) != value
}

fn draw_settings(ui: &mut Ui, s: &mut State, dark: bool, acts: &mut Vec<String>) {
    let acc = accent(dark);
    let okc = ok_color(dark);
    ui.add_space(4.0);

    h2(ui, dark, &tr("Tampilan"));
    ui.horizontal_wrapped(|ui| {
        if ui.selectable_label(!s.dark, tr("Terang")).clicked() {
            s.dark = false;
            act(acts, "SET|theme|0");
        }
        if ui.selectable_label(s.dark, tr("Gelap")).clicked() {
            s.dark = true;
            act(acts, "SET|theme|1");
        }
    });

    h2(ui, dark, &tr("Bahasa"));
    ui.horizontal_wrapped(|ui| {
        if ui
            .selectable_label(s.lang_pref == "auto", tr("Otomatis"))
            .clicked()
        {
            s.lang_pref = "auto".into();
            i18n::set_language("auto", &s.sys_lang);
            act(acts, "LANG|auto");
        }
        for l in i18n::languages() {
            if ui.selectable_label(s.lang_pref == l.code, l.name).clicked() {
                s.lang_pref = l.code.to_string();
                i18n::set_language(l.code, &s.sys_lang);
                act(acts, format!("LANG|{}", l.code));
            }
        }
    });
    if s.lang_pref == "auto" {
        dim_label(
            ui,
            tr("Otomatis: ikuti bahasa sistem, selain Indonesia memakai Inggris."),
        );
    }

    h2(ui, dark, "File manager");
    if toggle_setting(
        ui,
        &tr("Tampilkan file tersembunyi"),
        &tr("Nama berawalan titik (.)"),
        s.show_hidden,
    ) {
        s.show_hidden = !s.show_hidden;
        act(
            acts,
            format!("SET|hidden|{}", if s.show_hidden { "1" } else { "0" }),
        );
    }
    if toggle_setting(
        ui,
        &tr("Gunakan tempat sampah"),
        &tr("Hapus memindahkan ke /sdcard/AirFTP/.Sampah (Android/data dan OBB dihapus permanen)"),
        s.use_trash,
    ) {
        s.use_trash = !s.use_trash;
        act(
            acts,
            format!("SET|trash|{}", if s.use_trash { "1" } else { "0" }),
        );
    }
    ui.horizontal_wrapped(|ui| {
        if ui.button(tr("Buka tempat sampah")).clicked() {
            act(acts, "TRASH_OPEN");
        }
        if ui.button(tr("Kosongkan sampah")).clicked() {
            act(acts, "TRASH_EMPTY");
        }
    });

    h2(ui, dark, &tr("Pasang APK"));
    ui.horizontal_wrapped(|ui| {
        if ui
            .selectable_label(!s.inst_shizuku, tr("Installer sistem"))
            .clicked()
        {
            s.inst_shizuku = false;
            act(acts, "SET|inst|0");
        }
        if ui
            .selectable_label(s.inst_shizuku, tr("Shizuku (senyap)"))
            .clicked()
        {
            s.inst_shizuku = true;
            act(acts, "SET|inst|1");
        }
    });
    dim_label(
        ui,
        if s.inst_shizuku {
            tr("Dipasang tanpa dialog lewat Shizuku (perlu Shizuku terhubung).")
        } else {
            tr("Memakai installer Android; perlu izin 'pasang aplikasi tak dikenal'.")
        },
    );

    h2(ui, dark, &tr("Pembaruan"));
    ui.label(fill(&tr("Versi terpasang: %s"), &[VERSION]));
    if toggle_setting(
        ui,
        &tr("Cek pembaruan saat dibuka"),
        &tr("Mengambil rilis terbaru dari GitHub"),
        s.auto_update,
    ) {
        s.auto_update = !s.auto_update;
        act(
            acts,
            format!("SET|autoupd|{}", if s.auto_update { "1" } else { "0" }),
        );
    }
    if ui.button(tr("Cek pembaruan")).clicked() {
        act(acts, "UPD_CHECK");
    }
    if !s.upd_msg.is_empty() {
        dim_label(ui, tr(&s.upd_msg));
    }
    dim_label(
        ui,
        tr("Pembaruan dipasang lewat Shizuku bila terhubung, kalau tidak lewat installer sistem."),
    );

    h2(ui, dark, "Backup APK");
    ui.label(fill(&tr("Folder hasil: %s"), &[&s.xapk_dir]));
    if ui.button(tr("Ubah folder hasil")).clicked() {
        act(acts, "BPURPOSE|5");
    }

    h2(ui, dark, &tr("Jaringan"));
    ui.label(fill(&tr("Nama perangkat: %s"), &[&s.dev_name]));
    if ui.button(tr("Ubah nama perangkat")).clicked() {
        act(acts, "SET_NAME");
    }
    dim_label(ui, tr("Nama baru dipakai saat Terima dinyalakan ulang."));

    h2(ui, dark, "Shizuku");
    ui.colored_label(
        if s.shizuku { okc } else { err_color(dark) },
        tr(&s.shizuku_msg),
    );
    ui.horizontal_wrapped(|ui| {
        if s.shizuku_failed {
            let b = Button::new(RichText::new("Shizuku Legacy").color(Color32::WHITE)).fill(acc);
            if ui.add(b).clicked() {
                act(acts, "LEGACY");
            }
        }
        if ui.button(tr("Hubungkan Shizuku")).clicked() {
            act(acts, "CONNECT");
        }
        if ui.button(tr("Buka app Shizuku")).clicked() {
            act(acts, "OPEN_SHIZUKU");
        }
    });
    if s.shizuku_failed {
        dim_label(
            ui,
            tr("Legacy: tanpa UserService, perintah dijalankan lewat Shizuku.Process."),
        );
    }

    h2(ui, dark, &tr("Tentang"));
    ui.label(
        RichText::new(tr("AirFTP: Berbagi aplikasi dengan mudah"))
            .strong()
            .color(acc)
            .size(17.0),
    );
    ui.label("Sender, FTP & File manager");
    dim_label(ui, tr("Kirim lewat Wi-Fi, kelola dua folder sekaligus, dan backup aplikasi ke XAPK, semuanya dalam satu app."));
    ui.label(fill(&tr("Versi %s"), &[VERSION]));
    dim_label(
        ui,
        tr("Dibuat oleh UdyneO2. Dibangun dengan egui, Shizuku API, dan Kotlin."),
    );
    dim_label(ui, "github.com/UdyneO2/AirFTP");

    egui::CollapsingHeader::new(tr("Lisensi")).default_open(false).show(ui, |ui| {
        ui.label("AirFTP - MIT License");
        dim_label(ui, "Copyright (c) 2026 UdyneO2");
        dim_label(ui, tr("Boleh dipakai, diubah, dan dibagikan selama pemberitahuan hak cipta ini disertakan. Tanpa jaminan."));
        ui.label("egui, eframe, egui_glow - MIT / Apache-2.0");
        ui.label("Shizuku, Shizuku-API - Apache License 2.0 (RikkaApps)");
        ui.label("ZXing, zxing-android-embedded - Apache License 2.0");
        ui.label("Source Sans 3 (Adobe) - SIL Open Font License 1.1");
        dim_label(ui, tr("Teks lengkap ada di berkas LICENSE di repositori."));
    });

    let last = RILIS.last().map(|r| r.ver).unwrap_or("");
    egui::CollapsingHeader::new(format!("{}  (v1.0 - {})", tr("Riwayat perubahan"), last))
        .default_open(false)
        .show(ui, |ui| {
            for r in RILIS {
                ui.horizontal_wrapped(|ui| {
                    ui.label(
                        RichText::new(format!("{}  -  {}", r.ver, tr(r.judul)))
                            .color(acc)
                            .strong(),
                    );
                    if std::ptr::eq(r, RILIS.last().unwrap()) {
                        ui.label(
                            RichText::new(tr("Baru"))
                                .color(Color32::WHITE)
                                .background_color(acc)
                                .size(11.0),
                        );
                    }
                });
                dim_label(ui, tr(r.info));
                for b in r.butir {
                    ui.label(format!("+ {}", tr(b)));
                }
                ui.add_space(4.0);
            }
            ui.colored_label(WARN, tr("Batasan yang diketahui"));
            for b in BATASAN {
                ui.label(format!("- {}", tr(b)));
            }
        });
    ui.add_space(20.0);
}

// ---------- Overlay browser folder ----------

fn draw_browser(ui: &mut Ui, s: &mut State, dark: bool, acts: &mut Vec<String>) {
    let acc = accent(dark);
    let p = s.b_purpose;
    let title = if p == 1 {
        tr("Pilih file / folder untuk dikirim")
    } else if p == 2 {
        tr("Pilih folder penyimpanan terima")
    } else {
        tr("Pilih folder hasil backup XAPK")
    };
    ui.label(RichText::new(title).strong().color(acc));
    ui.label(&s.b_path);
    ui.horizontal_wrapped(|ui| {
        if ui.button(tr("Naik")).clicked() {
            act(acts, "BUP");
        }
        if ui.button(tr("Folder baru")).clicked() {
            act(acts, "BNEWDIR");
        }
        if ui.button(tr("Tutup")).clicked() {
            act(acts, "BCLOSE");
        }
        for (label, path) in [
            ("Internal", "/sdcard"),
            ("Download", "/sdcard/Download"),
            ("Data", "/sdcard/Android/data"),
            ("OBB", "/sdcard/Android/obb"),
        ] {
            if ui.button(label).clicked() {
                act(acts, format!("BGO|{}", path));
            }
        }
    });
    ui.separator();
    let n_sel = count_sel(&s.b_entries);
    let h = (ui.available_height() - 70.0).max(100.0);
    ScrollArea::vertical()
        .id_salt("browser_list")
        .max_height(h)
        .auto_shrink([false, false])
        .show(ui, |ui| {
            if s.b_entries.is_empty() {
                dim_label(ui, tr("Folder kosong / tidak bisa dibaca."));
            }
            for i in 0..s.b_entries.len() {
                let e_dir = s.b_entries[i].dir;
                let name = s.b_entries[i].name.clone();
                let size = s.b_entries[i].size;
                let mut sel = s.b_entries[i].sel;
                let mut toggle = false;
                let mut open = false;
                ui.horizontal(|ui| {
                    if p == 1 && ui.checkbox(&mut sel, "").changed() {
                        toggle = true;
                    }
                    let tag = if e_dir { "[D]" } else { file_tag(&name) };
                    let text = if e_dir {
                        format!("{} {}", tag, tail_ellipsis(&name, 40))
                    } else {
                        format!(
                            "{} {}  {}",
                            tag,
                            tail_ellipsis(&name, 36),
                            fmt_size(size as f64)
                        )
                    };
                    if ui.selectable_label(s.b_entries[i].sel, text).clicked() {
                        if e_dir {
                            open = true;
                        } else if p == 1 {
                            toggle = true;
                        }
                    }
                });
                if toggle {
                    s.b_entries[i].sel = !s.b_entries[i].sel;
                }
                if open {
                    act(acts, format!("BOPEN|{}", i));
                }
                ui.separator();
            }
        });
    if p == 1 {
        let label = fill(&tr("Tambahkan %d item"), &[&n_sel.to_string()]);
        if ui
            .add_enabled(
                n_sel > 0,
                Button::new(label).min_size(Vec2::new(ui.available_width(), 48.0)),
            )
            .clicked()
        {
            act(acts, format!("BFILES|{}", sel_indices(&s.b_entries)));
        }
    } else if ui
        .add_sized(
            [ui.available_width(), 48.0],
            Button::new(tr("PILIH FOLDER INI")),
        )
        .clicked()
    {
        act(acts, "BDIR");
    }
}

// ---------- Overlay pratinjau gambar ----------

fn draw_preview(ui: &mut Ui, s: &mut State, us: &mut UiState, dark: bool, acts: &mut Vec<String>) {
    let acc = accent(dark);
    if s.pv_dirty && s.pv_w > 0 && s.pv_h > 0 && !s.pv_pix.is_empty() {
        let img = egui::ColorImage::from_rgba_premultiplied(
            [s.pv_w as usize, s.pv_h as usize],
            &s.pv_pix,
        );
        s.pv_tex = Some(
            ui.ctx()
                .load_texture("preview", img, egui::TextureOptions::LINEAR),
        );
        s.pv_dirty = false;
        us.pv_zoom = 1.0;
        us.pv_pan = Vec2::ZERO;
        us.pv_drag_start = None;
        us.pv_drag_last = None;
    }
    ui.horizontal_wrapped(|ui| {
        let bclose = Button::new(RichText::new(tr("Tutup")).color(Color32::WHITE)).fill(acc);
        if ui.add(bclose).clicked() {
            s.pv_open = false;
            s.pv_tex = None;
            act(acts, "PV|CLOSE");
        }
        if ui.add_enabled(s.pv_cnt >= 2, Button::new("<")).clicked() {
            act(acts, "PV|PREV");
        }
        if ui.add_enabled(s.pv_cnt >= 2, Button::new(">")).clicked() {
            act(acts, "PV|NEXT");
        }
        if ui.button("+").clicked() {
            us.pv_zoom = (us.pv_zoom * 1.5).min(8.0);
        }
        if ui.button("-").clicked() {
            us.pv_zoom = (us.pv_zoom / 1.5).max(1.0);
            if us.pv_zoom < 1.01 {
                us.pv_pan = Vec2::ZERO;
            }
        }
        if ui.button(tr("Pas")).clicked() {
            us.pv_zoom = 1.0;
            us.pv_pan = Vec2::ZERO;
        }
    });
    let dims = if s.pv_w > 0 {
        format!("   {}x{}", s.pv_w, s.pv_h)
    } else {
        String::new()
    };
    dim_label(
        ui,
        format!("{} / {}   {}{}", s.pv_idx + 1, s.pv_cnt, s.pv_name, dims),
    );
    ui.separator();

    let area = Vec2::new(
        ui.available_width(),
        (ui.available_height() - 4.0).max(120.0),
    );
    let (rect, resp) = ui.allocate_exact_size(area, Sense::click_and_drag());
    let p = ui.painter_at(rect);
    p.rect_filled(rect, 0.0, Color32::from_rgb(18, 18, 18));

    if resp.drag_started() {
        us.pv_drag_start = ui
            .input(|i| i.pointer.press_origin())
            .or(resp.interact_pointer_pos());
    }
    if resp.dragged() {
        if let Some(p) = resp
            .interact_pointer_pos()
            .or(ui.input(|i| i.pointer.latest_pos()))
        {
            us.pv_drag_last = Some(p);
        }
    }
    if resp.drag_stopped() {
        if us.pv_zoom <= 1.01 && s.pv_cnt > 1 {
            let end = resp
                .interact_pointer_pos()
                .or(ui.input(|i| i.pointer.latest_pos()))
                .or(us.pv_drag_last);
            if let (Some(a), Some(b)) = (us.pv_drag_start, end) {
                let dx = b.x - a.x;
                let dy = b.y - a.y;
                if dx.abs() > 90.0 && dx.abs() > dy.abs() * 1.5 {
                    act(acts, if dx < 0.0 { "PV|NEXT" } else { "PV|PREV" });
                }
            }
        }
        us.pv_drag_start = None;
        us.pv_drag_last = None;
    }

    if let Some(tex) = s.pv_tex.as_ref() {
        if s.pv_w > 0 && s.pv_h > 0 {
            let fit = (rect.width() / s.pv_w as f32).min(rect.height() / s.pv_h as f32);
            let iw = s.pv_w as f32 * fit * us.pv_zoom;
            let ih = s.pv_h as f32 * fit * us.pv_zoom;
            let mx = ((iw - rect.width()) * 0.5).max(0.0);
            let my = ((ih - rect.height()) * 0.5).max(0.0);
            if resp.dragged() && us.pv_zoom > 1.01 {
                us.pv_pan += resp.drag_delta();
            }
            us.pv_pan.x = us.pv_pan.x.clamp(-mx, mx);
            us.pv_pan.y = us.pv_pan.y.clamp(-my, my);
            let center = rect.center() + us.pv_pan;
            let img_rect = egui::Rect::from_center_size(center, Vec2::new(iw, ih));
            let uv = egui::Rect::from_min_max(Pos2::ZERO, Pos2::new(1.0, 1.0));
            p.image(tex.id(), img_rect, uv, Color32::WHITE);
        }
    }
    if !s.pv_msg.is_empty() {
        let m = tr(&s.pv_msg);
        p.text(
            rect.center(),
            egui::Align2::CENTER_CENTER,
            m,
            egui::FontId::proportional(15.0),
            Color32::from_rgb(220, 220, 220),
        );
    }
}

// ---------- Kerangka: header, menu, nav ----------

fn draw_header(ui: &mut Ui, s: &mut State, us: &mut UiState, dark: bool, acts: &mut Vec<String>) {
    let n = count_sel(&s.fm);
    let title = match s.cur_tab {
        0 => {
            if n > 0 {
                fill(&tr("%d dipilih"), &[&n.to_string()])
            } else {
                folder_title(&s.fm_path)
            }
        }
        1 => "Wi-Fi".to_string(),
        2 => "FTP".to_string(),
        _ => tr("Pengaturan"),
    };
    let at_root = matches!(
        s.fm_path.as_str(),
        "" | "/" | "/sdcard" | "/storage/emulated/0"
    );
    let was_open = us.hdr_menu;
    ui.horizontal(|ui| {
        if s.cur_tab == 0 && !at_root {
            if ui
                .add_sized([40.0, 40.0], Button::new(RichText::new("<").size(20.0)))
                .clicked()
            {
                act(acts, "FM|UP");
            }
        } else {
            ui.add_space(4.0);
        }
        ui.with_layout(
            Layout::centered_and_justified(Direction::LeftToRight),
            |ui| {
                ui.label(RichText::new(title).strong().size(18.0));
            },
        );
        if s.cur_tab == 0 {
            if ui
                .add_sized([40.0, 40.0], Button::new(RichText::new("...").size(20.0)))
                .clicked()
            {
                us.hdr_menu = true;
            }
        } else {
            ui.add_space(4.0);
        }
    });

    if us.hdr_menu {
        let acc = accent(dark);
        let mut close = false;
        let resp = egui::Window::new("hdr_menu")
            .title_bar(false)
            .resizable(false)
            .collapsible(false)
            .fixed_pos(Pos2::new(ui.ctx().screen_rect().max.x - 250.0, 54.0))
            .order(egui::Order::Foreground)
            .show(ui.ctx(), |ui| {
                ui.set_min_width(220.0);
                if ui
                    .button(if us.grid {
                        tr("Tampilan daftar")
                    } else {
                        tr("Tampilan grid")
                    })
                    .clicked()
                {
                    us.grid = !us.grid;
                    close = true;
                }
                if ui
                    .add_enabled(us.fm_tabs.len() < 6, Button::new(tr("Tab baru")))
                    .clicked()
                {
                    if us.fm_tabs.len() < 6 {
                        us.fm_tabs.insert(us.fm_cur + 1, s.fm_path.clone());
                        us.fm_cur += 1;
                        us.fm_wait.clear();
                    }
                    close = true;
                }
                if ui
                    .add_enabled(us.fm_tabs.len() > 1, Button::new(tr("Tutup tab ini")))
                    .clicked()
                {
                    if us.fm_tabs.len() > 1 {
                        us.fm_tabs.remove(us.fm_cur);
                        if us.fm_cur >= us.fm_tabs.len() {
                            us.fm_cur = us.fm_tabs.len() - 1;
                        }
                        us.fm_wait.clear();
                        fm_go_tab(s, us, us.fm_cur, acts);
                    }
                    close = true;
                }
                ui.separator();
                if ui
                    .add_enabled(!s.m_busy, Button::new(tr("Folder baru")))
                    .clicked()
                {
                    act(acts, "FM|NEW");
                    close = true;
                }
                let all = n == s.fm.len() && n > 0;
                if ui
                    .button(if all {
                        tr("Batal pilih")
                    } else {
                        tr("Pilih semua")
                    })
                    .clicked()
                {
                    for e in s.fm.iter_mut() {
                        e.sel = !all;
                    }
                    close = true;
                }
                if ui.button(tr("Segarkan")).clicked() {
                    act(acts, "FM|REF");
                    close = true;
                }
                let is_bm = s.bookmarks.iter().any(|b| b == &s.fm_path);
                if ui
                    .button(if is_bm {
                        tr("Lepas sematan")
                    } else {
                        tr("Sematkan folder ini")
                    })
                    .clicked()
                {
                    act(acts, format!("BM|{}", s.fm_path));
                    close = true;
                }
                ui.separator();
                for (k, name) in ["Nama", "Ukuran", "Tanggal", "Jenis"].iter().enumerate() {
                    let mark = if s.fm_sort == k as i32 {
                        if s.fm_asc {
                            "  ^"
                        } else {
                            "  v"
                        }
                    } else {
                        ""
                    };
                    let l = format!("{}: {}{}", tr("Urutkan"), tr(name), mark);
                    let mut b = Button::new(if s.fm_sort == k as i32 {
                        RichText::new(l).color(acc)
                    } else {
                        RichText::new(l)
                    });
                    if s.fm_sort == k as i32 {
                        b = b.fill(acc.linear_multiply(0.2));
                    }
                    if ui.add(b).clicked() {
                        act(acts, format!("FM|SORT|{}", k));
                        close = true;
                    }
                }
                ui.separator();
                if ui
                    .add_enabled(s.shizuku, Button::new("Backup APK"))
                    .clicked()
                {
                    s.apk_open = true;
                    act(acts, "APK|OPEN");
                    close = true;
                }
            });
        if close {
            us.hdr_menu = false;
        } else if was_open {
            let rect = resp.map(|r| r.response.rect).unwrap_or(egui::Rect::NOTHING);
            let clicked_out = ui.ctx().input(|i| {
                i.pointer.any_pressed()
                    && i.pointer
                        .interact_pos()
                        .map_or(false, |p| !rect.contains(p))
            });
            if clicked_out || ui.ctx().input(|i| i.key_pressed(egui::Key::Escape)) {
                us.hdr_menu = false;
            }
        }
    }
}

fn draw_bottom_nav(ui: &mut Ui, s: &mut State, dark: bool) {
    let acc = accent(dark);
    let tabs = [
        (tr("Lokal"), 0usize),
        ("Wi-Fi".to_string(), 1),
        ("FTP".to_string(), 2),
        (tr("Pengaturan"), 3),
    ];
    ui.horizontal(|ui| {
        let w = (ui.available_width() - 24.0) / 4.0;
        for (label, i) in tabs {
            let on = s.cur_tab == i;
            let text = RichText::new(label).size(13.0).color(if on {
                acc
            } else {
                ui.visuals().weak_text_color()
            });
            let b = if on {
                Button::new(text)
                    .fill(acc.linear_multiply(0.16))
                    .stroke(Stroke::new(1.0_f32, acc.linear_multiply(0.5)))
            } else {
                Button::new(text).fill(Color32::TRANSPARENT)
            };
            if ui.add_sized([w, 44.0], b).clicked() {
                s.cur_tab = i;
                s.apk_open = false;
            }
        }
    });
}

/// Gambar seluruh UI. Dipanggil di thread GL.
pub fn draw(ctx: &Context, s: &mut State, us: &mut UiState) {
    if us.last_dark != Some(s.dark) {
        apply_theme(ctx, s.dark);
        us.last_dark = Some(s.dark);
    }
    if s.tab_req >= 0 {
        s.cur_tab = (s.tab_req as usize).min(3);
        s.apk_open = false;
        s.tab_req = -1;
    }
    let dark = s.dark;
    let mut acts: Vec<String> = Vec::new();

    let overlay = s.pv_open || s.b_open || s.apk_open;

    if !overlay {
        // Panel bawah: navigasi selalu paling bawah, bilah aksi di atasnya.
        egui::TopBottomPanel::bottom("nav")
            .exact_height(62.0)
            .frame(
                Frame::NONE
                    .fill(if dark {
                        Color32::from_rgb(28, 28, 30)
                    } else {
                        Color32::from_rgb(245, 245, 248)
                    })
                    .inner_margin(Margin::same(8)),
            )
            .show(ctx, |ui| draw_bottom_nav(ui, s, dark));

        if s.cur_tab == 0 {
            let n_sel = count_sel(&s.fm);
            if !s.m_busy && (n_sel > 0 || s.clip_count > 0) {
                egui::TopBottomPanel::bottom("fm_actions")
                    .exact_height(52.0)
                    .frame(
                        Frame::NONE
                            .fill(Color32::TRANSPARENT)
                            .inner_margin(Margin::same(6)),
                    )
                    .show(ctx, |ui| {
                        ui.horizontal(|ui| {
                            let sel = sel_indices(&s.fm);
                            if n_sel > 0 {
                                if ui.button(tr("Salin")).clicked() {
                                    act(&mut acts, format!("FM|COPY|{}", sel));
                                }
                                if ui.button(tr("Potong")).clicked() {
                                    act(&mut acts, format!("FM|CUT|{}", sel));
                                }
                                if s.clip_count > 0 && ui.button(tr("Tempel")).clicked() {
                                    act(&mut acts, "FM|PASTE");
                                }
                                if ui.button(tr("Kirim")).clicked() {
                                    act(&mut acts, format!("FM|SEND|{}", sel));
                                }
                                if ui
                                    .button(RichText::new(tr("Hapus")).color(err_color(dark)))
                                    .clicked()
                                {
                                    act(&mut acts, format!("FM|DEL|{}", sel));
                                }
                            } else if s.clip_count > 0 {
                                let l = tr("Tempel (%d)").replace("%d", &s.clip_count.to_string());
                                if ui.button(l).clicked() {
                                    act(&mut acts, "FM|PASTE");
                                }
                            }
                        });
                    });
            }
        }
    }

    egui::CentralPanel::default()
        .frame(
            Frame::NONE
                .fill(if dark {
                    Color32::from_rgb(18, 18, 20)
                } else {
                    Color32::from_rgb(242, 242, 247)
                })
                .inner_margin(Margin::same(10)),
        )
        .show(ctx, |ui| {
            if s.pv_open {
                draw_preview(ui, s, us, dark, &mut acts);
                return;
            }
            if s.b_open {
                draw_browser(ui, s, dark, &mut acts);
                return;
            }
            if s.apk_open {
                draw_apk(ui, s, dark, &mut acts);
                return;
            }
            draw_header(ui, s, us, dark, &mut acts);
            ui.separator();
            if !s.shizuku {
                ui.colored_label(err_color(dark), tr(&s.shizuku_msg));
                ui.horizontal_wrapped(|ui| {
                    if s.shizuku_failed {
                        let b = Button::new(RichText::new("Shizuku Legacy").color(Color32::WHITE))
                            .fill(accent(dark));
                        if ui.add(b).clicked() {
                            act(&mut acts, "LEGACY");
                        }
                    }
                    if ui.button(tr("Hubungkan Shizuku")).clicked() {
                        act(&mut acts, "CONNECT");
                    }
                    if ui.button(tr("Buka app Shizuku")).clicked() {
                        act(&mut acts, "OPEN_SHIZUKU");
                    }
                });
            }
            match s.cur_tab {
                0 => draw_files(ui, s, us, dark, &mut acts),
                1 => {
                    ScrollArea::vertical()
                        .id_salt("t_net")
                        .auto_shrink([false, false])
                        .show(ui, |ui| {
                            draw_net(ui, s, us, dark, &mut acts);
                        });
                }
                2 => draw_ftp(ui, s, us, dark, &mut acts),
                _ => {
                    ScrollArea::vertical()
                        .id_salt("t_set")
                        .auto_shrink([false, false])
                        .show(ui, |ui| {
                            draw_settings(ui, s, dark, &mut acts);
                        });
                }
            }
        });

    s.actions.extend(acts);
}

#[cfg(test)]
#[path = "ui_tests.rs"]
mod ui_tests;
