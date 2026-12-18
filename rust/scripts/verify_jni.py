#!/usr/bin/env python3
"""Periksa kontrak JNI Android AirFTP.

Skrip ini membuktikan:
1. Setiap `external fun` di Native.kt punya fungsi Rust dengan nama, urutan
   parameter, tipe JNI, dan tipe kembali yang cocok.
2. Library native bernama `lib<loadLibrary>.so` (cdylib) dan semua target ABI
   di Gradle sama dengan target cargo-ndk.
3. Tidak ada sumber/build C++ atau CMake yang tersisa di repo/konfigurasi.
4. Bila berkas .so diberikan/ditemukan, simbol JNI yang diekspor sama persis
   dengan deklarasi Kotlin.

Pakai:
    python3 rust/scripts/verify_jni.py
    python3 rust/scripts/verify_jni.py --so path/ke/libairftp.so
    python3 rust/scripts/verify_jni.py --static-only
"""

from __future__ import annotations

import argparse
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
KT_PATH = ROOT / "app/src/main/kotlin/com/udyneos/airftp/Native.kt"
RS_PATH = ROOT / "rust/airftp-native/src/lib.rs"
NATIVE_CARGO = ROOT / "rust/airftp-native/Cargo.toml"
GRADLE_PATH = ROOT / "app/build.gradle.kts"

JNI_PREFIX = "Java_com_udyneos_airftp_Native_"

# Tipe Kotlin (tanpa spasi) -> tipe parameter Rust JNI.
PARAM_TYPES = {
    "Int": "jint",
    "Long": "jlong",
    "Float": "jfloat",
    "Double": "jdouble",
    "Boolean": "jboolean",
    "String": "JString",
    "ByteArray?": "JByteArray",
    "Array<String>": "JObjectArray",
    "LongArray": "JLongArray",
    "BooleanArray": "JBooleanArray",
    "IntArray": "JIntArray",
    "java.nio.ByteBuffer?": "JByteBuffer",
}

RETURN_TYPES = {
    None: None,
    "Unit": None,
    "String": "jstring",
    "Boolean": "jboolean",
}

FORBIDDEN_EXT = {".c", ".cc", ".cpp", ".cxx", ".c++", ".h", ".hh", ".hpp", ".hxx"}
SCAN_EXT = {
    ".gradle", ".kts", ".yml", ".yaml", ".sh", ".bash", ".bat", ".ps1",
    ".properties", ".toml", ".json", ".xml", ".pro", ".mk",
}
FORBIDDEN_PATTERNS = [
    (re.compile(r"externalNativeBuild"), "externalNativeBuild"),
    (re.compile(r"CMakeLists"), "CMakeLists"),
    (re.compile(r"\bcmake\b", re.I), "cmake"),
    (re.compile(r"cppFlags"), "cppFlags"),
    (re.compile(r"FetchContent"), "FetchContent"),
    (re.compile(r"app/src/main/cpp"), "app/src/main/cpp"),
    (re.compile(r"\bimgui\b", re.I), "imgui"),
]

errors: list[str] = []
notes: list[str] = []


def fail(msg: str) -> None:
    errors.append(msg)


def split_params(raw: str) -> list[str]:
    raw = raw.strip()
    if not raw:
        return []
    # Semua tipe di kontrak ini tidak memuat koma di dalam generik.
    return [p.strip() for p in raw.split(",") if p.strip()]


