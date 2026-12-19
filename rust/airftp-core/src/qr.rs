//! Pembuat QR Code versi 1-10, mode byte, koreksi galat level L.
//! Port langsung dari implementasi lama; hasilnya matriks bool (true = gelap).

const ECC_PER_BLOCK: [usize; 11] = [0, 10, 16, 26, 18, 24, 16, 18, 22, 22, 26];
const TOTAL_CODEWORDS: [usize; 11] = [0, 26, 44, 70, 100, 134, 172, 196, 242, 292, 346];
const TOTAL_BLOCKS: [usize; 11] = [0, 1, 1, 1, 2, 2, 4, 4, 4, 5, 5];
const ALIGN: [[usize; 4]; 11] = [
    [0, 0, 0, 0],
    [0, 0, 0, 0],
    [6, 18, 0, 0],
    [6, 22, 0, 0],
    [6, 26, 0, 0],
    [6, 30, 0, 0],
    [6, 34, 0, 0],
    [6, 22, 38, 0],
    [6, 24, 42, 0],
    [6, 26, 46, 0],
    [6, 28, 50, 0],
];

struct Gf {
    exp: [u8; 512],
    log: [u8; 256],
}

impl Gf {
    fn new() -> Self {
        let mut g = Gf {
            exp: [0; 512],
            log: [0; 256],
        };
        let mut x: u32 = 1;
        for i in 0..255 {
            g.exp[i] = x as u8;
            g.log[x as usize] = i as u8;
            x <<= 1;
            if x & 0x100 != 0 {
                x ^= 0x11D;
            }
        }
        for i in 255..512 {
            g.exp[i] = g.exp[i - 255];
        }
        g
    }
    fn mul(&self, a: u8, b: u8) -> u8 {
        if a != 0 && b != 0 {
            self.exp[self.log[a as usize] as usize + self.log[b as usize] as usize]
        } else {
            0
        }
    }
}

fn rs_generator(gf: &Gf, deg: usize) -> Vec<u8> {
    let mut g = vec![1u8];
    for i in 0..deg {
        let mut n = vec![0u8; g.len() + 1];
        for j in 0..g.len() {
            n[j] ^= g[j];
            n[j + 1] ^= gf.mul(g[j], gf.exp[i]);
        }
        g = n;
    }
    g
}

fn rs_remainder(gf: &Gf, data: &[u8], ecc: usize) -> Vec<u8> {
    let g = rs_generator(gf, ecc);
    let mut r = vec![0u8; ecc];
    for &b in data {
        let f = b ^ r[0];
        r.remove(0);
        r.push(0);
        for i in 0..ecc {
            r[i] ^= gf.mul(g[i + 1], f);
        }
    }
    r
}

fn data_codewords(v: usize) -> usize {
    TOTAL_CODEWORDS[v] - ECC_PER_BLOCK[v] * TOTAL_BLOCKS[v]
}

