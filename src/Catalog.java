package id.freegames.app;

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
    private static String fetch(int i,SharedPreferences p) throws Exception {
        if(i==0) return resolve(p,process(0,Remote.get("https://www.gamerpower.com/api/giveaways")));
        if(i==1) return process(1,Remote.get("https://www.app-sales.net/nowfree/"));
        String page,ids;
        try{
            page=Remote.get("https://www.cheapcharts.com/us/itunes/apps/currently-free");
            ids=process(2,page);
            if(ids==null) throw new IOException();
            mark(p,"CheapCharts",ids);
        }catch(Exception e){mark(p,"CheapCharts",null);throw e;}
        JSONArray apps;
        try{
            apps=new JSONArray(process(3,Remote.get("https://itunes.apple.com/lookup?id="+ids+"&country=id")));
            mark(p,"Apple",apps.toString());
        }catch(Exception e){mark(p,"Apple",null);throw e;}
        JSONObject prices=new JSONObject(process(5,page));
        for(int j=0;j<apps.length();j++){
            JSONObject app=apps.getJSONObject(j);
            String key=app.getString("id").substring(4);
            if(prices.has(key)) app.put("worth",prices.getString(key));
        }
        return apps.toString();
    }
    private static final Object STATUS=new Object();
    static final String[] names={"GamerPower","Google Play","App Store"};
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
    static synchronized String load(Context ctx,boolean notify) throws Exception {
        ExecutorService pool=Executors.newFixedThreadPool(4);
        SharedPreferences settings=prefs(ctx);
        Future<JSONObject> rateTask=pool.submit(()->exchange(settings));
        List<Future<String>> tasks=new ArrayList<>();
        for(int i=0;i<3;i++){
            final int index=i;
            tasks.add(pool.submit(()->fetch(index,settings)));
        }
        pool.shutdown();
        JSONArray groups=new JSONArray(), failed=new JSONArray();
        SharedPreferences p=prefs(ctx);
        String today=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());
        long deadline=SystemClock.elapsedRealtime()+48000;
        for(int i=0;i<3;i++){
            String key="source"+i;
            JSONArray list;
            try{
                String text=tasks.get(i).get(Math.max(1,deadline-SystemClock.elapsedRealtime()),TimeUnit.MILLISECONDS);
                if(text==null) throw new IOException();
                list=new JSONArray(text);
                p.edit().putString(key,text).putLong("time"+i,System.currentTimeMillis()).apply();
                if(i<2) mark(p,i==0?"GamerPower":"AppSales",text);
            }catch(Exception e){
                failed.put(names[i]);
                if(i<2) mark(p,i==0?"GamerPower":"AppSales",null);
                list=new JSONArray(p.getString(key,"[]"));
            }
            JSONArray valid=new JSONArray();
            for(int j=0;j<list.length();j++){
                JSONObject offer=list.getJSONObject(j);
                String end=offer.optString("end_date","");
                if(end.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}.*")&&end.substring(0,10).compareTo(today)<0)continue;
                if(i==0&&("VR".equals(offer.optString("platforms"))||"Other".equals(offer.optString("type"))))continue;
                valid.put(offer);
            }
            groups.put(valid);
        }
        JSONObject fx;
        try{fx=rateTask.get(2500,TimeUnit.MILLISECONDS);}
        catch(Exception e){fx=new JSONObject(p.getString("fx","{}"));}
        pool.shutdownNow();
        JSONArray items=new JSONArray(process(4,groups.toString()));
        Set<String> before=p.getStringSet("products",null);
        Set<String> current=new HashSet<>();
        int total=0;
        for(int j=0;j<items.length();j++){
            String id=items.getJSONObject(j).getString("key");
            if(current.add(id)&&before!=null&&!before.contains(id))total++;
        }
        if(failed.length()>0&&before!=null)current.addAll(before);
        if(items.length()>0||failed.length()==0)p.edit().putStringSet("products",current).apply();
        if(notify&&total>0&&enabled(ctx)){
            post(ctx,42,total+(prefs(ctx).getBoolean("en",false)?" new offers to explore":" promo gratis baru"));
        }
        JSONObject times=new JSONObject();
        for(int i=0;i<3;i++)times.put(names[i],p.getLong("time"+i,0));
        return new JSONObject().put("times",times).put("status",new JSONObject(p.getString("status","{}"))).put("items",items).put("fx",fx).put("failed",failed).toString();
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
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(21600000L).setPersisted(true).build());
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
