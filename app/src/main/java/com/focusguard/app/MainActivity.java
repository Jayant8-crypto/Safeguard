package com.focusguard.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityManager;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG=0xfff4f7f5, INK=0xff18372f, MUTED=0xff52665e, GREEN=0xff226854, WHITE=0xffffffff;
    private SharedPreferences p;
    private LinearLayout root;
    private TextView status, scheduleLabel, focusLabel;
    private Button accessibilityButton, usageButton;
    private Switch master;
    private final TextView[] usageLabels=new TextView[3];
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        p=Rules.prefs(this);
        build();
    }
    @Override protected void onResume() { super.onResume(); if (p!=null) refresh(); }
    private int dp(float v) { return Math.round(v*getResources().getDisplayMetrics().density); }
    private GradientDrawable background(int color,int radius) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private TextView text(String value,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private LinearLayout column() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private void add(LinearLayout parent,View v,int top) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=dp(top); parent.addView(v,lp);
    }
    private void weighted(LinearLayout r, View v) { r.addView(v,new LinearLayout.LayoutParams(0,-2,1)); }
    private LinearLayout card(String title) {
        LinearLayout l=column(); l.setBackground(background(WHITE,18)); l.setPadding(dp(18),dp(16),dp(18),dp(16));
        if(title!=null) add(l,text(title,19,INK,true),0); add(root,l,14); return l;
    }
    private Button button(String label,boolean primary,Runnable click) {
        Button b=new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(15); b.setTextColor(primary?WHITE:GREEN);
        b.setBackground(background(primary?GREEN:0xffe4f0e9,12)); b.setMinHeight(dp(48)); b.setPadding(dp(12),dp(10),dp(12),dp(10)); b.setOnClickListener(v->click.run()); return b;
    }
    private Switch toggle(String label,boolean checked) {
        Switch s=new Switch(this); s.setText(label); s.setTextColor(INK); s.setTextSize(16); s.setMinHeight(dp(48)); s.setChecked(checked); return s;
    }
    private void build() {
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        root=column(); root.setPadding(dp(20),dp(24),dp(20),dp(32)); scroll.addView(root); setContentView(scroll);
        add(root,text("FOCUS / PERSONAL WELLBEING",12,GREEN,true),0);
        add(root,text("FocusGuard",34,INK,true),5);
        add(root,text("Make space for what matters.",16,MUTED,false),3);
        LinearLayout hero=card(null);
        status=text("",16,GREEN,true); add(hero,status,0);
        master=toggle("Enable restrictions",p.getBoolean("enabled",false)); add(hero,master,6);
        master.setOnCheckedChangeListener((v,on)->{ p.edit().putBoolean("enabled",on).apply(); refresh(); });
        add(hero,text("You can pause restrictions here or disable the service in Android Settings at any time.",13,MUTED,false),2);

        LinearLayout permissions=card("Permissions");
        add(permissions,text("Accessibility detects when a selected app opens. Usage access is optional and needed for daily limits. No screen content is read.",14,MUTED,false),7);
        accessibilityButton=button("Open accessibility settings",true,()->openSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)); add(permissions,accessibilityButton,12);
        usageButton=button("Open usage access settings",false,()->openSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS)); add(permissions,usageButton,8);

        LinearLayout apps=card("Restricted apps");
        add(apps,text("Select the apps and optionally set a daily time limit.",14,MUTED,false),6);
        for(int i=0;i<3;i++){
            final int index=i;
            Switch s=toggle(Rules.NAMES[i],Rules.selected(p,i)); add(apps,s,10);
            s.setOnCheckedChangeListener((v,on)->{p.edit().putBoolean("selected_"+index,on).apply();refresh();});
            LinearLayout r=row(); usageLabels[i]=text("",13,MUTED,false); weighted(r,usageLabels[i]);
            Button cap=button(capText(i),false,()->chooseCap(index)); r.addView(cap); add(apps,r,0);
        }

        LinearLayout modes=card("Restriction rules");
        Switch always=toggle("Always block selected apps",p.getBoolean("always",false)); add(modes,always,8);
        always.setOnCheckedChangeListener((v,on)->{p.edit().putBoolean("always",on).apply();refresh();});
        Switch schedule=toggle("Daily schedule",p.getBoolean("schedule",false)); add(modes,schedule,4);
        schedule.setOnCheckedChangeListener((v,on)->{p.edit().putBoolean("schedule",on).apply();refresh();});
        scheduleLabel=text("",15,MUTED,false); add(modes,scheduleLabel,4);
        LinearLayout times=row(); weighted(times,button("Start time",false,()->pickTime("start",540))); View gap=new View(this); times.addView(gap,new LinearLayout.LayoutParams(dp(8),1)); weighted(times,button("End time",false,()->pickTime("end",1080))); add(modes,times,8);
        add(modes,text("Rules combine: an app is blocked if any enabled rule applies. Equal schedule times mean all day.",13,MUTED,false),10);
        LinearLayout focus=card("Focus session");
        focusLabel=text("",15,MUTED,false); add(focus,focusLabel,8);
        add(focus,button("Start a focus session",true,this::chooseFocus),10);
        add(focus,button("End session",false,()->{p.edit().remove("focus_until").apply();refresh();}),8);
        LinearLayout privacy=card("Your data stays on your phone");
        add(privacy,text("No account, ads, internet permission or external analytics. Only your settings are saved. App restrictions are voluntary and reversible.",14,MUTED,false),8);
        add(root,text("FocusGuard 1.0 · Personal-use prototype",12,MUTED,false),18);
    }
    private String capText(int i){int cap=p.getInt("limit_"+i,0);return cap==0?"No limit":cap+" min / day";}
    private void chooseCap(int i){
        String[] labels={"No limit","5 minutes","10 minutes","15 minutes","20 minutes","30 minutes","45 minutes","60 minutes","90 minutes","120 minutes"};
        int[] vals={0,5,10,15,20,30,45,60,90,120};
        new AlertDialog.Builder(this).setTitle(Rules.NAMES[i]+" daily limit").setItems(labels,(d,which)->{p.edit().putInt("limit_"+i,vals[which]).apply();build();refresh();}).setNegativeButton("Cancel",null).show();
    }
    private void chooseFocus(){
        String[] labels={"15 minutes","30 minutes","1 hour","2 hours","4 hours"}; int[] minutes={15,30,60,120,240};
        new AlertDialog.Builder(this).setTitle("Choose session duration").setItems(labels,(d,i)->{p.edit().putLong("focus_until",System.currentTimeMillis()+minutes[i]*60000L).putBoolean("enabled",true).apply();master.setChecked(true);refresh();}).setNegativeButton("Cancel",null).show();
    }
    private void pickTime(String key,int def){int value=p.getInt(key,def);new TimePickerDialog(this,(v,h,m)->{p.edit().putInt(key,h*60+m).apply();refresh();},value/60,value%60,true).show();}
    private String time(int m){return String.format(Locale.getDefault(),"%02d:%02d",m/60,m%60);}
    private void openSettings(String action){try{startActivity(new Intent(action));}catch(Exception e){Toast.makeText(this,"Open this permission from Android Settings.",Toast.LENGTH_LONG).show();}}
    private boolean accessibilityEnabled(){
        AccessibilityManager am=(AccessibilityManager)getSystemService(ACCESSIBILITY_SERVICE);
        if(am==null)return false;
        ComponentName mine=new ComponentName(this,BlockService.class);
        for(AccessibilityServiceInfo info:am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){
            if(info.getResolveInfo()!=null && info.getResolveInfo().serviceInfo!=null){android.content.pm.ServiceInfo s=info.getResolveInfo().serviceInfo;if(mine.equals(new ComponentName(s.packageName,s.name)))return true;}
        }return false;
    }
    private void refresh(){
        boolean a=accessibilityEnabled(),u=Rules.usageAllowed(this),enabled=p.getBoolean("enabled",false);
        status.setText(!enabled?"Restrictions paused":!a?"Accessibility permission required":"Restrictions enabled");
        accessibilityButton.setText(a?"Accessibility enabled · manage":"Enable accessibility");
        usageButton.setText(u?"Usage access enabled · manage":"Enable usage access (optional)");
        for(int i=0;i<3;i++){long ms=u?Rules.usageToday(this,i):-1;usageLabels[i].setText(ms<0?"Usage unavailable":(ms/60000)+" min used today");}
        scheduleLabel.setText(time(p.getInt("start",540))+" – "+time(p.getInt("end",1080)));
        long remaining=p.getLong("focus_until",0)-System.currentTimeMillis();
        focusLabel.setText(remaining>0?((remaining+59999)/60000)+" min remaining"+(enabled?"":" · restrictions paused"):"No active session");
    }
}
