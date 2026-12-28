package id.nggr.gratisin;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class Catalog extends JobService {
    static { System.loadLibrary("gratisin"); }
    static native String process(int op, String data);
    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("promo", MODE_PRIVATE);
    }
    /** Adds the page each GamerPower link opens. Known answers are kept, so later refreshes only check new offers. */
    private static String resolve(SharedPreferences p,String text) throws Exception {
        if(text==null) throw new IOException();
        JSONArray items=new JSONArray(text);
        JSONObject known=new JSONObject(p.getString("links","{}")),kept=new JSONObject();
        ExecutorService pool=Executors.newFixedThreadPool(8);
        Map<String,Future<String>> pending=new HashMap<>();
        for(int i=0;i<items.length();i++){
            String url=items.getJSONObject(i).getString("open_giveaway_url");
            if(known.has(url)) kept.put(url,known.getString(url));
            else if(!pending.containsKey(url)) pending.put(url,pool.submit(()->Remote.landing(url)));
        }
        pool.shutdown();
        long deadline=SystemClock.elapsedRealtime()+25000;
        for(Map.Entry<String,Future<String>> e:pending.entrySet()){
            try{kept.put(e.getKey(),e.getValue().get(Math.max(1,deadline-SystemClock.elapsedRealtime()),TimeUnit.MILLISECONDS));}
            catch(ExecutionException|TimeoutException ignored){}
        }
        pool.shutdownNow();
        p.edit().putString("links",kept.toString()).apply();
        for(int i=0;i<items.length();i++){
            JSONObject item=items.getJSONObject(i);
            String link=kept.optString(item.getString("open_giveaway_url"));
            if(!link.isEmpty()) item.put("link",link);
        }
        return items.toString();
    }
    /** Remembers how the last contact with a source went. content is null when it failed. */
    private static void mark(SharedPreferences p,String source,String content){
        // Not the class lock: load() holds that while it waits for the workers that call this.
        synchronized(STATUS){try{
            JSONObject all=new JSONObject(p.getString("status","{}"));
            JSONObject s=all.optJSONObject(source);
            if(s==null) s=new JSONObject();
            long now=System.currentTimeMillis();
            s.put("ok",content!=null).put("tried",now);
            if(content!=null){
                if(!s.has("changed")||s.optInt("hash")!=content.hashCode()) s.put("changed",now);
                s.put("synced",now).put("hash",content.hashCode());
            }
            p.edit().putString("status",all.put(source,s).toString()).apply();
        }catch(JSONException ignored){}}
    }
    private static final Object STATUS=new Object();
    private static JSONObject exchange(SharedPreferences p) throws Exception {
        long now=System.currentTimeMillis();
        String previous=p.getString("fx","{}");
        if(now<p.getLong("retryRate",0))return new JSONObject(previous);
        try{
            JSONObject raw=new JSONObject(Remote.get("https://open.er-api.com/v6/latest/USD"));
            double value=raw.getJSONObject("rates").getDouble("IDR");
            if(value<=0||!"USD".equals(raw.getString("base_code"))) throw new IOException();
            JSONObject fx=new JSONObject().put("idr",value).put("asOf",raw.getLong("time_last_update_unix"));
            p.edit().putString("fx",fx.toString()).putLong("retryRate",now+86400000L).apply();
            mark(p,"ExchangeRate",fx.toString());
            return fx;
        }catch(Exception e){
            p.edit().putLong("retryRate",now+3600000L).apply();
            mark(p,"ExchangeRate",null);
            return new JSONObject(previous);
        }
    }
    /** GitHub may skip scheduled runs. After this long GamerPower is read directly as well. */
    private static final long LATE=21600000L,DAY=86400000L;
    /** The list gathered on GitHub, unless it cannot be read. */
    private static JSONObject central(SharedPreferences p) throws Exception {
        long now=System.currentTimeMillis();
        JSONObject feed=new JSONObject(Remote.project(Config.FEED+"?t="+now/300000));
        long made=feed.getLong("generated");
        if(feed.getInt("v")!=1||feed.getJSONArray("items").length()==0) throw new IOException("Feed is empty");
        feed.getJSONObject("status").put("Server",new JSONObject().put("ok",true).put("tried",now).put("synced",made).put("changed",made));
        p.edit().putString("central",feed.toString()).apply();
        return feed;
    }
    /** Straight from GamerPower, for when the gathered list is unavailable or late. late is that list, or null. */
    private static JSONObject direct(SharedPreferences p,JSONObject late) throws Exception {
        ExecutorService pool=Executors.newFixedThreadPool(2);
        Future<JSONObject> rate=pool.submit(()->exchange(p));
        Future<String> offers=pool.submit(()->resolve(p,process(0,Remote.get("https://www.gamerpower.com/api/giveaways"))));
        pool.shutdown();
        JSONArray failed=new JSONArray();
        String text;
        try{
            text=offers.get(48,TimeUnit.SECONDS);
            p.edit().putString("source0",text).apply();
            mark(p,"GamerPower",text);
        }catch(Exception e){
            failed.put("GamerPower");
            mark(p,"GamerPower",null);
            text=p.getString("source0","[]");
        }
        JSONObject fx;
        try{fx=rate.get(2500,TimeUnit.MILLISECONDS);}
        catch(Exception e){fx=new JSONObject(p.getString("fx","{}"));}
        pool.shutdownNow();
        mark(p,"Server",null);
        JSONObject status=new JSONObject(p.getString("status","{}"));
        for(String old:new String[]{"AppSales","CheapCharts","Apple","Epic"}) status.remove(old);
        if(late!=null) status.put("Server",late.getJSONObject("status").getJSONObject("Server"));
        // Nothing fresh at all: the last gathered list is more complete than the last direct one.
        String saved=p.getString("central",null);
        if(failed.length()>0&&saved!=null) return new JSONObject(saved).put("status",status).put("failed",failed);
        // The other sources are only on the gathered list, so keep their last offers for two days.
        JSONObject times=new JSONObject(),last=saved==null?null:new JSONObject(saved);
        JSONArray rest=new JSONArray(),upcoming=new JSONArray();
        if(last!=null&&System.currentTimeMillis()-last.getLong("generated")<2*DAY){
            JSONArray groups=last.getJSONArray("items");
            for(int i=0;i<groups.length();i++){
                JSONArray listed=groups.getJSONObject(i).getJSONArray("offers");
                for(int j=0;j<listed.length();j++)
                    if(!listed.getJSONObject(j).getString("id").startsWith("gp-")) rest.put(listed.getJSONObject(j));
            }
            for(String source:new String[]{"Epic","AppSales","CheapCharts"}){
                JSONObject s=last.getJSONObject("status").optJSONObject(source);
                if(s==null) continue;
                status.put(source,s);
                if(s.has("synced")) times.put(source,s.getLong("synced"));
            }
            if(last.has("upcoming")) upcoming=last.getJSONArray("upcoming");
        }
        if(status.getJSONObject("GamerPower").has("synced")) times.put("GamerPower",status.getJSONObject("GamerPower").getLong("synced"));
        return new JSONObject().put("items",new JSONArray(process(4,"["+text+","+rest+"]"))).put("upcoming",upcoming).put("times",times).put("status",status).put("fx",fx).put("failed",failed);
    }
    static synchronized String load(Context ctx,boolean notify) throws Exception {
        SharedPreferences p=prefs(ctx);
        JSONObject feed=null;
        try{feed=central(p);}
        catch(Exception e){android.util.Log.w("Gratisin","Feed unavailable: "+e);}
        boolean gathered=feed!=null&&System.currentTimeMillis()-feed.getLong("generated")<LATE;
        if(!gathered) feed=direct(p,feed);
        JSONArray items=feed.getJSONArray("items");
        boolean failed=feed.getJSONArray("failed").length()>0;
        Set<String> before=p.getStringSet("products",null);
        Set<String> current=new HashSet<>();
        int total=0;
        for(int j=0;j<items.length();j++){
            String id=items.getJSONObject(j).getString("key");
            if(current.add(id)&&before!=null&&!before.contains(id))total++;
        }
        // An incomplete list must not make the missing offers look new next time.
        if((failed||!gathered)&&before!=null)current.addAll(before);
        if(items.length()>0)p.edit().putStringSet("products",current).apply();
        if(notify&&total>0&&enabled(ctx))
            post(ctx,42,total+(prefs(ctx).getBoolean("en",false)?" new offers to explore":" promo gratis baru"));
        return feed.toString();
    }
    static boolean allowed(Context ctx){
        if(Build.VERSION.SDK_INT>=33&&ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)return false;
        NotificationManager nm=(NotificationManager)ctx.getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=24&&!nm.areNotificationsEnabled())return false;
        if(Build.VERSION.SDK_INT>=26&&nm.getNotificationChannel("offers")!=null&&nm.getNotificationChannel("offers").getImportance()==0)return false;
        return true;
    }
    static boolean enabled(Context ctx){return prefs(ctx).getBoolean("on",false)&&allowed(ctx);}
    static void toggle(Context ctx,boolean on){prefs(ctx).edit().putBoolean("on",on&&allowed(ctx)).apply();}
    /** Keeps the saved list fresh and looks for app updates about every six hours, also without notifications. */
    static void schedule(Context ctx){
        JobScheduler scheduler=(JobScheduler)ctx.getSystemService(JOB_SCHEDULER_SERVICE);
        for(JobInfo job:scheduler.getAllPendingJobs()) if(job.getId()==42) return;
        scheduler.schedule(new JobInfo.Builder(42,new ComponentName(ctx,Catalog.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(LATE).setPersisted(true).build());
    }
    /** Shows a sample notification and says whether Android accepted it. */
    static boolean test(Context ctx){
        return allowed(ctx)&&post(ctx,43,prefs(ctx).getBoolean("en",false)?"Notifications work on this phone.":"Notifikasi berfungsi di ponsel ini.");
    }
    static boolean post(Context ctx,int id,String text){
        NotificationManager nm=(NotificationManager)ctx.getSystemService(NOTIFICATION_SERVICE);
        Notification.Builder b;
        if(Build.VERSION.SDK_INT>=26){
            nm.createNotificationChannel(new NotificationChannel("offers",prefs(ctx).getBoolean("en",false)?"New offers":"Promo baru",NotificationManager.IMPORTANCE_DEFAULT));
            b=new Notification.Builder(ctx,"offers");
        }else b=new Notification.Builder(ctx);
        try{
            nm.notify(id,b.setSmallIcon(ctx.getResources().getIdentifier("notice","drawable",ctx.getPackageName()))
                .setContentTitle("Gratisin").setContentText(text).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(ctx,0,new Intent(ctx,MainActivity.class),PendingIntent.FLAG_IMMUTABLE)).build());
            return true;
        }catch(SecurityException e){return false;}
    }
    private volatile JobParameters active;
    @Override public boolean onStartJob(JobParameters params){
        active=params;
        new Thread(()->{
            try{load(this,enabled(this));}catch(Exception ignored){}
            Updater.announce(this);
            new Handler(Looper.getMainLooper()).post(()->{if(active==params){active=null;jobFinished(params,false);}});
        }).start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters params){active=null;return false;}
}
