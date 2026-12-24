package com.example.jobscout;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class HistoryActivity extends Activity {
    private SharedPreferences p; private TextView records;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); p=getSharedPreferences("scout",MODE_PRIVATE);
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(32,32,32,32); setContentView(root);
        TextView title=new TextView(this); title.setText("岗位筛选记录（仅本机，最近 500 条）"); title.setTextSize(22); root.addView(title);
        LinearLayout buttons=new LinearLayout(this); root.addView(buttons);
        Button clear=new Button(this); clear.setText("清空结果记录"); buttons.addView(clear);
        clear.setOnClickListener(v -> confirm("清空全部结果记录？",() -> { SharedPreferences.Editor e=p.edit().remove("history").remove("lastResult").putInt("favoriteCount",0); if("STOPPED".equals(p.getString("runState","STOPPED"))) e.putString("stateReason","未启动"); e.commit(); show(); }));
        Button reset=new Button(this); reset.setText("清空去重记忆"); buttons.addView(reset);
        reset.setOnClickListener(v -> confirm("清空后，已处理岗位可能被再次打开。继续吗？",() -> { p.edit().remove("seenKeys").commit(); Toast.makeText(this,"去重记忆已清空",Toast.LENGTH_SHORT).show(); }));
        ScrollView scroll=new ScrollView(this); root.addView(scroll); records=new TextView(this); records.setTextIsSelectable(true); scroll.addView(records); show();
    }
    private void confirm(String message,Runnable action) { new AlertDialog.Builder(this).setMessage(message).setNegativeButton("取消",null).setPositiveButton("确定",(d,w)->action.run()).show(); }
    private void show() {
        StringBuilder s=new StringBuilder();
        try { JSONArray rows=new JSONArray(p.getString("history","[]")); SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.CHINA);
            for(int i=rows.length()-1;i>=0;i--) { JSONObject r=rows.optJSONObject(i); if(r==null) continue; s.append(f.format(new Date(r.optLong("time")))).append("  ").append(r.optString("status")).append("  [").append(Platform.historyLabel(r.optString("platform", ""))).append("]\n").append(r.optString("title")).append(" · ").append(r.optString("company")).append(" · ").append(r.optString("salary")).append("\n").append(r.optString("reason")).append("\n\n"); }
        } catch(Exception e) { s.append("记录无法读取"); }
        records.setText(s.length()==0 ? "暂无记录" : s.toString());
    }
}
