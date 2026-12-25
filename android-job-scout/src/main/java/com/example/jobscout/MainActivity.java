package com.example.jobscout;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.graphics.Color;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.widget.*;

/** Platform selection, local screening settings and run controls. */
public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private TextView status;
    private EditText salary, days, months, target;
    private final SharedPreferences.OnSharedPreferenceChangeListener stateListener = (p, key) -> { if (status != null && ("runState".equals(key) || "stateReason".equals(key) || "lastResult".equals(key) || "favoriteCount".equals(key))) runOnUiThread(this::update); };
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); prefs = getSharedPreferences("scout", MODE_PRIVATE);
        LinearLayout box = new LinearLayout(this); box.setOrientation(1); box.setPadding(32,32,32,32); box.setFocusableInTouchMode(true); box.requestFocus();
        ScrollView scroll = new ScrollView(this); scroll.addView(box); setContentView(scroll);
        TextView title = new TextView(this); try {
            title.setText("岗位筛选助手 · "+getPackageManager().getPackageInfo(getPackageName(),0).versionName);
        } catch(android.content.pm.PackageManager.NameNotFoundException e) { title.setText("岗位筛选助手"); } title.setTextSize(24); box.addView(title);
        TextView info = new TextView(this); info.setText("开启自动收藏后处理筛选通过的岗位；开启连续筛选后自动遍历推荐列表。数值和结果仅保存在本机。实习僧请先打开推荐职位，因无 HR 活跃字段，仅按日薪、出勤、时长、方向、排除词和详情加分筛选。应届生求职先打开首页职位列表，智联招聘先打开实习推荐列表，竖屏并同时开启两个开关，否则只读一次。"); box.addView(info);
        TextView platformLabel = new TextView(this); platformLabel.setText("选择平台"); box.addView(platformLabel);
        Spinner platformChoice = new Spinner(this); String[] labels = {"BOSS直聘", "实习僧", "智联招聘", "应届生求职"};
        String[] ids = {"boss", "shixiseng", "zhaopin", "yingjiesheng"};
        platformChoice.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, labels));
        int selectedIndex=0; for(int i=0;i<ids.length;i++) if(ids[i].equals(prefs.getString("selectedPlatform","boss"))) selectedIndex=i;
        platformChoice.setSelection(selectedIndex); box.addView(platformChoice);
        platformChoice.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(android.widget.AdapterView<?> parent) { }
            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                String old=prefs.getString("selectedPlatform","boss"); if(old.equals(ids[position])) return;
                prefs.edit().putString("selectedPlatform",ids[position]).putString("runState","PAUSED").putString("stateReason","平台已切换，请重新开始").putInt("runToken",prefs.getInt("runToken",0)+1).putBoolean("seenBoss",false).commit();
                if(status!=null) update();
            }
        });
        salary = field(box, "最低日薪", "minSalary", 200);
        days = field(box, "每周出勤上限", "maxDays", 5);
        months = field(box, "实习月数上限", "maxMonths", 6);
        target = field(box, "本轮目标收藏数", "targetCount", 40);
        Button save = new Button(this); save.setText("保存条件"); box.addView(save);
        save.setOnClickListener(v -> { try {
            int s = Integer.parseInt(salary.getText().toString()), d = Integer.parseInt(days.getText().toString()), m = Integer.parseInt(months.getText().toString()), t = Integer.parseInt(target.getText().toString());
            if (s < 0 || s > 10000 || d < 1 || d > 7 || m < 1 || m > 120 || t < 1 || t > 200) throw new NumberFormatException();
            prefs.edit().putInt("minSalary", s).putInt("maxDays", d).putInt("maxMonths", m).putInt("targetCount",t).putInt("cfgVersion",prefs.getInt("cfgVersion",0)+1).commit(); Toast.makeText(this,"已保存",Toast.LENGTH_SHORT).show();
        } catch (NumberFormatException e) { Toast.makeText(this,"请输入有效的日薪、1–7 天、1–120 月及 1–200 个目标",Toast.LENGTH_LONG).show(); }});
        Button permission = new Button(this); permission.setText("打开无障碍设置"); box.addView(permission);
        permission.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button config = new Button(this); config.setText("编辑完整筛选规则"); box.addView(config); config.setOnClickListener(v -> startActivity(new Intent(this, ConfigActivity.class)));
        Button history = new Button(this); history.setText("查看筛选记录"); box.addView(history); history.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
        Switch auto = new Switch(this); auto.setText("允许自动收藏筛选通过的岗位（测试中）"); auto.setChecked(prefs.getBoolean("autoFavorite", false)); box.addView(auto);
        auto.setOnCheckedChangeListener((button, checked) -> prefs.edit().putBoolean("autoFavorite", checked).commit());
        Switch continuous = new Switch(this); continuous.setText("连续筛选推荐列表（测试中）"); continuous.setChecked(prefs.getBoolean("continuous", false)); box.addView(continuous);
        continuous.setOnCheckedChangeListener((button, checked) -> prefs.edit().putBoolean("continuous", checked).commit());
        LinearLayout controls = new LinearLayout(this); box.addView(controls);
        Button start = new Button(this); start.setText("开始"); controls.addView(start);
        Button pause = new Button(this); pause.setText("暂停"); controls.addView(pause);
        Button resume = new Button(this); resume.setText("继续"); controls.addView(resume);
        Button stop = new Button(this); stop.setText("停止"); controls.addView(stop);
        start.setOnClickListener(v -> startRun(false));
        resume.setOnClickListener(v -> startRun(true));
        pause.setOnClickListener(v -> { prefs.edit().putString("runState", "PAUSED").putString("stateReason", "用户暂停").commit(); update(); });
        stop.setOnClickListener(v -> { prefs.edit().putString("runState", "STOPPED").putString("stateReason", "用户停止").commit(); update(); });
        Button refresh = new Button(this); refresh.setText("刷新最近读取结果"); box.addView(refresh); refresh.setOnClickListener(v -> update());
        status = new TextView(this); status.setTextColor(Color.DKGRAY); status.setTextIsSelectable(true); box.addView(status); update();
    }
    private EditText field(LinearLayout box, String label, String key, int def) {
        TextView t = new TextView(this); t.setText(label); box.addView(t); EditText e = new EditText(this); e.setSingleLine(true); e.setInputType(2); e.setText(String.valueOf(prefs.getInt(key,def))); box.addView(e); return e;
    }
    @Override protected void onResume() { super.onResume(); if (prefs != null) { prefs.registerOnSharedPreferenceChangeListener(stateListener); if (!enabled() && "RUNNING".equals(prefs.getString("runState","STOPPED"))) prefs.edit().putString("runState","PAUSED").putString("stateReason","无障碍服务不可用").commit(); } if (status != null) update(); }
    @Override protected void onPause() { if (prefs != null) prefs.unregisterOnSharedPreferenceChangeListener(stateListener); super.onPause(); }
    private boolean enabled() {
        AccessibilityManager am = (AccessibilityManager)getSystemService(ACCESSIBILITY_SERVICE);
        if (am == null || !am.isEnabled()) return false;
        for (AccessibilityServiceInfo info : am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (getPackageName().equals(info.getResolveInfo().serviceInfo.packageName) && ScoutService.class.getName().equals(info.getResolveInfo().serviceInfo.name)) return true;
        }
        return false;
    }
    private void startRun(boolean continuing) {
        if (!enabled()) { prefs.edit().putString("runState", "STOPPED").putString("stateReason", "请先启用无障碍服务").commit(); update(); Toast.makeText(this, "请先启用无障碍服务", Toast.LENGTH_LONG).show(); return; }
        if (continuing && !"PAUSED".equals(prefs.getString("runState", "STOPPED"))) { Toast.makeText(this, "当前没有暂停中的任务", Toast.LENGTH_SHORT).show(); return; }
        Platform platform=Platform.fromId(prefs.getString("selectedPlatform","boss"));
        if (platform==null) { prefs.edit().putString("runState","STOPPED").putString("stateReason","未知平台").commit(); update(); return; }
        Intent boss = getPackageManager().getLaunchIntentForPackage(platform.packageName);
        if (boss == null) { prefs.edit().putString("runState", "STOPPED").putString("stateReason", "未找到 " + platform.label).commit(); update(); return; }
        if (platform==Platform.SHIXISENG && prefs.getBoolean("autoFavorite",false) && !prefs.getBoolean("continuous",false)) {
            Toast.makeText(this,"实习僧自动筛选请同时开启连续筛选",Toast.LENGTH_LONG).show();
            return;
        }
        if (platform.adapterReady && prefs.getBoolean("continuous",false) && !prefs.getBoolean("autoFavorite",false)) { Toast.makeText(this,"连续筛选需要开启自动收藏",Toast.LENGTH_LONG).show(); return; }
        SharedPreferences.Editor edit = prefs.edit().putBoolean("seenBoss", false).putString("runState", "RUNNING").putString("stateReason", "等待读取 " + platform.label + " 页面").putInt("runToken",prefs.getInt("runToken",0)+1);
        if (!continuing) edit.putInt("favoriteCount",0).putInt("scrollCount",0);
        edit.commit(); update();
        try { startActivity(boss); } catch (RuntimeException e) { prefs.edit().putString("runState", "STOPPED").putString("stateReason", "无法打开 " + platform.label).commit(); update(); }
    }
    private void update() { status.setText("运行状态：" + prefs.getString("runState", "STOPPED") + "（" + prefs.getString("stateReason", "未启动") + "）\n无障碍服务：" + (enabled() ? "已启用" : "未启用") + "\n本轮已收藏：" + prefs.getInt("favoriteCount",0) + " / " + prefs.getInt("targetCount",40) + "\n\n最近读取：\n" + prefs.getString("lastResult", "暂无结果")); }
}
