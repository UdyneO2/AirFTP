//! Tabel bahasa dan pencocokan pola. Teks sumber = bahasa Indonesia.
//!
//! Pola dengan `*` menangkap bagian dinamis; di terjemahan ditulis `{1}`, `{2}`, dst.

use crate::i18n_table::EN;
use std::collections::HashMap;
use std::sync::{Mutex, OnceLock};

#[derive(Clone, Copy)]
pub struct LangInfo {
    pub code: &'static str,
    pub name: &'static str,
}

const LANGS: &[LangInfo] = &[
    LangInfo {
        code: "id",
        name: "Bahasa Indonesia",
    },
    LangInfo {
        code: "en",
        name: "English",
    },
];

pub fn languages() -> &'static [LangInfo] {
    LANGS
}

#[derive(Default)]
struct Pattern {
    lit: Vec<String>,
    out: String,
}

struct Active {
    code: String,
    exact: HashMap<String, String>,
    patterns: Vec<Pattern>,
}

impl Default for Active {
    fn default() -> Self {
        Active {
            code: "id".into(),
            exact: HashMap::new(),
            patterns: Vec::new(),
        }
    }
}

fn active() -> &'static Mutex<Active> {
    static ACTIVE: OnceLock<Mutex<Active>> = OnceLock::new();
    ACTIVE.get_or_init(|| Mutex::new(Active::default()))
}

fn find_lang(code: &str) -> Option<&'static LangInfo> {
    LANGS.iter().find(|l| l.code == code)
}

fn load(code: &str) {
    let mut act = active().lock().unwrap_or_else(|e| e.into_inner());
    act.exact.clear();
    act.patterns.clear();
    act.code = code.to_string();
    if code != "en" {
        return;
    }
    for (id, tr) in EN {
        if !id.contains('*') {
            act.exact.insert((*id).to_string(), (*tr).to_string());
            continue;
        }
        let mut lit = Vec::new();
        let mut pos = 0;
        loop {
            match id[pos..].find('*') {
                Some(s) => {
                    lit.push(id[pos..pos + s].to_string());
                    pos += s + 1;
                }
                None => {
                    lit.push(id[pos..].to_string());
                    break;
                }
            }
        }
        act.patterns.push(Pattern {
            lit,
            out: (*tr).to_string(),
        });
    }
    // Pola dengan teks tetap lebih panjang dicoba lebih dulu.
    act.patterns
        .sort_by_key(|p| std::cmp::Reverse(p.lit.iter().map(|s| s.len()).sum::<usize>()));
}

pub fn set_language(pref: &str, sys: &str) {
    let mut code = pref.to_string();
    if code == "auto" || find_lang(&code).is_none() {
        code = if find_lang(sys).is_some() {
            sys.to_string()
        } else {
            "en".to_string()
        };
    }
    {
        let act = active().lock().unwrap_or_else(|e| e.into_inner());
        if act.code == code && (!act.exact.is_empty() || code == "id") {
            return;
        }
    }
    load(&code);
}

pub fn current() -> String {
    active()
        .lock()
        .unwrap_or_else(|e| e.into_inner())
        .code
        .clone()
}

fn match_pattern(p: &Pattern, s: &str, caps: &mut Vec<String>) -> bool {
    let Some(first) = p.lit.first() else {
        return false;
    };
    if !s.starts_with(first.as_str()) {
        return false;
    }
    let mut pos = first.len();
    caps.clear();
    let k = p.lit.len();
    for (i, l) in p.lit.iter().enumerate().skip(1) {
        if i == k - 1 {
            if s.len() < pos + l.len() {
                return false;
            }
            if !l.is_empty() && !s.ends_with(l.as_str()) {
                return false;
            }
            if !s.is_char_boundary(pos) {
                return false;
            }
            caps.push(s[pos..s.len() - l.len()].to_string());
        } else {
            if l.is_empty() {
                return false;
            }
            let Some(f) = s[pos..].find(l.as_str()).map(|x| x + pos) else {
                return false;
            };
            if !s.is_char_boundary(f) {
                return false;
            }
            caps.push(s[pos..f].to_string());
            pos = f + l.len();
        }
    }
    true
}

fn tr_locked(act: &Active, s: &str, depth: u8) -> String {
    if let Some(v) = act.exact.get(s) {
        return v.clone();
    }
    let mut caps = Vec::new();
    for p in &act.patterns {
        if !match_pattern(p, s, &mut caps) {
            continue;
        }
        let bytes = p.out.as_bytes();
        let mut out = String::new();
        let mut i = 0;
        while i < bytes.len() {
            if bytes[i] == b'{'
                && i + 2 < bytes.len()
                && bytes[i + 2] == b'}'
                && (b'1'..=b'9').contains(&bytes[i + 1])
            {
                let idx = (bytes[i + 1] - b'1') as usize;
                if let Some(c) = caps.get(idx) {
                    if depth < 2 {
                        out.push_str(&tr_locked(act, c, depth + 1));
                    } else {
                        out.push_str(c);
                    }
                }
                i += 3;
            } else {
                // Salin satu karakter UTF-8 utuh.
                let ch_len = p.out[i..].chars().next().map(|c| c.len_utf8()).unwrap_or(1);
                out.push_str(&p.out[i..i + ch_len]);
                i += ch_len;
            }
        }
        return out;
    }
    s.to_string()
}

pub fn tr(s: &str) -> String {
    if s.is_empty() {
        return String::new();
    }
    let act = active().lock().unwrap_or_else(|e| e.into_inner());
    if act.code == "id" {
        return s.to_string();
    }
    tr_locked(&act, s, 0)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn indonesian_and_english() {
        set_language("id", "id");
        assert_eq!(tr("Kirim"), "Kirim");
        set_language("auto", "en");
        assert_eq!(tr("Kirim"), "Send");
        assert_eq!(tr("Tempel (%d)"), "Paste (%d)");
        assert_eq!(
            tr("Backup XAPK: 2 aplikasi ke /sdcard"),
            "Backup XAPK: 2 apps to /sdcard"
        );
        assert_eq!(tr("Tidak ada kunci"), "Tidak ada kunci");
        set_language("id", "id");
    }
}
