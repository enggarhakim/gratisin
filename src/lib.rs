//! Normalise the three catalogues before any data reaches the UI.
use serde_json::{json, Value};
use std::collections::HashSet;

fn between<'a>(s: &'a str, start: &str, end: &str) -> Option<&'a str> {
    Some(s.split_once(start)?.1.split_once(end)?.0.trim())
}
fn entity(name: &str) -> Option<char> {
    match name {
        "quot" => Some('"'),
        "apos" => Some('\''),
        "amp" => Some('&'),
        "lt" => Some('<'),
        "gt" => Some('>'),
        "nbsp" => Some(' '),
        _ => {
            let number = name.strip_prefix('#')?;
            let code = match number.strip_prefix(['x', 'X']) {
                Some(hex) => u32::from_str_radix(hex, 16),
                None => number.parse(),
            };
            char::from_u32(code.ok()?).filter(|c| !c.is_control())
        }
    }
}
// Decode in one pass so "&amp;#39;" stays the literal text "&#39;".
fn decode(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    let mut rest = s;
    while let Some(at) = rest.find('&') {
        out.push_str(&rest[..at]);
        rest = &rest[at + 1..];
        match rest
            .split_once(';')
            .and_then(|(name, tail)| Some((entity(name)?, tail)))
        {
            Some((c, tail)) => {
                out.push(c);
                rest = tail;
            }
            None => out.push('&'),
        }
    }
    out.push_str(rest);
    out
}
fn json_data(s: &str) -> Option<Value> {
    serde_json::from_str(s).ok()
}

