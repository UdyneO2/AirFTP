#![allow(clippy::field_reassign_with_default)]
//! Uji UI headless: menjalankan `draw` dengan event sentuh yang sama seperti jembatan JNI.

use super::*;
use airftp_core::i18n;
use airftp_core::model::{Entry, Item, Target};
use egui::{
    Context, Event, FullOutput, Modifiers, PointerButton, Pos2, RawInput, Rect, TouchDeviceId,
    TouchId, TouchPhase, Vec2,
};

const SCREEN: Vec2 = Vec2::new(360.0, 800.0);

struct Harness {
    ctx: Context,
    state: State,
    us: UiState,
    time: f64,
}

fn touch(phase: TouchPhase, pos: Pos2) -> Event {
    Event::Touch {
        device_id: TouchDeviceId(0),
        id: TouchId(0),
        phase,
        pos,
        force: None,
    }
}

fn down(pos: Pos2) -> Vec<Event> {
    vec![
        touch(TouchPhase::Start, pos),
        Event::PointerMoved(pos),
        Event::PointerButton {
            pos,
            button: PointerButton::Primary,
            pressed: true,
            modifiers: Modifiers::default(),
        },
    ]
}

fn moved(pos: Pos2) -> Vec<Event> {
    vec![touch(TouchPhase::Move, pos), Event::PointerMoved(pos)]
}

fn up(pos: Pos2) -> Vec<Event> {
    vec![
        touch(TouchPhase::End, pos),
        Event::PointerMoved(pos),
        Event::PointerButton {
            pos,
            button: PointerButton::Primary,
            pressed: false,
            modifiers: Modifiers::default(),
        },
        Event::PointerGone,
    ]
}

fn texts(out: &FullOutput) -> Vec<(String, Rect)> {
    fn walk(s: &egui::Shape, acc: &mut Vec<(String, Rect)>) {
        match s {
            egui::Shape::Text(t) => {
                acc.push((
                    t.galley.text().to_string(),
                    Rect::from_min_size(t.pos, t.galley.size()),
                ));
            }
            egui::Shape::Vec(v) => {
                for c in v {
                    walk(c, acc);
                }
            }
            _ => {}
        }
    }
    let mut acc = Vec::new();
    for cs in &out.shapes {
        walk(&cs.shape, &mut acc);
    }
    acc
}

impl Harness {
    fn new(state: State) -> Self {
        i18n::set_language("id", "id");
        let ctx = Context::default();
        ctx.options_mut(|o| o.input_options.max_click_duration = 0.5);
        ctx.set_pixels_per_point(2.0);
        Harness {
            ctx,
            state,
            us: UiState::default(),
            time: 0.0,
        }
    }

    fn frame(&mut self, events: Vec<Event>) -> FullOutput {
        self.time += 1.0 / 60.0;
        let raw = RawInput {
            screen_rect: Some(Rect::from_min_size(Pos2::ZERO, SCREEN)),
            events,
            time: Some(self.time),
            predicted_dt: 1.0 / 60.0,
            ..Default::default()
        };
        let (state, us) = (&mut self.state, &mut self.us);
        self.ctx.run(raw, |c| draw(c, state, us))
    }

    fn settle(&mut self) -> FullOutput {
        self.frame(vec![]);
        self.frame(vec![])
    }

    fn take(&mut self) -> Vec<String> {
        self.state.actions.drain(..).collect()
    }

    fn find(&self, out: &FullOutput, needle: &str) -> Option<Rect> {
        let screen = Rect::from_min_size(Pos2::ZERO, SCREEN);
        texts(out)
            .into_iter()
            .filter(|(t, r)| t.contains(needle) && screen.contains(r.center()))
            .max_by(|a, b| {
                (a.0 == needle)
                    .cmp(&(b.0 == needle))
                    .then(a.1.width().total_cmp(&b.1.width()))
            })
            .map(|(_, r)| r)
    }

    fn click(&mut self, pos: Pos2) -> Vec<String> {
        self.frame(down(pos));
        self.frame(up(pos));
        self.take()
    }

    fn tap_text(&mut self, needle: &str) -> Vec<String> {
        let out = self.settle();
        let r = self
            .find(&out, needle)
            .unwrap_or_else(|| panic!("teks tidak ditemukan: {needle}"));
        self.click(r.center())
    }
}

fn photo(name: &str) -> Entry {
    Entry {
        name: name.into(),
        size: 1234,
        mtime: 0,
        dir: false,
        sel: false,
    }
}

