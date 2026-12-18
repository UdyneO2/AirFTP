//! AirFTP untuk PC. Tahap ini menyiapkan kerangka UI desktop dengan penjelajah file lokal.
//! Fitur yang butuh layanan Android (Shizuku, transfer Wi-Fi, pasang APK) belum tersambung di PC.

use airftp_core::i18n::{self, tr};
use airftp_core::model::Entry;
use airftp_core::{fmt_date, fmt_size, lower_ext};
use eframe::egui::{
    self, Align, Button, Color32, Context, Frame, Layout, Margin, RichText, ScrollArea, Stroke, Ui,
    Vec2,
};
use std::path::{Path, PathBuf};
use std::time::UNIX_EPOCH;

const VERSION: &str = "1.2";

fn pc(id: &str, en: &str) -> String {
    if i18n::current() == "en" {
        en.to_string()
    } else {
        id.to_string()
    }
}

fn accent(dark: bool) -> Color32 {
    if dark {
        Color32::from_rgb(10, 132, 255)
    } else {
        Color32::from_rgb(0, 122, 255)
    }
}

fn apply_theme(ctx: &Context, dark: bool) {
    let mut v = if dark {
        egui::Visuals::dark()
    } else {
        egui::Visuals::light()
    };
    let acc = accent(dark);
    v.selection.bg_fill = acc.linear_multiply(0.35);
    v.selection.stroke = Stroke::new(1.0_f32, acc);
    v.widgets.hovered.bg_stroke = Stroke::new(1.0_f32, acc);
    v.window_corner_radius = egui::CornerRadius::same(14);
    ctx.set_visuals(v);
    ctx.style_mut(|st| {
        st.spacing.item_spacing = egui::vec2(8.0, 8.0);
        st.spacing.button_padding = egui::vec2(10.0, 6.0);
    });
}

fn home_dir() -> PathBuf {
    std::env::var_os("HOME")
        .or_else(|| std::env::var_os("USERPROFILE"))
        .map(PathBuf::from)
        .filter(|p| p.is_dir())
        .unwrap_or_else(|| std::env::current_dir().unwrap_or_else(|_| PathBuf::from(".")))
}

fn sys_lang() -> String {
    let l = std::env::var("LANG").unwrap_or_default().to_lowercase();
    if l.starts_with("id") {
        "id".into()
    } else {
        "en".into()
    }
}

fn load_dir(path: &Path, show_hidden: bool) -> Result<Vec<Entry>, String> {
    let rd = std::fs::read_dir(path).map_err(|e| e.to_string())?;
    let mut out = Vec::new();
    for item in rd.flatten() {
        let name = item.file_name().to_string_lossy().to_string();
        if !show_hidden && name.starts_with('.') {
            continue;
        }
        let meta = match item.metadata() {
            Ok(m) => m,
            Err(_) => continue,
        };
        let mtime = meta
            .modified()
            .ok()
            .and_then(|t| t.duration_since(UNIX_EPOCH).ok())
            .map(|d| d.as_millis() as i64)
            .unwrap_or(0);
        out.push(Entry {
            name,
            size: meta.len() as i64,
            mtime,
            dir: meta.is_dir(),
            sel: false,
        });
    }
    out.sort_by(|a, b| {
        b.dir
            .cmp(&a.dir)
            .then_with(|| a.name.to_lowercase().cmp(&b.name.to_lowercase()))
    });
    Ok(out)
}

fn file_tag(name: &str) -> &'static str {
    match lower_ext(name).as_str() {
        "apk" | "xapk" | "apks" | "apkm" => "[APK]",
        "jpg" | "jpeg" | "png" | "webp" | "gif" | "bmp" | "heic" | "heif" => "[IMG]",
        "mp4" | "mkv" | "mov" | "avi" | "webm" => "[VID]",
        "mp3" | "m4a" | "flac" | "wav" | "ogg" => "[AUD]",
        "zip" | "rar" | "7z" | "tar" | "gz" => "[ZIP]",
        "pdf" => "[PDF]",
        "exe" | "msi" => "[APP]",
        "rs" | "kt" | "py" | "js" | "ts" | "c" | "cpp" | "h" | "json" | "toml" | "md" | "txt" => {
            "[TXT]"
        }
        _ => "[FILE]",
    }
}

