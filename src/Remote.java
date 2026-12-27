package id.freegames.app;

import android.content.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

/** Small HTTP helpers, description translation and problem reports. */
final class Remote {
    private Remote() {}

    static HttpURLConnection connect(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(9000);
        c.setReadTimeout(14000);
        c.setUseCaches(false);
        c.setRequestProperty("Cache-Control", "no-cache");
        c.setRequestProperty("User-Agent", "Gratisin Android");
        return c;
    }
    private static String read(HttpURLConnection c) throws IOException {
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > 8000000) throw new IOException("Response too large");
            }
            return out.toString("UTF-8");
        } finally { c.disconnect(); }
    }
    static String get(String url) throws IOException { return read(connect(url)); }
    /** Reads an address of this project, where %s is the repository name. */
    static String project(String address) throws IOException {
        FileNotFoundException missing = null;
        for (String name : Config.NAMES) {
            try { return get(String.format(address, name)); }
            catch (FileNotFoundException e) { missing = e; }
        }
        throw missing;
    }

    /** Where a GamerPower link leads. The destination itself is never contacted. */
    static String landing(String url) throws IOException {
        String at = url;
        for (int hop = 0; hop < 4 && at.startsWith("https://www.gamerpower.com/"); hop++) {
            HttpURLConnection c = connect(at);
            try {
                c.setInstanceFollowRedirects(false);
                int code = c.getResponseCode();
                String next = c.getHeaderField("Location");
                if (code < 300 || code > 399 || next == null) break;
                at = new URL(new URL(at), next).toString().replaceFirst("^http://", "https://");
            } finally { c.disconnect(); }
        }
        if (!at.startsWith("https://") || at.startsWith("https://www.gamerpower.com/")) throw new IOException("No destination");
        return at;
    }

    private static JSONObject relay(JSONObject body) throws Exception {
        if (Config.RELAY.isEmpty()) throw new IOException("No relay");
        HttpURLConnection c = connect(Config.RELAY);
        c.setReadTimeout(25000);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        try (OutputStream out = c.getOutputStream()) { out.write(body.toString().getBytes("UTF-8")); }
        JSONObject reply = new JSONObject(read(c));
        if (!reply.optBoolean("ok")) throw new IOException(reply.optString("error"));
        return reply;
    }

    /** Emails the report to the developer. */
    static String report(String json) throws Exception {
        relay(new JSONObject(json).put("action", "report"));
        return "ok";
    }

    /** Indonesian text, or an exception so the page keeps the original. */
    static String translate(Context ctx, String text, String from) throws Exception {
        SharedPreferences cache = ctx.getSharedPreferences("translations", Context.MODE_PRIVATE);
        String key = from + ":" + UUID.nameUUIDFromBytes(text.getBytes("UTF-8"));
        String saved = cache.getString(key, null);
        if (saved != null) return saved;
        String result;
        try {
            result = relay(new JSONObject().put("action", "translate").put("text", text)).getString("text");
        } catch (Exception e) {
            android.util.Log.w("Gratisin", "Relay unavailable: " + e);
            StringBuilder out = new StringBuilder();
            for (String part : split(text)) out.append(part.trim().isEmpty() ? part : myMemory(part, from));
            result = out.toString();
        }
        SharedPreferences.Editor edit = cache.edit();
        if (cache.getAll().size() > 400) edit.clear();
        edit.putString(key, result).apply();
        return result;
    }
    private static String myMemory(String text, String from) throws Exception {
        JSONObject r = new JSONObject(get("https://api.mymemory.translated.net/get?langpair=" + from + "%7Cid&q=" + URLEncoder.encode(text.trim(), "UTF-8")));
        if (r.optInt("responseStatus") != 200 || r.optBoolean("quotaFinished")) throw new IOException("Translation unavailable");
        String tail = text.substring(text.replaceAll("\\s+$", "").length());
        return Catalog.process(6, r.getJSONObject("responseData").getString("translatedText")) + tail;
    }
    /** MyMemory accepts 500 bytes per request, so cut after sentences and keep line breaks. */
    static List<String> split(String text) throws IOException {
        List<String> out = new ArrayList<>();
        StringBuilder part = new StringBuilder();
        for (String piece : text.split("(?<=\\n)|(?<=[.!?] )|(?<= )")) {
            if (part.length() > 0 && (part.toString() + piece).getBytes("UTF-8").length > 450
                || part.length() > 0 && part.charAt(part.length() - 1) == '\n'
                || part.length() > 250 && part.toString().matches("(?s).*[.!?] ")) {
                out.add(part.toString());
                part.setLength(0);
            }
            part.append(piece);
        }
        if (part.length() > 0) out.add(part.toString());
        return out;
    }
}