fn net_state() -> State {
    let mut s = State::default();
    s.cur_tab = 1;
    s.shizuku = true;
    s.perm_ok = true;
    s.perm_msg = "Wi-Fi: terhubung (192.168.1.5)\nIzin perangkat sekitar: OK".into();
    s.recv_dir = "/sdcard/AirFTP/Terima".into();
    s.addr = "192.168.1.5:45123".into();
    s.pin = "123456".into();
    s.targets = vec![Target {
        name: "HP Tujuan".into(),
        state: 0,
        on: true,
    }];
    s.target_active = 0;
    s.send_list = vec![Item {
        name: "/sdcard/a.txt".into(),
        sub: String::new(),
        size: 10,
        sel: false,
    }];
    s
}

#[test]
fn net_terima_qr_and_browse_toggle() {
    let mut h = Harness::new(net_state());
    let out = h.settle();
    assert!(h.find(&out, "Nyalakan Terima").is_some());
    assert!(h.tap_text("Nyalakan Terima").contains(&"RX_ON".to_string()));

    h.state.listening = true;
    h.state.allow_browse = false;
    let acts = h.tap_text("Tampilkan QR");
    assert!(
        acts.is_empty(),
        "QR hanya mengubah tampilan lokal: {acts:?}"
    );
    assert!(h.us.show_qr);
    let out = h.settle();
    assert!(h.find(&out, "Sembunyikan QR").is_some());
    assert!(h.find(&out, "PIN").is_some());
    assert!(h.find(&out, "Matikan Terima").is_some());
    assert!(h.tap_text("Matikan Terima").contains(&"RX_OFF".to_string()));

    let acts = h.tap_text("Izinkan jelajah FTP");
    assert!(acts.contains(&"RX_BROWSE|1".to_string()), "acts={acts:?}");
    assert!(h.state.allow_browse);
}

#[test]
fn net_kirim_and_cancel_enabled_while_busy() {
    let mut h = Harness::new(net_state());
    let acts = h.tap_text("KIRIM SEKARANG");
    assert!(acts.contains(&"NET_SEND".to_string()), "acts={acts:?}");
    assert!(h.state.net_busy);

    h.state.net_done = 4;
    h.state.net_total = 10;
    h.state.net_speed = 512.0;
    h.state.net_cur = "Mengirim...".into();
    let out = h.settle();
    assert!(h.find(&out, "KIRIM SEKARANG").is_none());
    let acts = h.tap_text("BATALKAN");
    assert!(
        acts.contains(&"NET_CANCEL".to_string()),
        "tombol Batal harus bisa ditekan saat mengirim: {acts:?}"
    );
}

#[test]
fn fm_touch_select_scroll_and_long_press_menu() {
    let mut s = State::default();
    s.shizuku = true;
    s.fm_path = "/sdcard".into();
    s.fm = (0..30)
        .map(|i| photo(&format!("file_{i:02}.txt")))
        .collect();
    let mut h = Harness::new(s);
    let out = h.settle();
    let r = h.find(&out, "file_00.txt").expect("baris file");
    h.click(r.center());
    assert!(h.state.fm[0].sel, "ketuk baris harus memilih");
    let acts = h.tap_text("file_00.txt");
    assert!(
        !h.state.fm[0].sel,
        "ketuk lagi harus membatalkan pilihan: {acts:?}"
    );
    assert!(h.state.actions.is_empty());

    let out = h.frame(vec![]);
    let y_before = h.find(&out, "file_10.txt").expect("baris file").center().y;
    // Geser ke atas di area daftar.
    let start = Pos2::new(180.0, 430.0);
    h.frame(down(start));
    let mut last = start;
    for step in 1..=8 {
        last = Pos2::new(180.0, 430.0 - 28.0 * step as f32);
        h.frame(moved(last));
    }
    h.frame(up(last));
    let out = h.frame(vec![]);
    let y_after = h.find(&out, "file_10.txt").expect("baris file").center().y;
    assert!(
        y_after < y_before - 40.0,
        "daftar harus bergulir saat digeser: sebelum {y_before}, sesudah {y_after}"
    );
    assert!(
        h.state.fm.iter().all(|e| !e.sel),
        "menggeser tidak boleh memilih baris"
    );

    // Tekan lama pada file gambar membuka menu konteks.
    let mut s = State::default();
    s.shizuku = true;
    s.fm_path = "/sdcard".into();
    s.fm = vec![photo("photo.png"), photo("other.txt")];
    let mut h = Harness::new(s);
    let out = h.settle();
    let r = h.find(&out, "photo.png").expect("baris foto");
    h.take();
    h.frame(down(r.center()));
    for _ in 0..45 {
        h.frame(vec![]);
    }
    let acts: Vec<String> = h.state.actions.drain(..).collect();
    assert!(acts.contains(&"HAPTIC".to_string()), "acts={acts:?}");
    let out = h.frame(up(r.center()));
    assert!(h.state.fm[0].sel);
    let r_menu = h.find(&out, "Pratinjau").expect("menu tekan-lama terbuka");
    let acts = h.click(r_menu.center());
    assert!(
        acts.iter().any(|a| a.starts_with("FM|PREVIEW|0")),
        "acts={acts:?}"
    );
}