struct App {
    tab: usize,
    dark: bool,
    lang_pref: String,
    sys_lang: String,
    last_dark: Option<bool>,
    home: PathBuf,
    cwd: PathBuf,
    entries: Vec<Entry>,
    dir_err: String,
    search: String,
    show_hidden: bool,
    reload: bool,
}

impl App {
    fn new(cc: &eframe::CreationContext<'_>) -> Self {
        let sys = sys_lang();
        i18n::set_language("auto", &sys);
        let home = home_dir();
        let mut app = App {
            tab: 0,
            dark: cc.egui_ctx.style().visuals.dark_mode,
            lang_pref: "auto".into(),
            sys_lang: sys,
            last_dark: None,
            cwd: home.clone(),
            home,
            entries: Vec::new(),
            dir_err: String::new(),
            search: String::new(),
            show_hidden: false,
            reload: true,
        };
        app.refresh();
        app
    }

    fn refresh(&mut self) {
        match load_dir(&self.cwd, self.show_hidden) {
            Ok(v) => {
                self.entries = v;
                self.dir_err.clear();
            }
            Err(e) => {
                self.entries.clear();
                self.dir_err = e;
            }
        }
        self.reload = false;
    }

    fn go(&mut self, path: PathBuf) {
        self.cwd = path;
        self.search.clear();
        self.refresh();
    }

