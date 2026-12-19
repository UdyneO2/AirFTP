//! Jembatan JNI Android untuk AirFTP. Semua UI dan logika native ditulis dalam Rust.
//! Kotlin memanggil fungsi di `com.udyneos.airftp.Native`; nama simbol mengikuti paket itu.

mod state;
mod ui;

use airftp_core::i18n;
use airftp_core::model::{Entry, Item, Target};
use jni::objects::{
    JBooleanArray, JByteArray, JByteBuffer, JClass, JIntArray, JLongArray, JObjectArray, JString,
};
use jni::sys::{jboolean, jdouble, jfloat, jint, jlong, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use state::State;
use std::collections::VecDeque;
use std::ffi::CString;
use std::os::raw::c_void;
use std::sync::atomic::{AtomicU32, Ordering};
use std::sync::{Arc, Mutex, OnceLock};
use std::time::Instant;
use ui::UiState;

static STATE: OnceLock<Mutex<State>> = OnceLock::new();
static TOUCH: OnceLock<Mutex<VecDeque<TouchEv>>> = OnceLock::new();
static FONTS: OnceLock<Mutex<(Vec<u8>, Vec<u8>)>> = OnceLock::new();
static GL: OnceLock<Mutex<Option<Gl>>> = OnceLock::new();
static DENSITY: AtomicU32 = AtomicU32::new(0x3f80_0000);
static START: OnceLock<Instant> = OnceLock::new();

fn state() -> &'static Mutex<State> {
    STATE.get_or_init(|| Mutex::new(State::default()))
}

fn lock_state() -> std::sync::MutexGuard<'static, State> {
    state().lock().unwrap_or_else(|e| e.into_inner())
}

fn touch_q() -> &'static Mutex<VecDeque<TouchEv>> {
    TOUCH.get_or_init(|| Mutex::new(VecDeque::new()))
}

fn fonts() -> &'static Mutex<(Vec<u8>, Vec<u8>)> {
    FONTS.get_or_init(|| Mutex::new((Vec::new(), Vec::new())))
}

#[derive(Clone, Copy)]
struct TouchEv {
    act: i32,
    x: f32,
    y: f32,
}

struct Gl {
    ctx: egui::Context,
    painter: egui_glow::Painter,
    ui: UiState,
    _egl: libloading::Library,
    _gles: libloading::Library,
}

fn load_gl() -> Result<(glow::Context, libloading::Library, libloading::Library), String> {
    use libloading::Library;
    let egl = unsafe { Library::new("libEGL.so") }.map_err(|e| e.to_string())?;
    let gles = unsafe { Library::new("libGLESv3.so") }.map_err(|e| e.to_string())?;
    let get_proc = unsafe {
        egl.get::<unsafe extern "C" fn(*const std::os::raw::c_char) -> *const c_void>(
            b"eglGetProcAddress\0",
        )
    }
    .map_err(|e| e.to_string())?;
    let get_proc = *get_proc;
    let ctx = unsafe {
        glow::Context::from_loader_function(|name| {
            let c = match CString::new(name) {
                Ok(c) => c,
                Err(_) => return std::ptr::null(),
            };
            let mut p = get_proc(c.as_ptr());
            if p.is_null() {
                if let Ok(sym) = gles.get::<*const c_void>(name.as_bytes()) {
                    p = *sym;
                }
            }
            p
        })
    };
    Ok((ctx, egl, gles))
}

fn configure_fonts(ctx: &egui::Context) {
    let (reg, bold) = {
        let f = fonts().lock().unwrap_or_else(|e| e.into_inner());
        (f.0.clone(), f.1.clone())
    };
    let mut defs = egui::FontDefinitions::default();
    if !reg.is_empty() {
        defs.font_data
            .insert("regular".into(), Arc::new(egui::FontData::from_owned(reg)));
        defs.families
            .entry(egui::FontFamily::Proportional)
            .or_default()
            .insert(0, "regular".into());
        defs.families
            .entry(egui::FontFamily::Monospace)
            .or_default()
            .push("regular".into());
    }
    if !bold.is_empty() {
        defs.font_data
            .insert("bold".into(), Arc::new(egui::FontData::from_owned(bold)));
        defs.families
            .insert(egui::FontFamily::Name("bold".into()), vec!["bold".into()]);
    }
    ctx.set_fonts(defs);
}

