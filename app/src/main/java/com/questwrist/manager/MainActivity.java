package com.questwrist.manager;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

public final class MainActivity extends Activity {
    private static final int BG=0xff10151e, PANEL=0xff202938, WHITE=0xfff5f7ff, MUTED=0xffb6c1d6, ACCENT=0xffa8bbff;
    private SharedPreferences prefs;
    private EditText packageField;
    private TextView status;
    private LinearLayout preview;
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private GradientDrawable bg(int color) { GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(14)); return d; }
    private TextView text(String s, int size, int color) { TextView v=new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(color); v.setPadding(0,dp(5),0,dp(5)); return v; }
    private void add(LinearLayout parent, View view) { LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(10); parent.addView(view,lp); }
    private LinearLayout panel() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(dp(16),dp(12),dp(16),dp(12)); l.setBackground(bg(PANEL)); return l; }
    private Button button(String label) { Button b=new Button(this); b.setText(label); b.setAllCaps(false); return b; }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences("settings", MODE_PRIVATE);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(24),dp(24),dp(24),dp(24)); scroll.addView(root); setContentView(scroll);
        TextView heading=text("Quest Wrist Manager",28,WHITE); heading.setTypeface(null,Typeface.BOLD); add(root,heading);
        add(root,text("OFFLINE PROJECT  /  v0.1.2",13,ACCENT));
        LinearLayout game=panel(); add(root,game); add(game,text("Gilla",21,WHITE));
        add(game,text("Launch your installed offline Gilla game. Change the package below only if your copy uses a different ID.",14,MUTED));
        packageField=new EditText(this); packageField.setSingleLine(true); packageField.setText(prefs.getString("package","com.playgilla.gilla")); packageField.setTextColor(WHITE); packageField.setHint("Android package name"); add(game,packageField);
        Button launch=button("Launch Gilla"); add(game,launch); launch.setOnClickListener(v->launchGame());
        status=text("No game integration installed. Launching does not load a mod.",14,MUTED); add(game,status);
        LinearLayout mods=panel(); add(root,mods); add(mods,text("Wrist menu",21,WHITE));
        Switch enabled=new Switch(this); enabled.setText("Save menu preference (local only)"); enabled.setTextColor(WHITE); enabled.setChecked(prefs.getBoolean("menu",false)); add(mods,enabled);
        enabled.setOnCheckedChangeListener((b,checked)->prefs.edit().putBoolean("menu",checked).apply());
        add(mods,text("Preview only. No in-game menu, overlay, injection or controller access is implemented by this APK.",14,MUTED));
        Button toggle=button("Open / close preview"); add(mods,toggle);
        preview=panel(); preview.setBackground(bg(BG)); add(mods,preview); add(preview,text("WRIST MENU",22,ACCENT)); add(preview,text("No mods loaded",17,WHITE)); preview.setVisibility(View.GONE);
        toggle.setOnClickListener(v->preview.setVisibility(preview.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));
        add(root,text("No internet, root, storage, accessibility or overlay permissions requested.",13,MUTED));
    }
    private void launchGame() {
        String pkg=packageField.getText().toString().trim();
        if(!pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+") || pkg.equals(getPackageName())) { status.setText("Enter a valid game package name."); return; }
        prefs.edit().putString("package",pkg).apply();
        try {
            PackageManager pm=getPackageManager();
            Intent intent=pm.getLaunchIntentForPackage(pkg);
            if(intent!=null) { startActivity(intent); status.setText("Launch requested. No menu was injected."); return; }
            String[] categories={"com.oculus.intent.category.VR",Intent.CATEGORY_LAUNCHER,Intent.CATEGORY_INFO};
            for(String category:categories) {
                try { startActivity(new Intent(Intent.ACTION_MAIN).addCategory(category).setPackage(pkg)); status.setText("Launch requested. No menu was injected."); return; }
                catch(android.content.ActivityNotFoundException ignored) { }
            }
            status.setText("No launchable activity found. Check that Gilla is installed and that the package name matches your offline copy.");
        } catch(SecurityException e) { status.setText("Android denied the launch. No security restrictions were bypassed."); }
          catch(android.content.ActivityNotFoundException e) { status.setText("Game could not be launched on this device."); }
    }
}