fn android(s: &str) -> Option<Value> {
    let mut seen = HashSet::new();
    let items:Vec<_>=s.split("sale-list-item").skip(1).filter_map(|c|{
        if between(c,"price-new\">","<")?!="FREE"{return None}
        let id=between(c,"https://play.google.com/store/apps/details?id=","\"")?.split('&').next()?;
        if !id.contains('.')||!id.bytes().all(|b|b.is_ascii_alphanumeric()||b==b'.'||b==b'_')||!seen.insert(id){return None}
        let title=decode(between(c,"app-name\">","<")?);
        let image=between(c,"app-icon\"><img src=\"","\"").unwrap_or("");
        Some(json!({"id":format!("play-{id}"),"title":title,"publisher":decode(between(c,"app-dev\">","<").unwrap_or("")),
        "platforms":"Google Play","type":"Mobile","image":image,"worth":between(c,"price-old\">","<"),
        "open_giveaway_url":format!("https://play.google.com/store/apps/details?id={id}&gl=ID")}))
    }).collect();
    (!items.is_empty()).then_some(Value::Array(items))
}
fn candidate_ids(s: &str) -> Option<String> {
    let mut seen = HashSet::new();
    let ids: Vec<_> = s
        .split("/us/itunes/apps/")
        .skip(1)
        .filter_map(|p| p.split_once('/').map(|x| x.0))
        .filter(|id| {
            (6..=12).contains(&id.len())
                && id.bytes().all(|b| b.is_ascii_digit())
                && seen.insert(*id)
        })
        .take(50)
        .collect();
    (!ids.is_empty()).then(|| ids.join(","))
}
fn apple(s: &str) -> Option<Value> {
    let data = json_data(s)?;
    let items:Vec<_>=data["results"].as_array()?.iter().filter_map(|a|{
        if a["price"].as_f64()? != 0.0 || a["currency"]!="IDR" {return None}
        let id=a["trackId"].as_u64()?;
        Some(json!({"id":format!("ios-{id}"),"title":a["trackName"].as_str()?,"image":a["artworkUrl100"],
        "platforms":"App Store","type":if a["primaryGenreName"]=="Games"||a["primaryGenreId"]==6014{"Game"}else if a["primaryGenreName"].is_string(){"App"}else{"Mobile"},
        "publisher":a["artistName"],"description":a["description"].as_str().unwrap_or("").chars().take(800).collect::<String>(),
        "open_giveaway_url":format!("https://apps.apple.com/id/app/id{id}")}))
    }).collect();
    Some(Value::Array(items))
}
// None marks a row missing a field the UI needs.
fn giveaway(g: &Value) -> Option<Value> {
    let id = g["id"].as_u64()?;
    g["title"].as_str()?;
    g["type"].as_str()?;
    g["platforms"].as_str()?;
    g["open_giveaway_url"].as_str()?;
    let mut item = g.clone();
    item["id"] = json!(format!("gp-{id}"));
    Some(item)
}
fn gamerpower(s: &str) -> Option<Value> {
    let data = json_data(s)?;
    if data["status"] == 0 {
        return Some(json!([]));
    }
    let mut items = vec![];
    let mut malformed = false;
    for g in data.as_array()? {
        if g["status"] != "Active" || g["type"] == "Other" || g["platforms"] == "VR" {
            continue;
        }
        let Some(item) = giveaway(g) else {
            malformed = true;
            continue;
        };
        if item["open_giveaway_url"]
            .as_str()?
            .starts_with("https://www.gamerpower.com/")
        {
            items.push(item);
        }
    }
    // Only unreadable rows: report a failure so the saved list is kept.
    (!items.is_empty() || !malformed).then_some(Value::Array(items))
}
/// Name of the store a link opens, or None for any other website.
fn store_of(url: &str) -> Option<&'static str> {
    let host = url
        .strip_prefix("https://")?
        .split(['/', '?', '#'])
        .next()?
        .to_lowercase();
    [
        ("steampowered.com", "Steam"),
        ("epicgames.com", "Epic Games Store"),
        ("gog.com", "GOG"),
        ("itch.io", "Itch.io"),
        ("xbox.com", "Xbox"),
        ("playstation.com", "PlayStation"),
        ("nintendo.com", "Nintendo"),
        ("play.google.com", "Android"),
        ("apps.apple.com", "iOS"),
        ("itunes.apple.com", "iOS"),
    ]
    .into_iter()
    .find(|(domain, _)| {
        host.strip_suffix(domain)
            .is_some_and(|head| head.is_empty() || head.ends_with('.'))
    })
    .map(|(_, name)| name)
}
/// The product page a link opens, however the address is written, or None for
/// pages that can hold several offers.
fn product_page(url: &str) -> Option<String> {
    let rest = url.strip_prefix("https://")?;
    let (address, query) = match rest.split('#').next()?.split_once('?') {
        Some((a, q)) => (a, q),
        None => (rest.split('#').next()?, ""),
    };
    let (host, path) = address.split_once('/')?;
    let host = host.to_lowercase();
    let parts: Vec<_> = path.split('/').filter(|p| !p.is_empty()).collect();
    let after = |name: &str| {
        let at = parts.iter().position(|p| *p == name)?;
        parts.get(at + 1).map(|p| p.to_lowercase())
    };
    // The same giveaway is listed on na., eu. and www.alienwarearena.com.
    if host == "alienwarearena.com" || host.ends_with(".alienwarearena.com") {
        return Some(format!("alienware/{}", after("show")?));
    }
    let store = store_of(url)?;
    let id = match store {
        "Steam" => ["app", "sub", "bundle"]
            .iter()
            .find_map(|kind| Some(format!("{kind}/{}", after(kind)?)))?,
        "Epic Games Store" => after("p").or_else(|| after("bundles"))?,
        "GOG" => after("game")?,
        "Itch.io" => format!("{host}/{}", parts.first()?.to_lowercase()),
        "Android" => query
            .split('&')
            .find_map(|p| p.strip_prefix("id="))?
            .to_owned(),
        "iOS" => parts
            .iter()
            .find(|p| p.strip_prefix("id").is_some_and(|n| n.parse::<u64>().is_ok()))?
            .to_string(),
        _ => return None,
    };
    Some(format!("{store}/{id}"))
}
/// Categories shown in the app. Codes for games that belong to no store or
/// console go to "Bonus".
fn tags(g: &Value) -> Vec<&'static str> {
    let direct = g["link"].as_str().and_then(store_of);
    let mut out: Vec<&'static str> = direct.into_iter().collect();
    for name in g["platforms"].as_str().unwrap_or("").split(',') {
        let p = name.trim().to_lowercase();
        let tag = match p.as_str() {
            "steam" => "Steam",
            "epic games store" => "Epic Games Store",
            "gog" => "GOG",
            "itch.io" | "itchio" => "Itch.io",
            "android" | "google play" => "Android",
            "ios" | "app store" => "iOS",
            "drm-free" => "DRM-Free",
            _ if p.starts_with("xbox") => "Xbox",
            _ if p.starts_with("playstation") => "PlayStation",
            _ if p.starts_with("nintendo") => "Nintendo",
            _ => continue,
        };
        if !out.contains(&tag) {
            out.push(tag);
        }
    }
    if out.is_empty() {
        out.push("Bonus");
    }
    out
}
// The storefront and "Giveaway" suffix describe a listing, not the product.
fn identity(g: &Value) -> Option<String> {
    let mut t = g["title"].as_str()?.trim().to_lowercase();
    let category = match g["type"].as_str()? {
        "DLC" | "Loot" => "loot",
        "Early Access" | "Beta" => "beta",
        "Game" | "Mobile" | "App" => "product",
        _ => "other",
    };
    if g["id"].as_str()?.starts_with("gp-") || g["id"].as_str()?.starts_with("pc-") {
        loop {
            let old = t.len();
            for suffix in [
                " key giveaway",
                " giveaway",
                " (epic games store)",
                " (epic games)",
                " (steam)",
                " (itch.io)",
                " (itchio)",
                " (gog)",
                " (indiegala)",
                " (mobile)",
                " (android)",
                " (ios)",
                " (drm-free)",
                " (xbox)",
                " (playstation)",
                " (nintendo switch)",
            ] {
                if let Some(head) = t.strip_suffix(suffix) {
                    t = head.trim_end().to_owned();
                    break;
                }
            }
            if old == t.len() {
                break;
            }
        }
    }
    let key: String = t
        .chars()
        .filter(|c| c.is_alphanumeric() || *c == '+')
        .collect();
    Some(format!(
        "{category}:{}",
        if key.is_empty() { &t } else { &key }
    ))
}

