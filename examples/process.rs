//! Lets tools/collect.py use the app's own parser: `process <op> < input`.
use std::io::Read;
fn main() {
    let op = std::env::args().nth(1).and_then(|v| v.parse().ok()).expect("op");
    let mut text = String::new();
    std::io::stdin().read_to_string(&mut text).expect("input");
    match gratisin::process(op, &text) {
        Some(out) => print!("{out}"),
        None => std::process::exit(1),
    }
}
