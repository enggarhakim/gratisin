//! Normalise the three catalogues before any data reaches the UI.
use serde_json::{json, Value};
use std::collections::HashSet;

fn between<'a>(s: &'a str, start: &str, end: &str) -> Option<&'a str> {
    Some(s.split_once(start)?.1.split_once(end)?.0.trim())
}
fn decode(s: &str) -> String {
    s.replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&#x27;", "'")
        .replace("&amp;", "&")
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
        "platforms":"App Store","type":if a["primaryGenreName"]=="Games"||a["primaryGenreId"]==6014{"Game"}else{"App"},
        "publisher":a["artistName"],"description":a["description"].as_str().unwrap_or("").chars().take(800).collect::<String>(),
        "open_giveaway_url":format!("https://apps.apple.com/id/app/id{id}")}))
    }).collect();
    Some(Value::Array(items))
}
fn gamerpower(s: &str) -> Option<Value> {
    let data = json_data(s)?;
    let mut items = vec![];
    if data["status"] == 0 {
        return Some(json!([]));
    }
    for g in data.as_array()? {
        if g["status"] != "Active" || g["type"] == "Other" || g["platforms"] == "VR" {
            continue;
        }
        if !g["open_giveaway_url"]
            .as_str()?
            .starts_with("https://www.gamerpower.com/")
        {
            continue;
        }
        let mut item = g.clone();
        item["id"] = json!(format!("gp-{}", g["id"].as_u64()?));
        items.push(item);
    }
    Some(Value::Array(items))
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
            let same_url = by_url.get(url).copied();
            let idx = same_url
                .or_else(|| by_title.get(&key).copied())
                .unwrap_or_else(|| {
                    result.push(json!({"key":key,"offers":[]}));
                    result.len() - 1
                });
            by_title.insert(key, idx);
            if same_url.is_none() {
                by_url.insert(url.to_owned(), idx);
                result[idx]["offers"].as_array_mut()?.push(item.clone());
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
fn play_category(html: &str) -> Option<String> {
    for script in html.split("application/ld+json").skip(1) {
        let Some(block) = between(script, ">", "</script>").and_then(json_data) else {
            continue;
        };
        let Some(category) = block["applicationCategory"].as_str() else {
            continue;
        };
        if category == "GAME" || category.starts_with("GAME_") || category == "GameApplication" {
            return Some("Game".into());
        }
        if !category.is_empty()
            && category
                .bytes()
                .all(|b| b.is_ascii_uppercase() || b == b'_')
        {
            return Some("App".into());
        }
    }
    None
}
pub fn process(op: i32, s: &str) -> Option<String> {
    if op == 6 {
        return play_category(s);
    }
    if op == 2 {
        return candidate_ids(s);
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
pub extern "system" fn Java_id_freegames_app_Catalog_process(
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
    fn mobile_categories() {
        for (category, expected) in [("GAME_PUZZLE", "Game"), ("PRODUCTIVITY", "App")] {
            let html = format!(
                r#"<script type="application/ld+json">{{"applicationCategory":"{category}"}}</script>"#
            );
            assert_eq!(play_category(&html).as_deref(), Some(expected));
        }
        assert!(play_category("unavailable").is_none());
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
}