fn merge(s: &str) -> Option<Value> {
    let groups = json_data(s)?;
    let lists: Vec<_> = groups
        .as_array()?
        .iter()
        .filter_map(Value::as_array)
        .collect();
    let mut result: Vec<Value> = vec![];
    let mut seen = HashSet::new();
    let mut by_title = std::collections::HashMap::<String, usize>::new();
    let mut by_url = std::collections::HashMap::<String, usize>::new();
    let mut by_page = std::collections::HashMap::<String, usize>::new();
    for n in 0..lists.iter().map(|l| l.len()).max().unwrap_or(0) {
        for group in &lists {
            let Some(item) = group.get(n) else { continue };
            let Some(key) = identity(item) else { continue };
            let Some(id) = item["id"].as_str() else {
                continue;
            };
            let Some(url) = item["open_giveaway_url"].as_str() else {
                continue;
            };
            if !seen.insert(id) {
                continue;
            }
            let target = item["link"].as_str().unwrap_or(url);
            // Several DLC giveaways can open the same store page, so there only
            // whole games count as the same product.
            let page = product_page(target)
                .filter(|p| !key.starts_with("loot:") || p.starts_with("alienware/"));
            let same_url = by_url.get(url).copied();
            let idx = same_url
                .or_else(|| page.as_ref().and_then(|p| by_page.get(p).copied()))
                .or_else(|| by_title.get(&key).copied())
                .unwrap_or_else(|| {
                    result.push(json!({"key":key,"offers":[]}));
                    result.len() - 1
                });
            by_title.insert(key, idx);
            let same_page = page.is_some_and(|p| by_page.insert(p, idx).is_some());
            // Two sources can list the same offer in the same store: keep the first.
            let store = json!(store_of(target));
            let listed = !store.is_null()
                && result[idx]["offers"]
                    .as_array()?
                    .iter()
                    .any(|o| o["store"] == store);
            if same_url.is_some() || same_page || listed {
                // The one that is kept still learns the exact end time.
                if item["ends"].is_string() {
                    for offer in result[idx]["offers"].as_array_mut()? {
                        if offer["store"] == store && !offer["ends"].is_string() {
                            offer["ends"] = item["ends"].clone();
                            offer["end_date"] = item["end_date"].clone();
                        }
                    }
                }
            } else {
                by_url.insert(url.to_owned(), idx);
                let mut offer = item.clone();
                offer["tags"] = json!(tags(item));
                offer["store"] = store;
                result[idx]["offers"].as_array_mut()?.push(offer);
            }
        }
    }
    Some(Value::Array(result))
}