#[test]
fn fm_blank_long_press_opens_background_menu() {
    let mut s = State::default();
    s.shizuku = true;
    s.fm_path = "/sdcard".into();
    s.fm = vec![photo("only.txt")];
    let mut h = Harness::new(s);
    h.settle();
    let p = Pos2::new(180.0, 420.0);
    h.frame(down(p));
    for _ in 0..45 {
        h.frame(vec![]);
    }
    let out = h.frame(up(p));
    assert!(h.us.ctx.as_ref().is_some_and(|c| c.blank));
    let r = h.find(&out, "Folder baru").expect("menu latar terbuka");
    let acts = h.click(r.center());
    assert!(acts.contains(&"FM|NEW".to_string()), "acts={acts:?}");
}

#[test]
fn preview_render_buttons_swipe_zoom() {
    fn pv_state() -> State {
        let mut s = State::default();
        s.pv_open = true;
        s.pv_name = "photo.png".into();
        s.pv_idx = 0;
        s.pv_cnt = 3;
        s.pv_w = 2;
        s.pv_h = 2;
        s.pv_pix = vec![255u8; 16];
        s.pv_dirty = true;
        s
    }
    let mut h = Harness::new(pv_state());
    let out = h.settle();
    assert!(h.find(&out, "1 / 3").is_some());
    assert!(h.find(&out, "photo.png").is_some());
    assert!(h.find(&out, "Tutup").is_some());

    let acts = h.tap_text(">");
    assert!(acts.contains(&"PV|NEXT".to_string()), "acts={acts:?}");
    let acts = h.tap_text("+");
    assert!(acts.is_empty());
    assert!(h.us.pv_zoom > 1.0);
    let _ = h.tap_text("Pas");
    assert!((h.us.pv_zoom - 1.0).abs() < 0.001);

    let y = 520.0;
    let start = Pos2::new(300.0, y);
    h.take();
    h.frame(down(start));
    let mut last = start;
    for step in 1..=6 {
        last = Pos2::new(300.0 - 40.0 * step as f32, y);
        h.frame(moved(last));
    }
    h.frame(up(last));
    let acts = h.take();
    assert!(
        acts.contains(&"PV|NEXT".to_string()),
        "geser kiri harus ke gambar berikut: {acts:?}"
    );

    let start = Pos2::new(60.0, y);
    h.frame(down(start));
    let mut last = start;
    for step in 1..=6 {
        last = Pos2::new(60.0 + 40.0 * step as f32, y);
        h.frame(moved(last));
    }
    h.frame(up(last));
    let acts = h.take();
    assert!(
        acts.contains(&"PV|PREV".to_string()),
        "geser kanan harus ke gambar sebelumnya: {acts:?}"
    );

    // Saat diperbesar, geser dipakai untuk pan dan tidak pindah gambar.
    h.us.pv_zoom = 2.0;
    h.us.pv_pan = Vec2::ZERO;
    let start = Pos2::new(250.0, y);
    h.frame(down(start));
    let mut last = start;
    for step in 1..=4 {
        last = Pos2::new(250.0 - 25.0 * step as f32, y);
        h.frame(moved(last));
    }
    h.frame(up(last));
    let acts = h.take();
    assert!(
        !acts
            .iter()
            .any(|a| a.starts_with("PV|NEXT") || a.starts_with("PV|PREV")),
        "geser saat zoom tidak boleh pindah gambar: {acts:?}"
    );
    assert!(h.us.pv_pan.x != 0.0, "pan harus berubah");

    let acts = h.tap_text("Tutup");
    assert!(acts.contains(&"PV|CLOSE".to_string()), "acts={acts:?}");
    assert!(!h.state.pv_open);
}

