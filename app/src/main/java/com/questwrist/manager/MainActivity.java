package com.questwrist.manager;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.ResolveInfo;
import java.util.*;
import java.util.zip.ZipFile;
import java.util.zip.ZipEntry;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.net.Uri;
import java.io.InputStream;
import java.io.OutputStream;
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
        add(root,text("OFFLINE PROJECT  /  v0.1.4",13,ACCENT));
        LinearLayout game=panel(); add(root,game); add(game,text("Gilla",21,WHITE));
        add(game,text("Select your own installed Gilla build by its app name, or enter its package ID.",14,MUTED));
        packageField=new EditText(this); packageField.setSingleLine(true); packageField.setText(prefs.getString("package","")); packageField.setTextColor(WHITE); packageField.setHint("Android package name"); add(game,packageField);
        Button find=button("Find installed Gilla"); add(game,find); find.setOnClickListener(v->findGilla());
        Button check=button("Check compatibility"); add(game,check); check.setOnClickListener(v->checkGame());
        Button launch=button("Launch Gilla"); add(game,launch); launch.setOnClickListener(v->launchGame());
        status=text("No game integration installed. Launching does not load a mod.",14,MUTED); add(game,status);
        LinearLayout loader=panel(); add(root,loader); add(loader,text("LemonLoader setup",21,WHITE));
        add(loader,text("Use only with your own authorized offline build. The official installer can erase saves and game data; back up first. This launcher never patches or uninstalls a game automatically.",14,MUTED));
        Button lemon=button("Install / open official LemonLoader"); add(loader,lemon); lemon.setOnClickListener(v->openLemon());
        Button export=button("Export blank wrist mod DLL"); add(loader,export); export.setOnClickListener(v->exportMod());
        add(loader,text("After a compatible loader is installed and initialized, save the DLL to its Mods folder using the file picker or a file manager. Launch your prepared game and press X. Compatibility is not yet verified.",14,MUTED));
        LinearLayout mods=panel(); add(root,mods); add(mods,text("Wrist menu",21,WHITE));
        add(mods,text("Local preview only. The separate mod DLL must be loaded by a compatible game runtime.",14,MUTED));
        Button toggle=button("Open / close preview"); add(mods,toggle);
        preview=panel(); preview.setBackground(bg(BG)); add(mods,preview); add(preview,text("WRIST MENU",22,ACCENT)); add(preview,text(" ",17,WHITE)); preview.setVisibility(View.GONE);
        toggle.setOnClickListener(v->preview.setVisibility(preview.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));
        add(root,text("No internet, root, storage, accessibility or overlay permissions requested.",13,MUTED));
    }
    private void openLemon() {
        try {
            Intent app=getPackageManager().getLaunchIntentForPackage("com.lavagang.melonloader.installer");
            if(app!=null){startActivity(app);return;}
            startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/LemonLoader/MelonLoader/releases/tag/0.6.5.1")));
        } catch(android.content.ActivityNotFoundException | SecurityException e) {
            status.setText("Open the official LemonLoader GitHub release in your browser.");
        }
    }
    private void exportMod() {
        try(InputStream ignored=getAssets().open("BlankWristMenu.dll")) {
            Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,"BlankWristMenu.dll");
            startActivityForResult(i,114);
        } catch(java.io.IOException | android.content.ActivityNotFoundException e) {
            status.setText("Mod asset or file picker unavailable. Use the GitHub release assets instead.");
        }
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=114||resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        try(InputStream in=getAssets().open("BlankWristMenu.dll");
            OutputStream out=getContentResolver().openOutputStream(data.getData(),"w")) {
            if(out==null)throw new java.io.IOException("No output stream");
            byte[] buffer=new byte[8192];int n;
            while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
            status.setText("BlankWristMenu.dll exported. Your selected loader must load it; no game was modified.");
        } catch(java.io.IOException|SecurityException e) {status.setText("Export failed: "+e.getMessage());}
    }
    private void findGilla() {
        PackageManager pm=getPackageManager();
        TreeMap<String,String> matches=new TreeMap<>();
        String[] categories={Intent.CATEGORY_LAUNCHER,"com.oculus.intent.category.VR",Intent.CATEGORY_INFO};
        for(String cat:categories) {
            for(ResolveInfo item:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat),0)) {
                if(item.activityInfo==null) continue;
                ApplicationInfo ai=item.activityInfo.applicationInfo;
                String label=pm.getApplicationLabel(ai).toString();
                if(label.toLowerCase(Locale.ROOT).contains("gilla"))
                    matches.put(ai.packageName,label);
            }
        }
        if(matches.isEmpty()) {status.setText("No visible Gilla apps found. Enter your offline game's package ID manually.");return;}
        String[] ids=matches.keySet().toArray(new String[0]);
        String[] labels=new String[ids.length];
        for(int i=0;i<ids.length;i++) labels[i]=matches.get(ids[i])+" ("+ids[i]+")";
        new AlertDialog.Builder(this).setTitle("Choose your offline game").setItems(labels,(dialog,index)->{
            packageField.setText(ids[index]);prefs.edit().putString("package",ids[index]).apply();
            status.setText("Selected "+labels[index]);
        }).setNegativeButton("Cancel",null).show();
    }
    private void checkGame() {
        String pkg=packageField.getText().toString().trim();
        if(pkg.isEmpty()){status.setText("Select your offline game first.");return;}
        prefs.edit().putString("package",pkg).apply();
        status.setText("Checking package metadata locally...");
        new Thread(()->{
            String report=inspectPackage(pkg);
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                status.setText("Compatibility report ready. No game files changed.");
                new AlertDialog.Builder(this).setTitle("Compatibility report").setMessage(report)
                  .setPositiveButton("Copy report",(d,w)->{
                    ClipboardManager clip=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                    if(clip!=null)clip.setPrimaryClip(ClipData.newPlainText("Compatibility report",report));
                  }).setNegativeButton("Close",null).show();
            });
        },"compatibility-check").start();
    }
    private String inspectPackage(String pkg) {
        try {
            PackageManager pm=getPackageManager();
            PackageInfo pi=pm.getPackageInfo(pkg,0);
            ApplicationInfo ai=pm.getApplicationInfo(pkg,0);
            StringBuilder report=new StringBuilder();
            report.append("App: ").append(pm.getApplicationLabel(ai)).append("\nPackage: ").append(pkg)
                  .append("\nVersion: ").append(pi.versionName).append(" (").append(pi.getLongVersionCode()).append(")\n");
            ArrayList<String> paths=new ArrayList<>();
            if(ai.sourceDir!=null)paths.add(ai.sourceDir);
            if(ai.splitSourceDirs!=null)Collections.addAll(paths,ai.splitSourceDirs);
            TreeSet<String> abis=new TreeSet<>();
            boolean unity=false,il2cpp=false,mono=false,metadata=false,openxr=false;
            int readable=0;
            for(String path:paths) {
                try(ZipFile zip=new ZipFile(path)) {
                    Enumeration<? extends ZipEntry> entries=zip.entries();
                    while(entries.hasMoreElements()) {
                        String n=entries.nextElement().getName().toLowerCase(Locale.ROOT);
                        if(n.startsWith("lib/")&&n.endsWith(".so")) {
                            String[] parts=n.split("/");
                            if(parts.length>=3)abis.add(parts[1]);
                        }
                        unity|=n.endsWith("/libunity.so")||n.contains("assets/bin/data/globalgamemanagers");
                        il2cpp|=n.endsWith("/libil2cpp.so");
                        mono|=n.endsWith("/libmonobdwgc-2.0.so")||n.endsWith("/libmono.so")||n.endsWith("/libmonosgen-2.0.so");
                        metadata|=n.endsWith("/global-metadata.dat");
                        openxr|=n.endsWith("/libopenxr_loader.so")||n.contains("unityopenxr");
                    }
                    readable++;
                } catch(java.io.IOException|SecurityException ignored) {}
            }
            report.append("Readable APK archives: ").append(readable).append("/").append(paths.size())
                  .append("\nUnity marker: ").append(unity?"Found":"Not detected")
                  .append("\nBackend: ").append(il2cpp&&mono?"Mixed markers":il2cpp?"IL2CPP":mono?"Mono":"Unknown")
                  .append("\nNative ABIs: ").append(abis.isEmpty()?"Unknown":String.join(", ",abis))
                  .append("\nIL2CPP metadata marker: ").append(metadata?"Found":"Not detected")
                  .append("\nOpenXR marker: ").append(openxr?"Found":"Not detected");
            if(readable<paths.size())report.append("\nSome archives were inaccessible; results may be incomplete.");
            report.append("\n\nThis check does not establish loader support or permission to modify the game. No files were extracted or modified.");
            return report.toString();
        } catch(PackageManager.NameNotFoundException|SecurityException e) {
            return "Package not visible or installed: "+pkg+"\nSelect the correct offline build.";
        }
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