// Use the previous US storefront price only when explicitly supplied.
fn price_map(s: &str) -> Option<Value> {
    let mut out = json!({});
    if let Some(state) = between(s, "id=\"ng-state\"", "</script>")
        .and_then(|v| v.split_once('>'))
        .and_then(|p| json_data(p.1))
    {
        for v in state.as_object()?.values() {
            if let Some(apps) = v.pointer("/b/results/apps").and_then(Value::as_array) {
                for a in apps {
                    if a["currency"] == "USD" && a["price"].as_f64() == Some(0.0) {
                        if let (Some(id), Some(price)) =
                            (a["idInStore"].as_str(), a["priceBefore"].as_f64())
                        {
                            if price > 0.0 {
                                out[id] = json!(format!("${price:.2}"));
                            }
                        }
                    }
                }
            }
        }
    }
    Some(out)
}
pub fn process(op: i32, s: &str) -> Option<String> {
    match op {
        2 => return candidate_ids(s),
        6 => return Some(decode(s)),
        _ => {}
    }
    Some(
        match op {
            0 => gamerpower(s),
            5 => price_map(s),
            1 => android(s),
            3 => apple(s),
            4 => merge(s),
            _ => None,
        }?
        .to_string(),
    )
}

#[cfg(target_os = "android")]
#[no_mangle]
pub extern "system" fn Java_id_nggr_gratisin_Catalog_process(
    mut env: jni::JNIEnv,
    _class: jni::objects::JClass,
    op: i32,
    input: jni::objects::JString,
) -> jni::sys::jstring {
    let Ok(text) = env.get_string(&input) else {
        return std::ptr::null_mut();
    };
    let value: String = text.into();
    process(op, &value)
        .and_then(|s| env.new_string(s).ok())
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn apple_genres() {
        let rows=apple(r#"{"results":[{"trackId":1,"trackName":"a","currency":"IDR","price":0,"primaryGenreId":6014},{"trackId":2,"trackName":"b","currency":"IDR","price":0,"primaryGenreName":"Utilities"}]}"#).unwrap();
        assert_eq!(rows[0]["type"], "Game");
        assert_eq!(rows[1]["type"], "App");
    }
    #[test]
    fn only_id_free() {
        let rows=apple(r#"{"results":[{"trackId":1,"trackName":"a","currency":"IDR","price":0},{"trackId":2,"trackName":"b","currency":"IDR","price":500},{"trackId":3,"trackName":"c","currency":"USD","price":0}]}"#).unwrap();
        assert_eq!(rows.as_array().unwrap().len(), 1);
    }
    #[test]
    fn valid_ids() {
        assert_eq!(
            candidate_ids("/us/itunes/apps/123456/foo /us/itunes/apps/not-id/foo").unwrap(),
            "123456"
        );
    }
    #[test]
    fn cross_store_offers() {
        let a = json!({"id":"gp-1","title":"Hello! (Epic Games) Giveaway","type":"Game","open_giveaway_url":"url1"});
        let b = json!({"id":"play-2","title":"HELLO","type":"Mobile","open_giveaway_url":"url2"});
        let c = json!({"id":"gp-3","title":"Hello (Steam) Giveaway","type":"DLC","open_giveaway_url":"url3"});
        let d =
            json!({"id":"gp-4","title":"Different name","type":"Game","open_giveaway_url":"url1"});
        let v = merge(&json!([[a, a, c, d], [b]]).to_string()).unwrap();
        assert_eq!(v.as_array().unwrap().len(), 2);
        assert_eq!(v[0]["offers"].as_array().unwrap().len(), 2);
        assert_eq!(v[1]["key"], "loot:hello");
    }
    #[test]
    fn keep_sequels_and_distinct_dlc() {
        let key = |t: &str| identity(&json!({"title":t,"type":"DLC","id":"gp-1"})).unwrap();
        assert_ne!(key("X 2 (Steam) Giveaway"), key("X (Steam) Giveaway"));
        assert_ne!(key("X: Pack A"), key("X: Pack B"));
    }
    #[test]
    fn no_fake_price() {
        assert_eq!(price_map("missing").unwrap(), json!({}));
    }
    #[test]
    fn reject_invalid() {
        assert!(android("<html>unavailable</html>").is_none());
        assert!(apple("{}").is_none());
    }
    #[test]
    fn skip_malformed_giveaways() {
        let good = json!({"id":1,"title":"A","type":"Game","platforms":"PC","status":"Active","open_giveaway_url":"https://www.gamerpower.com/open/a"});
        let mut rows = vec![good.clone()];
        for field in ["id", "title", "type", "platforms", "open_giveaway_url"] {
            let mut bad = good.clone();
            bad[field] = Value::Null;
            rows.push(bad);
        }
        let v = gamerpower(&json!(rows).to_string()).unwrap();
        assert_eq!(v.as_array().unwrap().len(), 1);
        assert_eq!(v[0]["id"], "gp-1");
        // Nothing readable means the format changed: keep the saved data instead.
        assert!(gamerpower(&json!(rows[1..]).to_string()).is_none());
        // Valid but filtered rows are a genuine empty result.
        let mut expired = good;
        expired["status"] = json!("Expired");
        assert_eq!(gamerpower(&json!([expired]).to_string()).unwrap(), json!([]));
    }
    #[test]
    fn html_entities() {
        assert_eq!(decode("Tom&#039;s &amp; &quot;Co&quot;"), "Tom's & \"Co\"");
        assert_eq!(decode("A&#8217;B &#x2019; &lt;3 &apos;"), "A\u{2019}B \u{2019} <3 '");
        assert_eq!(decode("&amp;#039;"), "&#039;");
        assert_eq!(decode("R&D &bogus; &#xZZ; &#0; caf\u{e9} &"), "R&D &bogus; &#xZZ; &#0; caf\u{e9} &");
    }
    #[test]
    fn categories_follow_the_listed_platforms() {
        let tag = |platforms: &str, link: &str| tags(&json!({"platforms":platforms,"link":link}));
        assert_eq!(tag("PC, Steam", "https://store.steampowered.com/app/1/"), ["Steam"]);
        assert_eq!(tag("PC, Steam", "https://www.alienwarearena.com/x"), ["Steam"]);
        assert_eq!(tag("PC, Epic Games Store", "https://store.epicgames.com/p/x"), ["Epic Games Store"]);
        assert_eq!(tag("PC, Itch.io, DRM-Free", "https://dev.itch.io/x"), ["Itch.io", "DRM-Free"]);
        assert_eq!(tag("PC, DRM-Free", "https://indiegala.com/x"), ["DRM-Free"]);
        assert_eq!(tag("PC, Steam, Playstation 5, Playstation 4", "https://x.com/"), ["Steam", "PlayStation"]);
        assert_eq!(tag("PC", "https://x.com/"), ["Bonus"]);
        assert_eq!(tag("Xbox One, Xbox Series X|S", "https://www.xbox.com/x"), ["Xbox"]);
        assert_eq!(tag("PC", "https://www.gog.com/x"), ["GOG"]);
        assert_eq!(tags(&json!({"platforms":"PC, Steam"})), ["Steam"]);
        assert_eq!(tags(&json!({"platforms":"Google Play"})), ["Android"]);
    }
    #[test]
    fn same_offer_from_two_sources() {
        let a = json!({"id":"gp-1","title":"Beat (Epic Games) Giveaway","type":"Game","platforms":"PC, Epic Games Store","open_giveaway_url":"u1","link":"https://store.epicgames.com/en-US/p/beat-1"});
        let b = json!({"id":"epic-2","title":"BEAT","type":"Game","platforms":"PC, Epic Games Store","open_giveaway_url":"u2","link":"https://store.epicgames.com/p/beat-1"});
        let v = merge(&json!([[a], [b]]).to_string()).unwrap();
        assert_eq!(v.as_array().unwrap().len(), 1);
        assert_eq!(v[0]["offers"].as_array().unwrap().len(), 1);
        assert_eq!(v[0]["offers"][0]["id"], "gp-1");
    }
    #[test]
    fn one_card_per_product_page() {
        let offer = |id: &str, title: &str, kind: &str, open: &str, link: Option<&str>| {
            json!({"id":id,"title":title,"type":kind,"platforms":"PC","open_giveaway_url":open,"link":link})
        };
        let cards = |a: Value, b: Value| merge(&json!([[a], [b]]).to_string()).unwrap();
        let single = |v: Value| v.as_array().unwrap().len() == 1 && v[0]["offers"].as_array().unwrap().len() == 1;
        // Same page, other title and locale. The exact end time is kept.
        let mut b = offer("epic-2", "Beat: Definitive", "Game", "u2", Some("https://store.epicgames.com/p/beat-1"));
        b["ends"] = json!("2026-12-28T16:00:00.000Z");
        let v = cards(offer("gp-1", "Beat", "Game", "u1", Some("https://store.epicgames.com/en-US/p/beat-1?x=1")), b);
        assert_eq!(v[0]["offers"][0]["ends"], "2026-12-28T16:00:00.000Z");
        assert!(single(v));
        // Google Play from GamerPower and AppSales.
        assert!(single(cards(
            offer("gp-1", "Pro app", "Game", "u1", Some("https://play.google.com/store/apps/details?hl=en&id=a.b")),
            offer("play-a.b", "Pro app: tools", "Mobile", "https://play.google.com/store/apps/details?id=a.b&gl=ID", None),
        )));
        // Regional copies of one Alienware giveaway.
        assert!(single(cards(
            offer("gp-1", "Pack A", "DLC", "u1", Some("https://na.alienwarearena.com/ucf/show/12/boards/x")),
            offer("gp-2", "Pack A key", "DLC", "u2", Some("https://www.alienwarearena.com/ucf/show/12/boards/x")),
        )));
        // Different DLC claimed on the page of the same game, and pages that hold several offers.
        for link in ["https://store.steampowered.com/app/1/", "https://www.bungie.net/en/user/coderedemption"] {
            let v = cards(offer("gp-1", "Pack A", "DLC", "u1", Some(link)), offer("gp-2", "Pack B", "DLC", "u2", Some(link)));
            assert_eq!(v.as_array().unwrap().len(), 2);
        }
        assert_eq!(product_page("https://store.epicgames.com/mobile?lang=en-US"), None);
    }
    #[test]
    fn lookalike_hosts_are_not_stores() {
        assert_eq!(store_of("https://fakesteampowered.com/"), None);
        assert_eq!(store_of("https://steampowered.com.evil.net/"), None);
        assert_eq!(store_of("https://x.net/?u=https://store.steampowered.com/"), None);
        assert_eq!(store_of("http://store.steampowered.com/"), None);
    }
}