    fn top_bar(&mut self, ui: &mut Ui) {
        let dark = self.dark;
        let acc = accent(dark);
        ui.horizontal(|ui| {
            ui.label(RichText::new("AirFTP PC").strong().size(20.0).color(acc));
            ui.label(RichText::new(format!("v{}", VERSION)).weak());
            ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                let theme_l = if dark { tr("Terang") } else { tr("Gelap") };
                if ui.button(theme_l).clicked() {
                    self.dark = !dark;
                    apply_theme(ui.ctx(), self.dark);
                }
                let lang_l = match i18n::current().as_str() {
                    "en" => "English",
                    _ => "Bahasa Indonesia",
                };
                if ui.button(lang_l).clicked() {
                    let next = if i18n::current() == "en" { "id" } else { "en" };
                    self.lang_pref = next.to_string();
                    i18n::set_language(next, &self.sys_lang);
                }
            });
        });
    }

    fn nav(&mut self, ui: &mut Ui) {
        let acc = accent(self.dark);
        let tabs = [
            (tr("Lokal"), 0usize),
            ("Wi-Fi".to_string(), 1),
            ("FTP".to_string(), 2),
            (tr("Pengaturan"), 3),
        ];
        ui.horizontal(|ui| {
            let w = (ui.available_width() - 24.0) / 4.0;
            for (label, i) in tabs {
                let on = self.tab == i;
                let text = RichText::new(label).size(14.0).color(if on {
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
                if ui.add_sized([w, 40.0], b).clicked() {
                    self.tab = i;
                }
            }
        });
    }

    fn local_controls(&mut self, ui: &mut Ui) {
        ui.horizontal_wrapped(|ui| {
            if ui.button(format!("< {}", tr("Naik"))).clicked() {
                if let Some(p) = self.cwd.parent().map(|p| p.to_path_buf()) {
                    self.go(p);
                }
            }
            if ui
                .button(if i18n::current() == "en" {
                    "Home"
                } else {
                    "Rumah"
                })
                .clicked()
            {
                let h = self.home.clone();
                self.go(h);
            }
            if ui.button(tr("Segarkan")).clicked() {
                self.reload = true;
            }
            if ui
                .checkbox(&mut self.show_hidden, tr("Tampilkan file tersembunyi"))
                .changed()
            {
                self.reload = true;
            }
            ui.add(
                egui::TextEdit::singleline(&mut self.search)
                    .hint_text(tr("Cari"))
                    .desired_width(180.0),
            );
        });
        ui.horizontal(|ui| {
            ui.label(RichText::new(tr("Lokasi")).weak());
            ui.label(RichText::new(self.cwd.display().to_string()).strong());
        });
    }

    fn local_list(&mut self, ui: &mut Ui, max_height: f32) {
        let dark = self.dark;
        let needle = self.search.trim().to_lowercase();
        let cwd = self.cwd.clone();
        let mut enter: Option<PathBuf> = None;
        let h = max_height.max(120.0);
        ScrollArea::vertical()
            .id_salt("pc_local_list")
            .max_height(h)
            .auto_shrink([false, false])
            .show(ui, |ui| {
                if !self.dir_err.is_empty() {
                    ui.colored_label(Color32::from_rgb(215, 0, 21), &self.dir_err);
                    return;
                }
                let mut shown = 0usize;
                let total = self.entries.len();
                for e in &self.entries {
                    if !needle.is_empty() && !e.name.to_lowercase().contains(&needle) {
                        continue;
                    }
                    shown += 1;
                    let tag = if e.dir { "[DIR]" } else { file_tag(&e.name) };
                    let info = if e.dir {
                        String::new()
                    } else {
                        let d = fmt_date(e.mtime);
                        if d.is_empty() {
                            fmt_size(e.size as f64)
                        } else {
                            format!("{}  {}", fmt_size(e.size as f64), d)
                        }
                    };
                    ui.horizontal(|ui| {
                        let label = format!("{}  {}", tag, e.name);
                        if ui.add(Button::new(label).frame(false)).clicked() {
                            let p = cwd.join(&e.name);
                            if e.dir {
                                enter = Some(p);
                            } else {
                                let _ = open_file(&p);
                            }
                        }
                        if !info.is_empty() {
                            ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                                ui.label(RichText::new(info).weak().size(12.0));
                            });
                        }
                    });
                    ui.separator();
                }
                if shown == 0 {
                    let empty = if needle.is_empty() {
                        tr("Folder ini kosong.")
                    } else {
                        tr("Tidak ada yang cocok dengan pencarian.")
                    };
                    ui.label(RichText::new(empty).weak());
                }
                let _ = (total, dark);
            });
        if let Some(p) = enter {
            self.go(p);
        }
    }

    fn local_tab(&mut self, ui: &mut Ui) {
        if self.reload {
            self.refresh();
        }
        self.local_controls(ui);
        ui.separator();
        let h = ui.available_height();
        self.local_list(ui, h);
    }

    fn net_tab(&mut self, ui: &mut Ui) {
        let acc = accent(self.dark);
        ScrollArea::vertical().id_salt("pc_net").auto_shrink([false, false]).show(ui, |ui| {
            ui.label(RichText::new(pc(
                "Kirim file lewat Wi-Fi",
                "Send files over Wi-Fi",
            ))
            .strong()
            .size(17.0));
            ui.colored_label(
                acc,
                pc(
                    "Kerangka UI PC sudah siap. Layanan transfer, Shizuku, dan kamera QR masih berjalan di Android.",
                    "The PC UI is ready. Transfer, Shizuku, and QR camera services still run on Android.",
                ),
            );
            ui.add_space(8.0);
            ui.add_enabled_ui(false, |ui| {
                ui.label(RichText::new(tr("Terima")).strong());
                ui.horizontal(|ui| {
                    let _ = ui.button(tr("Terima MATI"));
                    ui.label(tr("Terima MATI"));
                });
                let dir = self.cwd.display().to_string();
                ui.label(format!("{}: {}", tr("Folder simpan"), dir));
                let _ = ui.button(tr("Ubah folder simpan"));
                ui.checkbox(&mut false, tr("Izinkan jelajah FTP ke /sdcard"));
                ui.separator();
                ui.label(RichText::new(tr("Perangkat aktif")).strong());
                ui.horizontal_wrapped(|ui| {
                    let _ = ui.button(tr("Segarkan"));
                    let _ = ui.button(tr("IP manual"));
                    let _ = ui.button(tr("Pindai QR"));
                });
                ui.label(RichText::new(tr("Belum ada. Nyalakan Terima di perangkat lain (satu Wi-Fi).")).weak());
                ui.separator();
                ui.label(RichText::new(tr("Kirim")).strong());
                ui.label(RichText::new(tr("Belum ada file/folder dipilih.")).weak());
                let _ = ui.add_enabled(false, Button::new(RichText::new(tr("KIRIM SEKARANG")).color(Color32::WHITE)).fill(acc));
            });
        });
    }

    fn ftp_tab(&mut self, ui: &mut Ui) {
        if self.reload {
            self.refresh();
        }
        let dark = self.dark;
        let acc = accent(dark);
        ScrollArea::vertical().id_salt("pc_ftp").auto_shrink([false, false]).show(ui, |ui| {
            ui.label(RichText::new(tr("FTP dua panel")).strong().size(17.0));
            ui.colored_label(
                acc,
                pc(
                    "Panel kiri menjelajah folder PC ini. Panel kanan disiapkan untuk perangkat Android yang dipasangkan.",
                    "The left panel browses folders on this PC. The right panel is prepared for a paired Android device.",
                ),
            );
            ui.add_space(6.0);
            let pane_h = (ui.available_height() - 150.0).max(200.0);
            ui.columns(2, |cols| {
                Frame::group(cols[0].style()).stroke(Stroke::new(1.0_f32, acc)).show(&mut cols[0], |ui| {
                    ui.set_min_height(pane_h);
                    ui.label(RichText::new(tr("HP ini")).strong().color(acc));
                    ui.label(RichText::new(self.cwd.display().to_string()).weak().size(12.0));
                    let search = self.search.clone();
                    let cwd = self.cwd.clone();
                    let entries = self.entries.clone();
                    let mut enter: Option<PathBuf> = None;
                    ScrollArea::vertical().id_salt("pc_ftp_left").max_height((pane_h - 70.0).max(100.0)).auto_shrink([false, false]).show(ui, |ui| {
                        if entries.is_empty() {
                            ui.label(RichText::new(tr("Folder ini kosong.")).weak());
                        }
                        for e in &entries {
                            if !search.is_empty() && !e.name.to_lowercase().contains(&search.to_lowercase()) {
                                continue;
                            }
                            let tag = if e.dir { "[DIR]" } else { file_tag(&e.name) };
                            let text = if e.dir {
                                format!("{}  {}", tag, e.name)
                            } else {
                                format!("{}  {}  {}", tag, e.name, fmt_size(e.size as f64))
                            };
                            if ui.add(Button::new(text).frame(false)).clicked() && e.dir {
                                enter = Some(cwd.join(&e.name));
                            }
                        }
                    });
                    if let Some(p) = enter {
                        self.cwd = p;
                        self.reload = true;
                    }
                });
                Frame::group(cols[1].style()).show(&mut cols[1], |ui| {
                    ui.set_min_height(pane_h);
                    ui.horizontal_wrapped(|ui| {
                        let _ = ui.selectable_label(true, tr("HP ini"));
                        let _ = ui.add_enabled(false, Button::new(tr("Perangkat lain")));
                    });
                    ui.label(RichText::new(tr("Pairing dulu di tab Wi-Fi.")).weak());
                    ui.add_space(16.0);
                    ui.label(
                        RichText::new(pc(
                            "Belum tersambung. Panel ini akan menampilkan folder perangkat Android setelah fitur jaringan PC tersedia.",
                            "Not connected yet. This panel will show the Android device's folders once PC networking is available.",
                        ))
                        .weak(),
                    );
                });
            });
            ui.add_space(6.0);
            ui.horizontal_wrapped(|ui| {
                let _ = ui.add_enabled(false, Button::new("Kiri  >>  Kanan"));
                let _ = ui.add_enabled(false, Button::new("Kiri  <<  Kanan"));
                let _ = ui.add_enabled(false, Button::new(tr("BATALKAN")));
            });
        });
    }

    fn settings_tab(&mut self, ui: &mut Ui) {
        let acc = accent(self.dark);
        ScrollArea::vertical()
            .id_salt("pc_set")
            .auto_shrink([false, false])
            .show(ui, |ui| {
                ui.label(RichText::new(tr("Tampilan")).strong());
                ui.horizontal_wrapped(|ui| {
                    if ui.selectable_label(!self.dark, tr("Terang")).clicked() {
                        self.dark = false;
                        apply_theme(ui.ctx(), false);
                    }
                    if ui.selectable_label(self.dark, tr("Gelap")).clicked() {
                        self.dark = true;
                        apply_theme(ui.ctx(), true);
                    }
                });
                ui.separator();
                ui.label(RichText::new(tr("Bahasa")).strong());
                ui.horizontal_wrapped(|ui| {
                    if ui
                        .selectable_label(self.lang_pref == "auto", tr("Otomatis"))
                        .clicked()
                    {
                        self.lang_pref = "auto".into();
                        i18n::set_language("auto", &self.sys_lang);
                    }
                    for l in i18n::languages() {
                        if ui
                            .selectable_label(self.lang_pref == l.code, l.name)
                            .clicked()
                        {
                            self.lang_pref = l.code.to_string();
                            i18n::set_language(l.code, &self.sys_lang);
                        }
                    }
                });
                ui.label(
                    RichText::new(tr(
                        "Otomatis: ikuti bahasa sistem, selain Indonesia memakai Inggris.",
                    ))
                    .weak(),
                );
                ui.separator();
                ui.label(RichText::new(tr("Tentang")).strong().color(acc));
                ui.label(RichText::new(format!("{} v{}", "AirFTP PC", VERSION)).strong());
                ui.label(pc(
                    "Dibangun dengan Rust dan egui. Inti yang sama dipakai aplikasi Android.",
                    "Built with Rust and egui. The same core is used by the Android app.",
                ));
                ui.add_space(6.0);
                ui.label(
                    RichText::new(pc("Fitur khusus Android", "Android-only features")).strong(),
                );
                for line in [
                    pc(
                        "Shizuku dan akses Android/data",
                        "Shizuku and Android/data access",
                    ),
                    pc(
                        "Pasang APK/XAPK dan backup aplikasi",
                        "Install APK/XAPK and back up apps",
                    ),
                    pc(
                        "Pemindai QR dan saklar Terima",
                        "QR scanner and Receive switch",
                    ),
                    pc(
                        "Cek pembaruan dan pasang pembaruan",
                        "Update check and install",
                    ),
                ] {
                    ui.label(format!("- {}", line));
                }
                ui.add_space(6.0);
                ui.label(RichText::new("github.com/UdyneO2/AirFTP").weak());
            });
    }
}

