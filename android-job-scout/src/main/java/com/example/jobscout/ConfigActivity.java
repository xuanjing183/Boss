package com.example.jobscout;
import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.widget.*;

public final class ConfigActivity extends Activity {
    private SharedPreferences p;
    private EditText hr, direction, card, detail, bonus, threshold;
    private CheckBox useDirection, useCard, useDetail, useBonus;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); p=getSharedPreferences("scout",MODE_PRIVATE); Screening.Config c=ConfigStore.load(p);
        ScrollView scroll=new ScrollView(this); LinearLayout box=new LinearLayout(this); box.setPadding(32,32,32,32); box.setOrientation(1); scroll.addView(box); setContentView(scroll);
        TextView intro=new TextView(this); intro.setText("筛选规则：每行一个词；加分词每行使用 分值|关键词|别名。清空 HR 状态则不限制活跃度。"); box.addView(intro);
        hr=field(box,"允许的 HR 状态",ConfigCodec.words(c.hrStatuses),3);
        useDirection=check(box,"启用方向词",c.directionEnabled); direction=field(box,"方向词",ConfigCodec.words(c.directions),4);
        useCard=check(box,"启用卡片排除词",c.cardExclusionsEnabled); card=field(box,"卡片排除词",ConfigCodec.words(c.cardExclusions),4);
        useDetail=check(box,"启用详情排除词",c.detailExclusionsEnabled); detail=field(box,"详情排除词",ConfigCodec.words(c.detailExclusions),4);
        useBonus=check(box,"启用关键词加分",c.bonusEnabled); threshold=field(box,"加分阈值（0 表示不限制）",String.valueOf(c.bonusThreshold),1); threshold.setInputType(2);
        bonus=field(box,"加分词组",ConfigCodec.keywords(c.keywords),6);
        Button save=new Button(this); save.setText("保存筛选规则"); box.addView(save); save.setOnClickListener(v -> save());
    }
    private EditText field(LinearLayout box,String label,String value,int lines) { TextView t=new TextView(this); t.setText(label); box.addView(t); EditText e=new EditText(this); e.setText(value); e.setMinLines(lines); box.addView(e); return e; }
    private CheckBox check(LinearLayout box,String label,boolean value) { CheckBox c=new CheckBox(this); c.setText(label); c.setChecked(value); box.addView(c); return c; }
    private void save() {
        try {
            int t=Integer.parseInt(threshold.getText().toString().trim()); if(t<0||t>1000) throw new IllegalArgumentException("阈值必须为 0–1000");
            String h=ConfigCodec.words(ConfigCodec.parseWords(hr.getText().toString()));
            String d=ConfigCodec.words(ConfigCodec.parseWords(direction.getText().toString()));
            String a=ConfigCodec.words(ConfigCodec.parseWords(card.getText().toString()));
            String b=ConfigCodec.words(ConfigCodec.parseWords(detail.getText().toString()));
            String k=ConfigCodec.keywords(ConfigCodec.parseKeywords(bonus.getText().toString()));
            p.edit().putString("hrStatuses",h).putString("directions",d).putString("cardExclusions",a).putString("detailExclusions",b).putString("keywords",k).putInt("bonusThreshold",t).putBoolean("directionEnabled",useDirection.isChecked()).putBoolean("cardExclusionsEnabled",useCard.isChecked()).putBoolean("detailExclusionsEnabled",useDetail.isChecked()).putBoolean("bonusEnabled",useBonus.isChecked()).putInt("cfgVersion",p.getInt("cfgVersion",0)+1).commit();
            Toast.makeText(this,"规则已保存",Toast.LENGTH_SHORT).show(); finish();
        } catch (IllegalArgumentException ex) { Toast.makeText(this,"未保存：" + ex.getMessage(),Toast.LENGTH_LONG).show(); }
    }
}