def parse_kotlin() -> tuple[str, dict[str, dict]]:
    text = KT_PATH.read_text(encoding="utf-8")
    m = re.search(r'System\.loadLibrary\("([^"]+)"\)', text)
    if not m:
        fail("Native.kt tidak memanggil System.loadLibrary")
        load_name = ""
    else:
        load_name = m.group(1)

    decls: dict[str, dict] = {}
    pat = re.compile(
        r"external\s+fun\s+(\w+)\s*\(([^)]*)\)\s*(?::\s*([A-Za-z0-9_.?]+))?",
        re.S,
    )
    for name, raw_params, ret in pat.findall(text):
        ret = ret.strip() or None
        params: list[str] = []
        bad = False
        for p in split_params(raw_params):
            if ":" not in p:
                fail(f"Native.kt: parameter {name}({p}) tidak punya tipe")
                bad = True
                continue
            pname, ptype = p.split(":", 1)
            ptype = ptype.strip()
            if ptype not in PARAM_TYPES:
                fail(f"Native.kt: tipe parameter {name}.{pname.strip()} = '{ptype}' belum dipetakan")
                bad = True
            else:
                params.append(PARAM_TYPES[ptype])
        if bad:
            continue
        if ret not in RETURN_TYPES:
            fail(f"Native.kt: tipe kembali {name} = '{ret}' belum dipetakan")
            continue
        expected_ret = RETURN_TYPES[ret]
        if name in decls:
            fail(f"Native.kt: deklarasi ganda untuk {name}")
        decls[name] = {"params": params, "ret": expected_ret}
    return load_name, decls


def parse_rust() -> dict[str, dict]:
    text = RS_PATH.read_text(encoding="utf-8")
    pat = re.compile(
        r'#\[unsafe\(no_mangle\)\]\s*pub\s+extern\s+"system"\s+fn\s+'
        r'(' + re.escape(JNI_PREFIX) + r'\w+)\s*\((.*?)\)\s*'
        r'(?:->\s*([A-Za-z0-9_]+))?\s*\{',
        re.S,
    )
    funcs: dict[str, dict] = {}
    for sym, raw_params, ret in pat.findall(text):
        params: list[str] = []
        ok = True
        for p in split_params(raw_params):
            if ":" not in p:
                fail(f"lib.rs: parameter {sym}({p}) tidak bisa dibaca")
                ok = False
                continue
            ptype = p.rsplit(":", 1)[1].strip()
            params.append(ptype)
        if not ok:
            continue
        funcs[sym] = {"params": params, "ret": ret.strip() if ret.strip() else None}
    return funcs


def check_contract(kotlin: dict[str, dict], rust: dict[str, dict]) -> None:
    expected_syms = {JNI_PREFIX + name: d for name, d in kotlin.items()}
    for sym, kd in expected_syms.items():
        if sym not in rust:
            fail(f"Simbol Rust hilang: {sym} (untuk Native.{sym[len(JNI_PREFIX):]})")
            continue
        rd = rust[sym]
        want_params = ["JNIEnv", "JClass"] + kd["params"]
        if rd["params"] != want_params:
            fail(
                f"Signature parameter salah untuk {sym[len(JNI_PREFIX):]}:\n"
                f"    Kotlin -> {want_params}\n"
                f"    Rust   -> {rd['params']}"
            )
        if rd["ret"] != kd["ret"]:
            fail(
                f"Tipe kembali salah untuk {sym[len(JNI_PREFIX):]}: "
                f"Kotlin -> {kd['ret']}, Rust -> {rd['ret']}"
            )
    for sym in rust:
        if sym not in expected_syms:
            fail(f"Fungsi JNI Rust tidak punya deklarasi Kotlin: {sym}")