fn open_file(path: &Path) -> std::io::Result<()> {
    #[cfg(target_os = "windows")]
    {
        std::process::Command::new("cmd")
            .args(["/C", "start", "", &path.to_string_lossy()])
            .spawn()?;
    }
    #[cfg(target_os = "macos")]
    {
        std::process::Command::new("open").arg(path).spawn()?;
    }
    #[cfg(all(unix, not(target_os = "macos")))]
    {
        std::process::Command::new("xdg-open").arg(path).spawn()?;
    }
    Ok(())
}

impl eframe::App for App {
    fn update(&mut self, ctx: &Context, _frame: &mut eframe::Frame) {
        if self.last_dark != Some(self.dark) {
            apply_theme(ctx, self.dark);
            self.last_dark = Some(self.dark);
        }
        egui::TopBottomPanel::top("pc_top")
            .frame(Frame::NONE.inner_margin(Margin::same(10)))
            .show(ctx, |ui| self.top_bar(ui));
        egui::TopBottomPanel::bottom("pc_nav")
            .exact_height(54.0)
            .frame(Frame::NONE.inner_margin(Margin::same(8)))
            .show(ctx, |ui| self.nav(ui));
        egui::CentralPanel::default()
            .frame(Frame::NONE.inner_margin(Margin::same(12)))
            .show(ctx, |ui| match self.tab {
                0 => self.local_tab(ui),
                1 => self.net_tab(ui),
                2 => self.ftp_tab(ui),
                _ => self.settings_tab(ui),
            });
    }
}

fn main() -> eframe::Result<()> {
    let options = eframe::NativeOptions {
        viewport: egui::ViewportBuilder::default()
            .with_inner_size(Vec2::new(1080.0, 720.0))
            .with_min_inner_size(Vec2::new(760.0, 520.0)),
        ..Default::default()
    };
    eframe::run_native(
        "AirFTP PC",
        options,
        Box::new(|cc| Ok(Box::new(App::new(cc)))),
    )
}
