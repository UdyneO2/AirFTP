//! Jembatan JNI Android untuk AirFTP. Semua UI dan logika native ditulis dalam Rust.
//! Kotlin memanggil fungsi di `com.udyneos.airftp.Native`; nama simbol mengikuti paket itu.

mod state;

use airftp_core::i18n;
use airftp_core::model::{Entry, Item, Target};
use jni::objects::{
    JBooleanArray, JByteArray, JByteBuffer, JClass, JIntArray, JLongArray, JObjectArray, JString,
};
use jni::sys::{jboolean, jdouble, jint, jlong, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use state::State;
use std::sync::{Mutex, OnceLock};

static STATE: OnceLock<Mutex<State>> = OnceLock::new();

fn state() -> &'static Mutex<State> {
    STATE.get_or_init(|| Mutex::new(State::default()))
}

fn lock_state() -> std::sync::MutexGuard<'static, State> {
    state().lock().unwrap_or_else(|e| e.into_inner())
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


// ---------- Fungsi JNI ----------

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
