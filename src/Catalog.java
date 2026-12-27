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
    private static String get(String url) throws IOException {
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(9000);
        c.setReadTimeout(14000);
        c.setUseCaches(false);
        c.setRequestProperty("User-Agent","Gratisin/2.3 Android");
        try(InputStream in=c.getInputStream()) {
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            byte[] buf=new byte[16384];
            int n;
            while((n=in.read(buf))>0) {
                out.write(buf,0,n);
                if(out.size()>8000000) throw new IOException("Response too large");
            }
            return out.toString("UTF-8");
        } finally { c.disconnect(); }
    }
    private static String fetch(int i) throws Exception {
        if(i==0) return process(0,get("https://www.gamerpower.com/api/giveaways"));
        if(i==1) return process(1,get("https://www.app-sales.net/nowfree/"));
        String page=get("https://www.cheapcharts.com/us/itunes/apps/currently-free");
        String ids=process(2,page);
        if(ids==null) throw new IOException();
        JSONArray apps=new JSONArray(process(3,get("https://itunes.apple.com/lookup?id="+ids+"&country=id")));
        JSONObject prices=new JSONObject(process(5,page));
        for(int j=0;j<apps.length();j++){
            JSONObject app=apps.getJSONObject(j);
            String key=app.getString("id").substring(4);
            if(prices.has(key)) app.put("worth",prices.getString(key));
        }
        return apps.toString();
    }
    static final String[] names={"GamerPower","Google Play","App Store"};
    private static JSONObject exchange(SharedPreferences p) throws Exception {
        long now=System.currentTimeMillis();
        String previous=p.getString("fx","{}");
        if(now<p.getLong("retryRate",0))return new JSONObject(previous);
        try{
            JSONObject raw=new JSONObject(get("https://open.er-api.com/v6/latest/USD"));
            double value=raw.getJSONObject("rates").getDouble("IDR");
            if(value<=0||!"USD".equals(raw.getString("base_code"))) throw new IOException();
            JSONObject fx=new JSONObject().put("idr",value).put("asOf",raw.getLong("time_last_update_unix"));
            p.edit().putString("fx",fx.toString()).putLong("retryRate",now+86400000L).apply();
            return fx;
        }catch(Exception e){
            p.edit().putLong("retryRate",now+3600000L).apply();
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
            tasks.add(pool.submit(()->fetch(index)));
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
            }catch(Exception e){
                failed.put(names[i]);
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
            try{post(ctx,total);}catch(SecurityException ignored){}
        }
        JSONObject times=new JSONObject();
        for(int i=0;i<3;i++)times.put(names[i],p.getLong("time"+i,0));
        return new JSONObject().put("times",times).put("items",items).put("fx",fx).put("failed",failed).toString();
    }
    static boolean allowed(Context ctx){
        if(Build.VERSION.SDK_INT>=33&&ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)return false;
        NotificationManager nm=(NotificationManager)ctx.getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=24&&!nm.areNotificationsEnabled())return false;
        if(Build.VERSION.SDK_INT>=26&&nm.getNotificationChannel("offers")!=null&&nm.getNotificationChannel("offers").getImportance()==0)return false;
        return true;
    }
    static boolean enabled(Context ctx){return prefs(ctx).getBoolean("on",false)&&allowed(ctx);}
    static void toggle(Context ctx,boolean on){
        JobScheduler scheduler=(JobScheduler)ctx.getSystemService(JOB_SCHEDULER_SERVICE);
        if(on && allowed(ctx)){
            JobInfo job=new JobInfo.Builder(42,new ComponentName(ctx,Catalog.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(21600000L).setPersisted(true).build();
            on=scheduler.schedule(job)==JobScheduler.RESULT_SUCCESS;
        }else{scheduler.cancel(42);on=false;}
        prefs(ctx).edit().putBoolean("on",on).apply();
    }
    private static void post(Context ctx,int n){
        NotificationManager nm=(NotificationManager)ctx.getSystemService(NOTIFICATION_SERVICE);
        boolean en=prefs(ctx).getBoolean("en",false);
        Notification.Builder b;
        if(Build.VERSION.SDK_INT>=26){
            nm.createNotificationChannel(new NotificationChannel("offers",en?"New offers":"Promo baru",NotificationManager.IMPORTANCE_DEFAULT));
            b=new Notification.Builder(ctx,"offers");
        }else b=new Notification.Builder(ctx);
        nm.notify(42,b.setSmallIcon(ctx.getResources().getIdentifier("notice","drawable",ctx.getPackageName()))
            .setContentTitle("Gratisin").setContentText(n+(en?" new offers to explore":" promo gratis baru"))
            .setAutoCancel(true).setContentIntent(PendingIntent.getActivity(ctx,0,new Intent(ctx,MainActivity.class),PendingIntent.FLAG_IMMUTABLE)).build());
    }
    private volatile JobParameters active;
    @Override public boolean onStartJob(JobParameters params){
        if(!enabled(this))return false;
        active=params;
        new Thread(()->{
            try{load(this,true);}catch(Exception ignored){}
            new Handler(Looper.getMainLooper()).post(()->{if(active==params){active=null;jobFinished(params,false);}});
        }).start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters params){active=null;return false;}
}