pub fn encode(text: &str) -> Vec<Vec<bool>> {
    let bytes = text.as_bytes();
    let mut ver = 0usize;
    for v in 1..=10 {
        let cc = if v < 10 { 8 } else { 16 };
        let need = 4 + cc + 8 * bytes.len();
        if need <= data_codewords(v) * 8 {
            ver = v;
            break;
        }
    }
    if ver == 0 {
        return Vec::new();
    }
    let gf = Gf::new();
    let data_cw = data_codewords(ver);
    let mut bits: Vec<bool> = Vec::new();
    let put = |bits: &mut Vec<bool>, val: u32, n: usize| {
        for i in (0..n).rev() {
            bits.push((val >> i) & 1 != 0);
        }
    };
    put(&mut bits, 0x4, 4);
    put(&mut bits, bytes.len() as u32, if ver < 10 { 8 } else { 16 });
    for &c in bytes {
        put(&mut bits, c as u32, 8);
    }
    let cap = data_cw * 8;
    for _ in 0..4 {
        if bits.len() < cap {
            bits.push(false);
        }
    }
    while !bits.len().is_multiple_of(8) {
        bits.push(false);
    }
    let mut data = Vec::new();
    for chunk in bits.chunks(8) {
        let mut x = 0u8;
        for &b in chunk {
            x = (x << 1) | b as u8;
        }
        data.push(x);
    }
    let mut pad = 0xECu8;
    while data.len() < data_cw {
        data.push(pad);
        pad ^= 0xEC ^ 0x11;
    }

    let nb = TOTAL_BLOCKS[ver];
    let ecc = ECC_PER_BLOCK[ver];
    let short_blocks = nb - TOTAL_CODEWORDS[ver] % nb;
    let short_len = TOTAL_CODEWORDS[ver] / nb - ecc;
    let mut blocks: Vec<Vec<u8>> = Vec::new();
    let mut eccs: Vec<Vec<u8>> = Vec::new();
    let mut k = 0;
    for i in 0..nb {
        let len = short_len + if i < short_blocks { 0 } else { 1 };
        let d = data[k..k + len].to_vec();
        k += len;
        eccs.push(rs_remainder(&gf, &d, ecc));
        blocks.push(d);
    }
    let mut all = Vec::new();
    for i in 0..=short_len {
        for b in &blocks {
            if i < b.len() {
                all.push(b[i]);
            }
        }
    }
    for i in 0..ecc {
        for e in &eccs {
            all.push(e[i]);
        }
    }

    let n = ver * 4 + 17;
    let mut m = vec![vec![false; n]; n];
    let mut fnm = vec![vec![false; n]; n];
    let setf = |m: &mut Vec<Vec<bool>>, fnm: &mut Vec<Vec<bool>>, x: i32, y: i32, dark: bool| {
        if x >= 0 && y >= 0 && (x as usize) < n && (y as usize) < n {
            m[y as usize][x as usize] = dark;
            fnm[y as usize][x as usize] = true;
        }
    };
    let finder = |m: &mut Vec<Vec<bool>>, fnm: &mut Vec<Vec<bool>>, cx: i32, cy: i32| {
        for dy in -4i32..=4 {
            for dx in -4i32..=4 {
                let d = dx.abs().max(dy.abs());
                setf(m, fnm, cx + dx, cy + dy, d != 4 && d != 2);
            }
        }
    };
    finder(&mut m, &mut fnm, 3, 3);
    finder(&mut m, &mut fnm, n as i32 - 4, 3);
    finder(&mut m, &mut fnm, 3, n as i32 - 4);
    for i in 0..n {
        if !fnm[6][i] {
            setf(&mut m, &mut fnm, i as i32, 6, i % 2 == 0);
        }
        if !fnm[i][6] {
            setf(&mut m, &mut fnm, 6, i as i32, i % 2 == 0);
        }
    }
    if ver >= 2 {
        let mut list = vec![6usize];
        for &a in &ALIGN[ver][1..4] {
            if a != 0 {
                list.push(a);
            }
        }
        let nl = list.len();
        for a in 0..nl {
            for b in 0..nl {
                if (a == 0 && b == 0) || (a == 0 && b == nl - 1) || (a == nl - 1 && b == 0) {
                    continue;
                }
                let cx = list[a] as i32;
                let cy = list[b] as i32;
                for dy in -2i32..=2 {
                    for dx in -2i32..=2 {
                        setf(
                            &mut m,
                            &mut fnm,
                            cx + dx,
                            cy + dy,
                            dx.abs().max(dy.abs()) != 1,
                        );
                    }
                }
            }
        }
    }
    for i in 0..9 {
        setf(&mut m, &mut fnm, 8, i, false);
        setf(&mut m, &mut fnm, i, 8, false);
    }
    for i in 0..8 {
        setf(&mut m, &mut fnm, n as i32 - 1 - i, 8, false);
        setf(&mut m, &mut fnm, 8, n as i32 - 1 - i, false);
    }
    setf(&mut m, &mut fnm, 8, n as i32 - 8, true);
    if ver >= 7 {
        let mut rem = ver as i32;
        for _ in 0..12 {
            rem = (rem << 1) ^ ((rem >> 11) * 0x1F25);
        }
        let bits_v = ((ver as i32) << 12) | rem;
        for i in 0..18 {
            let bit = (bits_v >> i) & 1 != 0;
            let a = n as i32 - 11 + (i % 3);
            let b = i / 3;
            setf(&mut m, &mut fnm, a, b, bit);
            setf(&mut m, &mut fnm, b, a, bit);
        }
    }

    {
        let mut bi = 0usize;
        let total = all.len() * 8;
        let mut right = n as i32 - 1;
        while right >= 1 {
            if right == 6 {
                right = 5;
            }
            for vert in 0..n as i32 {
                for j in 0..2 {
                    let x = (right - j) as usize;
                    let up = ((right + 1) & 2) == 0;
                    let y = if up {
                        n - 1 - vert as usize
                    } else {
                        vert as usize
                    };
                    if fnm[y][x] {
                        continue;
                    }
                    if bi < total {
                        m[y][x] = (all[bi >> 3] >> (7 - (bi & 7))) & 1 != 0;
                        bi += 1;
                    }
                }
            }
            right -= 2;
        }
    }

    let mask_bit = |mk: usize, x: usize, y: usize| -> bool {
        match mk {
            0 => (x + y).is_multiple_of(2),
            1 => y.is_multiple_of(2),
            2 => x.is_multiple_of(3),
            3 => (x + y).is_multiple_of(3),
            4 => (x / 3 + y / 2).is_multiple_of(2),
            5 => (x * y) % 2 + (x * y) % 3 == 0,
            6 => ((x * y) % 2 + (x * y) % 3).is_multiple_of(2),
            _ => ((x + y) % 2 + (x * y) % 3).is_multiple_of(2),
        }
    };
    let draw_format = |g: &mut Vec<Vec<bool>>, mk: usize| {
        let d = mk as i32;
        let mut rem = d;
        for _ in 0..10 {
            rem = (rem << 1) ^ ((rem >> 9) * 0x537);
        }
        let fb = ((d << 10) | rem) ^ 0x5412;
        let bit = |i: i32| ((fb >> i) & 1) != 0;
        for i in 0..=5 {
            g[i as usize][8] = bit(i);
        }
        g[7][8] = bit(6);
        g[8][8] = bit(7);
        g[8][7] = bit(8);
        for i in 9..15 {
            g[8][(14 - i) as usize] = bit(i);
        }
        for i in 0..8 {
            g[8][n - 1 - i as usize] = bit(i);
        }
        for i in 8..15 {
            g[(n as i32 - 15 + i) as usize][8] = bit(i);
        }
        g[n - 8][8] = true;
    };
    let penalty = |g: &Vec<Vec<bool>>| -> i32 {
        let mut p = 0i32;
        for pass in 0..2 {
            for a in 0..n {
                let mut run = 1;
                for b in 1..n {
                    let cur = if pass == 0 { g[a][b] } else { g[b][a] };
                    let prev = if pass == 0 { g[a][b - 1] } else { g[b - 1][a] };
                    if cur == prev {
                        run += 1;
                        if run == 5 {
                            p += 3;
                        } else if run > 5 {
                            p += 1;
                        }
                    } else {
                        run = 1;
                    }
                }
            }
        }
        for y in 0..n - 1 {
            for x in 0..n - 1 {
                if g[y][x] == g[y][x + 1] && g[y][x] == g[y + 1][x] && g[y][x] == g[y + 1][x + 1] {
                    p += 3;
                }
            }
        }
        const PAT: [usize; 11] = [1, 0, 1, 1, 1, 0, 1, 0, 0, 0, 0];
        for a in 0..n {
            for b in 0..=n - 11 {
                let mut h1 = true;
                let mut h2 = true;
                let mut v1 = true;
                let mut v2 = true;
                for k in 0..11 {
                    if g[a][b + k] != (PAT[k] != 0) {
                        h1 = false;
                    }
                    if g[a][b + k] != (PAT[10 - k] != 0) {
                        h2 = false;
                    }
                    if g[b + k][a] != (PAT[k] != 0) {
                        v1 = false;
                    }
                    if g[b + k][a] != (PAT[10 - k] != 0) {
                        v2 = false;
                    }
                }
                p += 40 * (h1 as i32 + h2 as i32 + v1 as i32 + v2 as i32);
            }
        }
        let mut dark = 0i32;
        for row in g {
            for &b in row {
                dark += b as i32;
            }
        }
        let nn = (n * n) as i32;
        let k = ((dark * 20 - nn * 10).abs() + nn - 1) / nn - 1;
        p + k * 10
    };

    let mut best_p = i32::MAX;
    let mut best_g = Vec::new();
    for mk in 0..8 {
        let mut g = m.clone();
        for y in 0..n {
            for x in 0..n {
                if !fnm[y][x] && mask_bit(mk, x, y) {
                    g[y][x] = !g[y][x];
                }
            }
        }
        draw_format(&mut g, mk);
        let p = penalty(&g);
        if p < best_p {
            best_p = p;
            best_g = g;
        }
    }
    best_g
}

#[cfg(test)]
mod tests {
    use super::encode;

    #[test]
    fn short_text_fits_version_one() {
        let m = encode("hi");
        assert_eq!(m.len(), 21);
        assert!(m.iter().all(|r| r.len() == 21));
        // Pola finder kiri atas: 7x7 dengan pusat gelap.
        for (y, row) in m.iter().enumerate().take(7) {
            for (x, cell) in row.iter().enumerate().take(7) {
                let border = x == 0 || y == 0 || x == 6 || y == 6;
                let core = (2..=4).contains(&x) && (2..=4).contains(&y);
                assert_eq!(*cell, border || core, "cell {},{}", x, y);
            }
        }
    }

    #[test]
    fn pairing_url_encodes() {
        let m = encode("airftp://pair?h=192.168.1.5&p=45123&pin=123456&n=HP");
        let n = m.len();
        assert!((25..=57).contains(&n));
        assert_eq!(n % 4, 1);
        assert!(m.iter().all(|r| r.len() == n));
    }

    #[test]
    fn too_long_text_returns_empty() {
        assert!(encode(&"x".repeat(400)).is_empty());
    }
}