fn since_start() -> f64 {
    START.get_or_init(Instant::now).elapsed().as_secs_f64()
}

// ---------- Helper JNI ----------

fn jstr(env: &mut JNIEnv, s: &JString) -> String {
    if s.is_null() {
        return String::new();
    }
    match env.get_string(s) {
        Ok(v) => v.into(),
        Err(_) => String::new(),
    }
}

fn new_jstring(env: &mut JNIEnv, s: &str) -> jstring {
    match env.new_string(s) {
        Ok(v) => v.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

fn read_str_array(env: &mut JNIEnv, arr: &JObjectArray) -> Vec<String> {
    let n = env.get_array_length(arr).unwrap_or(0).max(0) as usize;
    let mut out = Vec::with_capacity(n);
    for i in 0..n {
        match env.get_object_array_element(arr, i as jint) {
            Ok(obj) => {
                let js = JString::from(obj);
                out.push(jstr(env, &js));
            }
            Err(_) => out.push(String::new()),
        }
    }
    out
}

fn read_longs(env: &JNIEnv, arr: &JLongArray, n: usize) -> Vec<i64> {
    let mut v = vec![0i64; n];
    if n > 0 {
        let _ = env.get_long_array_region(arr, 0, &mut v);
    }
    v
}

fn read_bools(env: &JNIEnv, arr: &JBooleanArray, n: usize) -> Vec<bool> {
    let mut v = vec![0u8; n];
    if n > 0 {
        let _ = env.get_boolean_array_region(arr, 0, &mut v);
    }
    v.into_iter().map(|b| b != 0).collect()
}

fn read_ints(env: &JNIEnv, arr: &JIntArray, n: usize) -> Vec<i32> {
    let mut v = vec![0i32; n];
    if n > 0 {
        let _ = env.get_int_array_region(arr, 0, &mut v);
    }
    v
}

fn read_entries(
    env: &mut JNIEnv,
    names: &JObjectArray,
    sizes: &JLongArray,
    dirs: &JBooleanArray,
    mtimes: Option<&JLongArray>,
) -> Vec<Entry> {
    let n = env.get_array_length(names).unwrap_or(0).max(0) as usize;
    let ns = read_str_array(env, names);
    let sz = read_longs(env, sizes, n);
    let dr = read_bools(env, dirs, n);
    let mt = match mtimes {
        Some(a) => read_longs(env, a, n),
        None => vec![0; n],
    };
    let mut out = Vec::with_capacity(n);
    for i in 0..n {
        out.push(Entry {
            name: ns.get(i).cloned().unwrap_or_default(),
            size: sz.get(i).copied().unwrap_or(0),
            mtime: mt.get(i).copied().unwrap_or(0),
            dir: dr.get(i).copied().unwrap_or(false),
            sel: false,
        });
    }
    out
}

fn read_items(
    env: &mut JNIEnv,
    names: &JObjectArray,
    subs: Option<&JObjectArray>,
    sizes: &JLongArray,
) -> Vec<Item> {
    let n = env.get_array_length(names).unwrap_or(0).max(0) as usize;
    let ns = read_str_array(env, names);
    let subs_v = match subs {
        Some(a) => read_str_array(env, a),
        None => Vec::new(),
    };
    let sz = read_longs(env, sizes, n);
    let mut out = Vec::with_capacity(n);
    for i in 0..n {
        out.push(Item {
            name: ns.get(i).cloned().unwrap_or_default(),
            sub: subs_v.get(i).cloned().unwrap_or_default(),
            size: sz.get(i).copied().unwrap_or(0),
            sel: false,
        });
    }
    out
}

fn read_bytes(env: &mut JNIEnv, arr: &JByteArray) -> Vec<u8> {
    if arr.is_null() {
        return Vec::new();
    }
    env.convert_byte_array(arr).unwrap_or_default()
}

// ---------- Fungsi JNI ----------

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_initGl(
    _env: JNIEnv,
    _class: JClass,
    density: jfloat,
) {
    DENSITY.store((density.max(0.5)).to_bits(), Ordering::Relaxed);
    let d = density.max(0.5);
    let (gl_ctx, egl, gles) = match load_gl() {
        Ok(v) => v,
        Err(_) => return,
    };
    let painter = match egui_glow::Painter::new(
        Arc::new(gl_ctx),
        "",
        Some(egui_glow::ShaderVersion::Es300),
        false,
    ) {
        Ok(p) => p,
        Err(_) => return,
    };
    let ctx = egui::Context::default();
    ctx.options_mut(|o| o.input_options.max_click_duration = 0.5);
    configure_fonts(&ctx);
    {
        let mut s = lock_state();
        ui::apply_theme(&ctx, s.dark);
        s.pv_tex = None;
        if !s.pv_pix.is_empty() {
            s.pv_dirty = true;
        }
    }
    let _ = d;
    let mut g = GL
        .get_or_init(|| Mutex::new(None))
        .lock()
        .unwrap_or_else(|e| e.into_inner());
    *g = Some(Gl {
        ctx,
        painter,
        ui: UiState::default(),
        _egl: egl,
        _gles: gles,
    });
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_render(
    _env: JNIEnv,
    _class: JClass,
    w: jint,
    h: jint,
) {
    if w <= 0 || h <= 0 {
        return;
    }
    let density = f32::from_bits(DENSITY.load(Ordering::Relaxed)).max(0.5);
    let mut gl = GL
        .get_or_init(|| Mutex::new(None))
        .lock()
        .unwrap_or_else(|e| e.into_inner());
    let Some(gl) = gl.as_mut() else { return };

    let mut events: Vec<egui::Event> = Vec::new();
    {
        let mut q = touch_q().lock().unwrap_or_else(|e| e.into_inner());
        while let Some(ev) = q.pop_front() {
            let pos = egui::pos2(ev.x / density, ev.y / density);
            let mods = egui::Modifiers::default();
            let ptr = |pressed: bool| egui::Event::PointerButton {
                pos,
                button: egui::PointerButton::Primary,
                pressed,
                modifiers: mods,
            };
            match ev.act {
                0 => {
                    events.push(egui::Event::Touch {
                        device_id: egui::TouchDeviceId(0),
                        id: egui::TouchId(0),
                        phase: egui::TouchPhase::Start,
                        pos,
                        force: None,
                    });
                    events.push(egui::Event::PointerMoved(pos));
                    events.push(ptr(true));
                }
                1 => {
                    events.push(egui::Event::Touch {
                        device_id: egui::TouchDeviceId(0),
                        id: egui::TouchId(0),
                        phase: egui::TouchPhase::Move,
                        pos,
                        force: None,
                    });
                    events.push(egui::Event::PointerMoved(pos));
                }
                _ => {
                    events.push(egui::Event::Touch {
                        device_id: egui::TouchDeviceId(0),
                        id: egui::TouchId(0),
                        phase: egui::TouchPhase::End,
                        pos,
                        force: None,
                    });
                    events.push(egui::Event::PointerMoved(pos));
                    events.push(ptr(false));
                    events.push(egui::Event::PointerGone);
                }
            }
        }
    }

    let size = egui::vec2(w as f32 / density, h as f32 / density);
    let raw = egui::RawInput {
        screen_rect: Some(egui::Rect::from_min_size(egui::Pos2::ZERO, size)),
        events,
        time: Some(since_start()),
        predicted_dt: 1.0 / 60.0,
        ..Default::default()
    };
    gl.ctx.set_pixels_per_point(density);

    let Gl {
        ctx, painter, ui, ..
    } = gl;
    let mut st = lock_state();
    let out = ctx.run(raw, |c| ui::draw(c, &mut st, ui));
    drop(st);
    let primitives = ctx.tessellate(out.shapes, out.pixels_per_point);
    painter.paint_and_update_textures(
        [w as u32, h as u32],
        out.pixels_per_point,
        &primitives,
        &out.textures_delta,
    );
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_touch(
    _env: JNIEnv,
    _class: JClass,
    action: jint,
    x: jfloat,
    y: jfloat,
) {
    touch_q()
        .lock()
        .unwrap_or_else(|e| e.into_inner())
        .push_back(TouchEv { act: action, x, y });
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_pollAction(
    mut env: JNIEnv,
    _class: JClass,
) -> jstring {
    let a = lock_state().actions.pop_front().unwrap_or_default();
    new_jstring(&mut env, &a)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_log(
    _env: JNIEnv,
    _class: JClass,
    _msg: JString,
) {
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setShizuku(
    mut env: JNIEnv,
    _class: JClass,
    ok: jboolean,
    msg: JString,
) {
    let m = jstr(&mut env, &msg);
    let mut s = lock_state();
    s.shizuku = ok != 0;
    s.shizuku_msg = m;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setShizukuFailed(
    _env: JNIEnv,
    _class: JClass,
    failed: jboolean,
) {
    lock_state().shizuku_failed = failed != 0;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setUpdateMsg(
    mut env: JNIEnv,
    _class: JClass,
    msg: JString,
) {
    let m = jstr(&mut env, &msg);
    lock_state().upd_msg = m;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_tr(
    mut env: JNIEnv,
    _class: JClass,
    s: JString,
) -> jstring {
    let input = jstr(&mut env, &s);
    let out = i18n::tr(&input);
    new_jstring(&mut env, &out)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setFonts(
    mut env: JNIEnv,
    _class: JClass,
    regular: JByteArray,
    bold: JByteArray,
) {
    let reg = read_bytes(&mut env, &regular);
    let b = read_bytes(&mut env, &bold);
    let mut f = fonts().lock().unwrap_or_else(|e| e.into_inner());
    if !reg.is_empty() || !regular.is_null() {
        f.0 = reg;
    }
    if !b.is_empty() || !bold.is_null() {
        f.1 = b;
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_selectTab(
    _env: JNIEnv,
    _class: JClass,
    idx: jint,
) {
    lock_state().tab_req = idx;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_back(
    _env: JNIEnv,
    _class: JClass,
) -> jboolean {
    let mut s = lock_state();
    if s.ctx_open {
        s.ctx_close = true;
        return JNI_TRUE;
    }
    if s.b_open {
        s.actions.push_back("BCLOSE".into());
        return JNI_TRUE;
    }
    if s.apk_open {
        s.apk_open = false;
        return JNI_TRUE;
    }
    if s.cur_tab != 0 {
        s.tab_req = 0;
        return JNI_TRUE;
    }
    JNI_FALSE
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setPreview(
    mut env: JNIEnv,
    _class: JClass,
    w: jint,
    h: jint,
    buf: JByteBuffer,
    name: JString,
    idx: jint,
    cnt: jint,
    msg: JString,
) {
    let n = jstr(&mut env, &name);
    let m = jstr(&mut env, &msg);
    let mut pixels: Vec<u8> = Vec::new();
    let mut valid = false;
    if !buf.is_null() {
        let addr = env
            .get_direct_buffer_address(&buf)
            .unwrap_or(std::ptr::null_mut());
        let cap = env.get_direct_buffer_capacity(&buf).unwrap_or(0);
        if !addr.is_null() && w > 0 && h > 0 && cap >= w as usize * h as usize * 4 {
            let len = w as usize * h as usize * 4;
            pixels = unsafe { std::slice::from_raw_parts(addr, len) }.to_vec();
            valid = true;
        }
    }
    let mut s = lock_state();
    s.pv_open = true;
    s.pv_name = n;
    s.pv_msg = m.clone();
    s.pv_idx = idx;
    s.pv_cnt = cnt;
    if valid {
        s.pv_pix = pixels;
        s.pv_w = w;
        s.pv_h = h;
        s.pv_dirty = true;
    } else if !m.is_empty() {
        s.pv_pix.clear();
        s.pv_w = 0;
        s.pv_h = 0;
        s.pv_tex = None;
        s.pv_dirty = false;
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_closePreview(_env: JNIEnv, _class: JClass) {
    let mut s = lock_state();
    s.pv_open = false;
    s.pv_pix.clear();
    s.pv_pix.shrink_to_fit();
    s.pv_w = 0;
    s.pv_h = 0;
    s.pv_tex = None;
    s.pv_dirty = false;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setSettings(
    mut env: JNIEnv,
    _class: JClass,
    dark: jboolean,
    hidden: jboolean,
    trash: jboolean,
    xapk_dir: JString,
    dev_name: JString,
    inst_shizuku: jboolean,
    auto_update: jboolean,
    lang: JString,
    sys_lang: JString,
) {
    let x = jstr(&mut env, &xapk_dir);
    let n = jstr(&mut env, &dev_name);
    let lg = jstr(&mut env, &lang);
    let sl = jstr(&mut env, &sys_lang);
    {
        let mut s = lock_state();
        s.dark = dark != 0;
        s.show_hidden = hidden != 0;
        s.use_trash = trash != 0;
        s.xapk_dir = x;
        s.dev_name = n;
        s.inst_shizuku = inst_shizuku != 0;
        s.auto_update = auto_update != 0;
        s.lang_pref = lg.clone();
        s.sys_lang = sl.clone();
    }
    i18n::set_language(&lg, &sl);
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setFm(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
    err: JString,
    filter: JString,
    sort: jint,
    asc: jboolean,
    names: JObjectArray,
    sizes: JLongArray,
    dirs: JBooleanArray,
    mtimes: JLongArray,
) {
    let p = jstr(&mut env, &path);
    let er = jstr(&mut env, &err);
    let f = jstr(&mut env, &filter);
    let v = read_entries(&mut env, &names, &sizes, &dirs, Some(&mtimes));
    let mut s = lock_state();
    s.fm_path = p;
    s.fm_err = er;
    s.fm_filter = f;
    s.fm_sort = sort;
    s.fm_asc = asc != 0;
    s.fm = v;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setClip(
    _env: JNIEnv,
    _class: JClass,
    count: jint,
    cut: jboolean,
) {
    let mut s = lock_state();
    s.clip_count = count;
    s.clip_cut = cut != 0;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setFmProgress(
    mut env: JNIEnv,
    _class: JClass,
    busy: jboolean,
    done: jlong,
    total: jlong,
    speed: jdouble,
    cur: JString,
) {
    let c = jstr(&mut env, &cur);
    let mut s = lock_state();
    s.m_busy = busy != 0;
    s.m_done = done;
    s.m_total = total;
    s.m_speed = speed;
    s.m_cur = c;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setApps(
    mut env: JNIEnv,
    _class: JClass,
    filter: JString,
    names: JObjectArray,
    subs: JObjectArray,
    sizes: JLongArray,
) {
    let f = jstr(&mut env, &filter);
    let v = read_items(&mut env, &names, Some(&subs), &sizes);
    let mut s = lock_state();
    s.apk_filter = f;
    s.apps = v;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setApkProgress(
    mut env: JNIEnv,
    _class: JClass,
    busy: jboolean,
    done: jlong,
    total: jlong,
    speed: jdouble,
    cur: JString,
) {
    let c = jstr(&mut env, &cur);
    let mut s = lock_state();
    s.a_busy = busy != 0;
    s.a_done = done;
    s.a_total = total;
    s.a_speed = speed;
    s.a_cur = c;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setNetPerm(
    mut env: JNIEnv,
    _class: JClass,
    ok: jboolean,
    msg: JString,
) {
    let m = jstr(&mut env, &msg);
    let mut s = lock_state();
    s.perm_ok = ok != 0;
    s.perm_msg = m;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setPeers(
    mut env: JNIEnv,
    _class: JClass,
    names: JObjectArray,
) {
    let v = read_str_array(&mut env, &names);
    lock_state().peers = v;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setTargets(
    mut env: JNIEnv,
    _class: JClass,
    names: JObjectArray,
    states: JIntArray,
    on: JBooleanArray,
    active: jint,
) {
    let nm = read_str_array(&mut env, &names);
    let n = nm.len();
    let st = read_ints(&env, &states, n);
    let ob = read_bools(&env, &on, n);
    let mut v = Vec::with_capacity(n);
    for (i, name) in nm.iter().enumerate() {
        v.push(Target {
            name: name.clone(),
            state: st.get(i).copied().unwrap_or(0),
            on: ob.get(i).copied().unwrap_or(true),
        });
    }
    let mut s = lock_state();
    s.targets = v;
    s.target_active = active;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setNetInfo(
    mut env: JNIEnv,
    _class: JClass,
    addr: JString,
    pin: JString,
    recv_dir: JString,
    listening: jboolean,
    paired: JString,
) {
    let a = jstr(&mut env, &addr);
    let p = jstr(&mut env, &pin);
    let r = jstr(&mut env, &recv_dir);
    let pr = jstr(&mut env, &paired);
    let mut s = lock_state();
    s.addr = a;
    s.pin = p;
    s.recv_dir = r;
    s.listening = listening != 0;
    s.paired_name = pr;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setSendList(
    mut env: JNIEnv,
    _class: JClass,
    names: JObjectArray,
    sizes: JLongArray,
) {
    let v = read_items(&mut env, &names, None, &sizes);
    lock_state().send_list = v;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setNetProgress(
    mut env: JNIEnv,
    _class: JClass,
    busy: jboolean,
    done: jlong,
    total: jlong,
    speed: jdouble,
    cur: JString,
) {
    let c = jstr(&mut env, &cur);
    let mut s = lock_state();
    s.net_busy = busy != 0;
    s.net_done = done;
    s.net_total = total;
    s.net_speed = speed;
    s.net_cur = c;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setRecvProgress(
    mut env: JNIEnv,
    _class: JClass,
    busy: jboolean,
    done: jlong,
    total: jlong,
    speed: jdouble,
    cur: JString,
) {
    let c = jstr(&mut env, &cur);
    let mut s = lock_state();
    s.rx_busy = busy != 0;
    s.rx_done = done;
    s.rx_total = total;
    s.rx_speed = speed;
    s.rx_cur = c;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setBrowser(
    mut env: JNIEnv,
    _class: JClass,
    open: jboolean,
    purpose: jint,
    path: JString,
    names: JObjectArray,
    sizes: JLongArray,
    dirs: JBooleanArray,
) {
    let p = jstr(&mut env, &path);
    let v = read_entries(&mut env, &names, &sizes, &dirs, None);
    let mut s = lock_state();
    s.b_open = open != 0;
    s.b_purpose = purpose;
    s.b_path = p;
    s.b_entries = v;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setPane(
    mut env: JNIEnv,
    _class: JClass,
    idx: jint,
    path: JString,
    remote: jboolean,
    err: JString,
    names: JObjectArray,
    sizes: JLongArray,
    dirs: JBooleanArray,
) {
    if !(0..=1).contains(&idx) {
        return;
    }
    let p = jstr(&mut env, &path);
    let er = jstr(&mut env, &err);
    let v = read_entries(&mut env, &names, &sizes, &dirs, None);
    let mut s = lock_state();
    let pane = &mut s.panes[idx as usize];
    pane.path = p;
    pane.err = er;
    pane.remote = remote != 0;
    pane.entries = v;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setBookmarks(
    mut env: JNIEnv,
    _class: JClass,
    paths: JObjectArray,
) {
    let v = read_str_array(&mut env, &paths);
    lock_state().bookmarks = v;
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_udyneos_airftp_Native_setFtpProgress(
    mut env: JNIEnv,
    _class: JClass,
    busy: jboolean,
    done: jlong,
    total: jlong,
    speed: jdouble,
    cur: JString,
) {
    let c = jstr(&mut env, &cur);
    let mut s = lock_state();
    s.f_busy = busy != 0;
    s.f_done = done;
    s.f_total = total;
    s.f_speed = speed;
    s.f_cur = c;
}
