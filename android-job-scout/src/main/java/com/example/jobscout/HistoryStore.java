package com.example.jobscout;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

public final class HistoryStore {
    private static final int LIMIT=500;
    public static String append(SharedPreferences p,String title,String company,String salary,String status,String reason) {
        return append(p,Platform.BOSS,title,company,salary,status,reason);
    }
    public static String append(SharedPreferences p,Platform platform,String title,String company,String salary,String status,String reason) {
        if (platform == null) throw new IllegalArgumentException("platform required");
        JSONArray prior;
        try { prior=new JSONArray(p.getString("history","[]")); } catch(JSONException e) { prior=new JSONArray(); }
        JSONArray out=new JSONArray(); for(int i=Math.max(0,prior.length()-LIMIT+1);i<prior.length();i++) out.put(prior.opt(i));
        try { JSONObject row=new JSONObject(); row.put("platform",platform.id); row.put("time",System.currentTimeMillis()); row.put("title",title); row.put("company",company); row.put("salary",salary); row.put("status",status); row.put("reason",reason); out.put(row); }
        catch(JSONException e) { throw new IllegalStateException(e); }
        return out.toString();
    }
}