def check_build_config(load_name: str) -> tuple[list[str], list[str]]:
    gradle = GRADLE_PATH.read_text(encoding="utf-8")
    cargo = NATIVE_CARGO.read_text(encoding="utf-8")

    # crate-type dan nama library.
    lib_name = None
    crate_type = None
    section = ""
    for line in cargo.splitlines():
        s = line.strip()
        if s.startswith("[") and s.endswith("]"):
            section = s
            continue
        if section == "[lib]":
            m = re.match(r'name\s*=\s*"([^"]+)"', s)
            if m:
                lib_name = m.group(1)
            m = re.match(r'crate-type\s*=\s*\[(.*?)\]', s)
            if m:
                crate_type = [x.strip().strip('"') for x in m.group(1).split(",") if x.strip()]
    if lib_name != load_name:
        fail(f"Nama library Rust '{lib_name}' tidak sama dengan System.loadLibrary(\"{load_name}\")")
    if not crate_type or "cdylib" not in crate_type:
        fail(f"crate-type airftp-native harus memuat cdylib, sekarang {crate_type}")

    if "externalNativeBuild" in gradle:
        fail("app/build.gradle.kts masih memakai externalNativeBuild")
    if re.search(r"\bcmake\b", gradle, re.I):
        fail("app/build.gradle.kts masih merujuk CMake")

    m = re.search(r'jniLibs\.srcDir\(rustJniDir\)', gradle)
    if not m:
        fail("app/build.gradle.kts tidak memasang rustJniDir sebagai jniLibs")

    m = re.search(r'abiFilters\s*\+=\s*listOf\(([^)]*)\)', gradle)
    if not m:
        fail("abiFilters tidak ditemukan di app/build.gradle.kts")
        abis: list[str] = []
    else:
        abis = re.findall(r'"([^"]+)"', m.group(1))

    ndk_targets = re.findall(r'"-t",\s*"([^"]+)"', gradle)
    if not ndk_targets:
        fail("Task cargoBuild tidak memuat target cargo-ndk (-t)")
    if set(abis) != set(ndk_targets):
        fail(f"ABI Gradle {sorted(set(abis))} tidak sama dengan target cargo-ndk {sorted(set(ndk_targets))}")
    if '"-o", outDir.absolutePath' not in gradle:
        fail("Task cargoBuild tidak menulis .so ke folder rustJniDir")
    if '"airftp-native"' not in gradle:
        fail("Task cargoBuild tidak memanggil paket airftp-native")

    m_min = re.search(r"minSdk\s*=\s*(\d+)", gradle)
    m_plat = re.search(r'"--platform",\s*"(\d+)"', gradle)
    if not m_min or not m_plat:
        fail("minSdk atau --platform cargo-ndk tidak ditemukan")
    elif m_min.group(1) != m_plat.group(1):
        fail(f"--platform cargo-ndk ({m_plat.group(1)}) tidak sama dengan minSdk ({m_min.group(1)})")

    # Sumber yang dimuat Kotlin harus muncul sebagai file .so di folder ABI.
    m_task = re.search(r'commandLine\((.*?)\n\s*\)', gradle, re.S)
    if not m_task or "airftp-native" not in m_task.group(1):
        fail("commandLine task cargoBuild tidak lengkap")

    notes.append(f"Library dimuat Kotlin: lib{load_name}.so ({crate_type})")
    notes.append(f"ABI Gradle == cargo-ndk: {', '.join(abis)}; platform {m_plat.group(1) if m_plat else '?'} == minSdk {m_min.group(1) if m_min else '?'}")
    return abis, ndk_targets


def tracked_files() -> list[Path]:
    try:
        out = subprocess.check_output(["git", "ls-files", "-z"], cwd=ROOT)
        files = [ROOT / p.decode("utf-8") for p in out.split(b"\0") if p]
        return [f for f in files if f.exists()]
    except Exception:
        skip = {".git", "target", "build", ".gradle"}
        out_files = []
        for p in ROOT.rglob("*"):
            if p.is_file() and not any(part in skip for part in p.parts):
                out_files.append(p)
        return out_files


def check_repo_clean() -> None:
    if (ROOT / "app/src/main/cpp").exists():
        fail("Folder app/src/main/cpp masih ada")
    for f in tracked_files():
        rel = f.relative_to(ROOT).as_posix()
        if f.suffix.lower() in FORBIDDEN_EXT:
            fail(f"Berkas sumber C/C++ masih ada: {rel}")
        low = f.name.lower()
        if low in {"cmakelists.txt", "android.mk", "application.mk"}:
            fail(f"Berkas build native lama masih ada: {rel}")
        if f.suffix.lower() in SCAN_EXT and low != "cargo.lock":
            try:
                text = f.read_text(encoding="utf-8")
            except UnicodeDecodeError:
                continue
            for rx, label in FORBIDDEN_PATTERNS:
                if rx.search(text):
                    fail(f"Referensi native lama '{label}' ditemukan di {rel}")
    notes.append(f"Audit repo: {len(tracked_files())} berkas dilacak, tidak ada sumber C/C++ atau konfigurasi CMake")


