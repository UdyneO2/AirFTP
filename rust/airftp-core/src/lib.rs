//! Logika bersama AirFTP untuk Android dan PC.
//! Berisi tabel bahasa, pembuat QR, model data UI, dan pemformat teks.

pub mod i18n;
mod i18n_table;
pub mod model;
pub mod qr;

use chrono::{Local, TimeZone};

pub fn fmt_size(bytes: f64) -> String {
    let units = ["B", "KB", "MB", "GB", "TB"];
    let mut b = bytes;
    let mut i = 0;
    while b >= 1024.0 && i < 4 {
        b /= 1024.0;
        i += 1;
    }
    if i == 0 {
        format!("{:.0} {}", b, units[i])
    } else {
        format!("{:.2} {}", b, units[i])
    }
}

pub fn fmt_eta(seconds: f64) -> String {
    if !(0.0..=172800.0).contains(&seconds) {
        return "--".into();
    }
    let t = seconds as i64;
    if t >= 3600 {
        format!("{}j {:02}m", t / 3600, (t % 3600) / 60)
    } else {
        format!("{}m {:02}s", t / 60, t % 60)
    }
}

pub fn fmt_date(ms: i64) -> String {
    if ms <= 0 {
        return String::new();
    }
    match Local.timestamp_millis_opt(ms) {
        chrono::LocalResult::Single(dt) => dt.format("%Y-%m-%d %H:%M").to_string(),
        _ => String::new(),
    }
}

pub fn url_encode(input: &str) -> String {
    const HEX: &[u8; 16] = b"0123456789ABCDEF";
    let mut out = String::new();
    for &b in input.as_bytes() {
        if b.is_ascii_alphanumeric() || matches!(b, b'-' | b'_' | b'.' | b'~') {
            out.push(b as char);
        } else {
            out.push('%');
            out.push(HEX[(b >> 4) as usize] as char);
            out.push(HEX[(b & 15) as usize] as char);
        }
    }
    out
}

pub fn base_name(path: &str) -> &str {
    match path.rfind('/') {
        Some(i) => &path[i + 1..],
        None => path,
    }
}

pub fn lower_ext(name: &str) -> String {
    match name.rfind('.') {
        Some(i) if i + 1 < name.len() => name[i + 1..].to_ascii_lowercase(),
        _ => String::new(),
    }
}

/// Ambil bagian akhir string dengan awalan "...". Batas dalam byte.
pub fn tail_ellipsis(s: &str, max_bytes: usize) -> String {
    if s.len() <= max_bytes {
        return s.to_string();
    }
    let keep = max_bytes.saturating_sub(3);
    let mut k = s.len() - keep;
    while k < s.len() && !s.is_char_boundary(k) {
        k += 1;
    }
    format!("...{}", &s[k..])
}

/// Judul folder untuk bilah atas dan chip tab.
pub fn folder_title(path: &str) -> String {
    let p = path.trim_end_matches('/');
    if p.is_empty() || p == "/sdcard" || p == "/storage/emulated/0" {
        return i18n::tr("Lokal");
    }
    match p.rfind('/') {
        Some(k) => p[k + 1..].to_string(),
        None => p.to_string(),
    }
}

pub fn is_image_ext(ext: &str) -> bool {
    matches!(
        ext,
        "jpg" | "jpeg" | "png" | "webp" | "gif" | "bmp" | "heic" | "heif"
    )
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn formatting_helpers() {
        assert_eq!(fmt_size(0.0), "0 B");
        assert_eq!(fmt_size(1536.0), "1.50 KB");
        assert_eq!(fmt_eta(-1.0), "--");
        assert_eq!(fmt_eta(125.0), "2m 05s");
        assert_eq!(url_encode("HP Bar"), "HP%20Bar");
        assert_eq!(base_name("/sdcard/Download/a.txt"), "a.txt");
        assert_eq!(lower_ext("Photo.JPG"), "jpg");
        assert_eq!(folder_title("/sdcard"), i18n::tr("Lokal"));
        assert_eq!(folder_title("/sdcard/DCIM"), "DCIM");
        assert_eq!(tail_ellipsis("abcdef", 5), "...ef");
        assert_eq!(tail_ellipsis("abc", 5), "abc");
    }
}
