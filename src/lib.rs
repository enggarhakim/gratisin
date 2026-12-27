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
        "platforms":"App Store","type":if a["primaryGenreName"]=="Games"{"Game"}else{"App"},
        "publisher":a["artistName"],"description":a["description"].as_str().unwrap_or("").chars().take(800).collect::<String>(),
        "open_giveaway_url":format!("https://apps.apple.com/id/app/id{id}")}))
    }).collect();
    Some(Value::Array(items))
}
fn pc(s: &str) -> Option<Value> {
    let data = json_data(s)?;
    let mut items = vec![];
    for g in data.as_array()? {
        if !g["open_giveaway_url"]
            .as_str()?
            .starts_with("https://www.gamerpower.com/")
        {
            continue;
        }
        let mut item = g.clone();
        item["id"] = json!(format!("pc-{}", g["id"].as_u64()?));
        items.push(item);
    }
    Some(Value::Array(items))
}
fn merge(s: &str) -> Option<Value> {
    let groups = json_data(s)?;
    let lists: Vec<_> = groups
        .as_array()?
        .iter()
        .filter_map(Value::as_array)
        .collect();
    let mut result = vec![];
    for n in 0..lists.iter().map(|l| l.len()).max().unwrap_or(0) {
        for group in &lists {
            if let Some(item) = group.get(n) {
                result.push(item.clone())
            }
        }
    }
    Some(Value::Array(result))
}
pub fn process(op: i32, s: &str) -> Option<String> {
    if op == 2 {
        return candidate_ids(s);
    }
    Some(
        match op {
            0 => pc(s),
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
    fn balanced() {
        assert_eq!(merge("[[1,2],[3],[4,5]]").unwrap(), json!([1, 3, 4, 2, 5]));
    }
    #[test]
    fn reject_invalid() {
        assert!(android("<html>unavailable</html>").is_none());
        assert!(apple("{}").is_none());
    }
}
