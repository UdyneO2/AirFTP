//! Model data yang dikirim Kotlin (Android) atau filesystem lokal (PC) ke UI.

#[derive(Clone, Default)]
pub struct Entry {
    pub name: String,
    pub size: i64,
    pub mtime: i64,
    pub dir: bool,
    pub sel: bool,
}

#[derive(Clone, Default)]
pub struct Item {
    pub name: String,
    pub sub: String,
    pub size: i64,
    pub sel: bool,
}

#[derive(Clone, Default)]
pub struct Pane {
    pub path: String,
    pub err: String,
    pub remote: bool,
    pub entries: Vec<Entry>,
}

#[derive(Clone, Default)]
pub struct Target {
    pub name: String,
    pub state: i32,
    pub on: bool,
}