def find_so_files() -> list[Path]:
    cands = [
        "rust/target/debug/libairftp.so",
        "rust/target/release/libairftp.so",
        "rust/target/aarch64-linux-android/debug/libairftp.so",
        "rust/target/aarch64-linux-android/release/libairftp.so",
        "rust/target/armv7-linux-androideabi/debug/libairftp.so",
        "rust/target/armv7-linux-androideabi/release/libairftp.so",
        "app/build/rustJniLibs/arm64-v8a/libairftp.so",
        "app/build/rustJniLibs/armeabi-v7a/libairftp.so",
    ]
    return [ROOT / c for c in cands if (ROOT / c).exists()]


def exported_symbols(so: Path) -> set[str]:
    out = subprocess.check_output(["nm", "-D", "--defined-only", str(so)], text=True, errors="replace")
    syms: set[str] = set()
    for line in out.splitlines():
        parts = line.split()
        if len(parts) >= 3 and parts[1] in {"T", "t", "W", "w"}:
            syms.add(parts[2])
    return syms


def so_arch(so: Path) -> str:
    try:
        out = subprocess.check_output(["readelf", "-h", str(so)], text=True, errors="replace")
        m = re.search(r"Machine:\s+(.+)", out)
        return m.group(1).strip() if m else "?"
    except Exception:
        return "?"


def show_path(p: Path) -> str:
    try:
        return p.resolve().relative_to(ROOT).as_posix()
    except ValueError:
        return str(p)


def check_so(so_list: list[Path], load_name: str, kotlin: dict[str, dict]) -> None:
    if not so_list:
        fail("Tidak ada libairftp.so yang ditemukan; jalankan cargo build dulu atau pakai --static-only")
        return
    expected = {JNI_PREFIX + n for n in kotlin}
    for so in so_list:
        if not so.exists():
            fail(f"Berkas .so tidak ada: {so}")
            continue
        if so.name != f"lib{load_name}.so":
            fail(f"Nama berkas .so salah: {so.name}, seharusnya lib{load_name}.so")
        syms = {s for s in exported_symbols(so) if s.startswith("Java_com_udyneos_airftp_Native_")}
        missing = sorted(expected - syms)
        extra = sorted(syms - expected)
        if missing:
            fail(f"{show_path(so)}: simbol JNI hilang: {', '.join(missing)}")
        if extra:
            fail(f"{show_path(so)}: simbol JNI berlebih: {', '.join(extra)}")
        notes.append(
            f"{show_path(so)}: {len(syms)}/{len(expected)} simbol JNI cocok, arsitektur {so_arch(so)}, ukuran {so.stat().st_size} byte"
        )


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--so", action="append", default=[], help="berkas libairftp.so yang diperiksa (boleh berulang)")
    ap.add_argument("--static-only", action="store_true", help="lewati pemeriksaan simbol .so")
    args = ap.parse_args()

    load_name, kotlin = parse_kotlin()
    rust = parse_rust()
    if not kotlin:
        fail("Tidak ada deklarasi external fun yang terbaca dari Native.kt")
    check_contract(kotlin, rust)
    check_build_config(load_name)
    check_repo_clean()

    if not args.static_only:
        so_list = [Path(p).resolve() for p in args.so] if args.so else find_so_files()
        check_so(so_list, load_name, kotlin)

    print("== Verifikasi kontrak JNI AirFTP ==")
    for n in notes:
        print("  OK  " + n)
    if errors:
        print(f"\nGAGAL: {len(errors)} masalah")
        for e in errors:
            print("  - " + e)
        return 1
    print(f"\nLOLOS: {len(kotlin)} deklarasi external Kotlin cocok dengan {len(rust)} ekspor Rust.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