#[test]
fn all_cancel_buttons_emit_typed_actions() {
    // FM
    let mut s = State::default();
    s.shizuku = true;
    s.fm_path = "/sdcard".into();
    s.fm = vec![photo("a.txt")];
    s.m_busy = true;
    s.m_total = 100;
    s.m_done = 10;
    s.m_cur = "Menyalin...".into();
    let mut h = Harness::new(s);
    let acts = h.tap_text("BATALKAN");
    assert!(acts.contains(&"FM_CANCEL".to_string()), "FM: {acts:?}");

    // APK
    let mut s = State::default();
    s.shizuku = true;
    s.apk_open = true;
    s.xapk_dir = "/sdcard/AirFTP/XAPK".into();
    s.apps = vec![Item {
        name: "App".into(),
        sub: "com.example v1".into(),
        size: 100,
        sel: true,
    }];
    s.a_busy = true;
    s.a_total = 100;
    s.a_done = 10;
    s.a_cur = "Membuat XAPK...".into();
    let mut h = Harness::new(s);
    let acts = h.tap_text("BATALKAN");
    assert!(acts.contains(&"APK_CANCEL".to_string()), "APK: {acts:?}");

    // FTP
    let mut s = State::default();
    s.shizuku = true;
    s.cur_tab = 2;
    s.panes[0].path = "/sdcard".into();
    s.panes[0].entries = vec![photo("a.txt")];
    s.panes[1].path = "/sdcard/Download".into();
    s.panes[1].entries = vec![photo("b.txt")];
    s.f_busy = true;
    s.f_total = 100;
    s.f_done = 10;
    s.f_cur = "Menyalin...".into();
    let mut h = Harness::new(s);
    let acts = h.tap_text("BATALKAN");
    assert!(acts.contains(&"FTP_CANCEL".to_string()), "FTP: {acts:?}");

    // Terima
    let mut s = State::default();
    s.shizuku = true;
    s.perm_ok = true;
    s.cur_tab = 1;
    s.listening = true;
    s.addr = "192.168.1.5:45123".into();
    s.pin = "123456".into();
    s.recv_dir = "/sdcard/AirFTP/Terima".into();
    s.rx_busy = true;
    s.rx_total = 100;
    s.rx_done = 10;
    s.rx_cur = "Menerima...".into();
    let mut h = Harness::new(s);
    let acts = h.tap_text("BATALKAN");
    assert!(acts.contains(&"RX_CANCEL".to_string()), "RX: {acts:?}");
}

#[test]
fn all_tabs_and_overlays_render_at_phone_size() {
    let mut base = State::default();
    base.shizuku = true;
    base.perm_ok = true;
    base.fm_path = "/sdcard".into();
    base.fm = vec![photo("a.png"), photo("b.txt")];
    base.panes[0].path = "/sdcard".into();
    base.panes[0].entries = vec![photo("a.png")];
    base.panes[1].path = "/sdcard/Download".into();
    base.panes[1].entries = vec![photo("b.txt")];
    base.apps = vec![Item {
        name: "App".into(),
        sub: "com.example v1".into(),
        size: 100,
        sel: false,
    }];
    base.peers = vec!["HP Lain  (192.168.1.9:45123)".into()];
    base.send_list = base.apps.clone();
    for tab in 0..=3 {
        let mut s = State {
            cur_tab: tab,
            dark: tab % 2 == 0,
            ..State::default()
        };
        s.shizuku = base.shizuku;
        s.perm_ok = base.perm_ok;
        s.fm_path = base.fm_path.clone();
        s.fm = base.fm.clone();
        s.panes = base.panes.clone();
        s.apps = base.apps.clone();
        s.peers = base.peers.clone();
        s.send_list = base.send_list.clone();
        s.targets = base.targets.clone();
        let mut h = Harness::new(s);
        h.settle();
    }
    for overlay in 0..=2 {
        let mut s = State::default();
        s.shizuku = true;
        match overlay {
            0 => {
                s.b_open = true;
                s.b_purpose = 0;
                s.b_path = "/sdcard".into();
                s.b_entries = vec![photo("a.png")];
            }
            1 => {
                s.pv_open = true;
                s.pv_name = "a.png".into();
                s.pv_cnt = 1;
                s.pv_w = 2;
                s.pv_h = 2;
                s.pv_pix = vec![255u8; 16];
                s.pv_dirty = true;
            }
            _ => {
                s.apk_open = true;
                s.xapk_dir = "/sdcard/AirFTP/XAPK".into();
            }
        }
        let mut h = Harness::new(s);
        h.settle();
    }
}
