//! Sound to words: 16 kHz mono 16-bit samples on stdin, words on stdout, one a line: start, end, join, text (tabs between).
//! Between the pieces "@ seconds" says how far it is. write MODEL VAD LANG [THREADS] [BEAM]
use std::io::{Read, Write};

#[cfg(any(target_os = "android", target_os = "linux"))]
unsafe extern "C" {
    fn sched_setaffinity(pid: i32, len: usize, set: *const u64) -> i32;
}
/// The big cores of the phone; the helpers follow the thread that starts them.
#[cfg(any(target_os = "android", target_os = "linux"))]
fn big() -> usize {
    let cap: Vec<u64> = (0..64)
        .map_while(|n| std::fs::read_to_string(format!("/sys/devices/system/cpu/cpu{n}/cpu_capacity")).ok())
        .map(|s| s.trim().parse().unwrap_or(0))
        .collect();
    let max = cap.iter().copied().max().unwrap_or(0);
    // two at least: a phone with one largest core has others nearly as fast
    let mut order: Vec<usize> = (0..cap.len()).collect();
    order.sort_by_key(|&i| std::cmp::Reverse(cap[i]));
    let mut mask = [0u64; 16];
    let mut n = 0;
    for &i in &order {
        if max > 0 && (cap[i] * 10 >= max * 9 || n < 2) {
            mask[i / 64] |= 1 << (i % 64);
            n += 1;
        }
    }
    if n > 0 { unsafe { sched_setaffinity(0, 128, mask.as_ptr()) }; }
    n
}

fn main() {
    let a: Vec<String> = std::env::args().collect();
    let fail = |s: &str| -> ! { println!("! {s}"); std::process::exit(1) };
    if a.len() < 4 { fail("write MODEL VAD LANG [THREADS] [BEAM]") }
    let given = a.get(4).and_then(|s| s.parse().ok()).unwrap_or(0usize);
    let cores = if given == 0 { big() } else { 0 };
    let mut m = match tinyasr::Models::load_file(&a[1], &a[2]) { Ok(m) => m, Err(e) => fail(e) };
    let threads = if given > 0 { given } else { cores.clamp(1, 4) };
    m.set_threads(threads);
    println!("# threads {threads}");
    let mut t = match tinyasr::Transcription::new(&m, &a[3], a.get(5).and_then(|s| s.parse().ok()).unwrap_or(0)) { Ok(t) => t, Err(e) => fail(&e) };
    let (mut input, mut out) = (std::io::stdin().lock(), std::io::stdout().lock());
    let mut b = vec![0u8; 32000 * 10];
    loop {
        let mut n = 0;
        while n < b.len() {
            match input.read(&mut b[n..]) { Ok(0) => break, Ok(k) => n += k, Err(_) => break }
        }
        if n > 1 {
            let pcm: Vec<f32> = b[..n & !1].chunks_exact(2).map(|x| i16::from_le_bytes([x[0], x[1]]) as f32 / 32768.0).collect();
            t.push(&pcm);
        }
        let end = n < b.len();
        if end { t.finish() }
        while let Some(ws) = t.next() {
            for w in ws { let _ = writeln!(out, "{:.2}\t{:.2}\t{}\t{}", w.start, w.end, w.join as u8, w.text.replace(['\t', '\n'], " ")); }
            if writeln!(out, "@ {:.2}", t.position()).and_then(|_| out.flush()).is_err() { return }
        }
        if end { break }
    }
    let mem = std::fs::read_to_string("/proc/self/status").ok().and_then(|s| s.lines().find(|l| l.starts_with("VmHWM")).and_then(|l| l.split_whitespace().nth(1).map(str::to_string))).unwrap_or_default();
    let _ = writeln!(out, "# memory {mem}");
}
