// create by moz kingdom team
package com.pdfpilot.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** PDFPilot shell: Home / Tools / Files / History / Settings, all tools. */
public class MainActivity extends Activity {
    static final int NAVY=0xFF0B1F4A, BLUE=0xFF2563EB, PURPLE=0xFF7C3AED;
    private Store store;
    private LinearLayout content, navBar;
    private String screen="home";
    private boolean dark=false;
    private final ExecutorService exec=Executors.newSingleThreadExecutor();
    private final AtomicBoolean cancelFlag=new AtomicBoolean(false);
    private String pendingTool=null; private boolean sourceEncrypted=false;
    private final Map<String,String> passwords=new HashMap<>();
    private String fileSort="date", fileQuery="", toolQuery="";
    // scanner state
    private final List<File> scanPages=new ArrayList<>();
    private final List<Integer> scanModes=new ArrayList<>();
    private final List<Integer> scanRot=new ArrayList<>();
    private File cameraTarget=null;
    private static final int REQ_PICK=1001, REQ_CAMERA=1002, REQ_WM_IMAGE=1003;

    // Tool catalog: see ToolCatalog.java

    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        store=new Store(this);
        PDFBoxResourceLoader.init(getApplicationContext());
        applyPrefs();
        cleanTemp();
        buildShell();
        if (!store.getBool("onboarded",false)) showOnboarding(0);
        handleViewIntent(getIntent());
    }
    @Override protected void onNewIntent(Intent intent){ super.onNewIntent(intent); handleViewIntent(intent); }
    private void handleViewIntent(Intent intent){
        if (intent!=null && Intent.ACTION_VIEW.equals(intent.getAction()) && intent.getData()!=null){
            Uri uri=intent.getData();
            exec.execute(()->{
                try {
                    File f=copyUri(uri);
                    runOnUiThread(()->openViewer(f));
                } catch(Exception e){ runOnUiThread(()->toast(I18n.t("invalid_pdf"))); }
            });
        }
    }
    private void applyPrefs(){
        String lang=store.get("lang","");
        if (lang.isEmpty()) lang=Locale.getDefault().getLanguage().equals("fa")?"fa":"en";
        I18n.fa="fa".equals(lang);
        I18n.solar="solar".equals(store.get("calendar",I18n.fa?"solar":"gregorian"));
        String theme=store.get("theme","system");
        if ("dark".equals(theme)) dark=true;
        else if ("light".equals(theme)) dark=false;
        else dark=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)
                ==Configuration.UI_MODE_NIGHT_YES;
        Locale locale=new Locale(I18n.fa?"fa":"en");
        Configuration config=new Configuration(getResources().getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);
        getResources().updateConfiguration(config,getResources().getDisplayMetrics());
        getWindow().getDecorView().setLayoutDirection(I18n.fa?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);
    }
    int bg(){ return dark?0xFF0F172A:0xFFF4F6FB; }
    int card(){ return dark?0xFF1E293B:0xFFFFFFFF; }
    int text(){ return dark?0xFFF1F5F9:0xFF0F172A; }
    int muted(){ return dark?0xFF94A3B8:0xFF64748B; }
    int dp(int v){ return Math.round(v*getResources().getDisplayMetrics().density); }
    void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }

    GradientDrawable round(int color,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        return d;
    }
    TextView tv(String s,float size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size);
        t.setTextColor(color); if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(4),dp(2),dp(4),dp(2));
        return t;
    }
    Button primaryBtn(String s,View.OnClickListener l){
        Button b=new Button(this); b.setText(s); b.setAllCaps(false);
        b.setTextColor(Color.WHITE); b.setBackground(round(BLUE,12));
        b.setMinHeight(dp(48)); b.setOnClickListener(l);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4),dp(6),dp(4),dp(6)); b.setLayoutParams(lp);
        return b;
    }
    Button chipBtn(String s,View.OnClickListener l){
        Button b=new Button(this); b.setText(s); b.setAllCaps(false);
        b.setTextColor(text()); b.setBackground(round(card(),12));
        b.setMinHeight(dp(44)); b.setOnClickListener(l);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(3),dp(3),dp(3),dp(3)); b.setLayoutParams(lp);
        return b;
    }
    EditText input(String hint,String value,boolean password,boolean multiline){
        EditText e=new EditText(this); e.setHint(hint);
        if(value!=null)e.setText(value);
        e.setTextColor(text()); e.setHintTextColor(muted());
        int type=InputType.TYPE_CLASS_TEXT;
        if(password)type|=InputType.TYPE_TEXT_VARIATION_PASSWORD;
        if(multiline){ type|=InputType.TYPE_TEXT_FLAG_MULTI_LINE; e.setMinLines(5); e.setGravity(Gravity.TOP); }
        e.setInputType(type);
        return e;
    }
    LinearLayout column(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    LinearLayout row(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }

    private void buildShell(){
        LinearLayout root=column();
        root.setBackgroundColor(bg());
        ScrollView scroll=new ScrollView(this);
        content=column();
        content.setPadding(dp(14),dp(14),dp(14),dp(14));
        scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,0,1f));
        navBar=row();
        navBar.setBackgroundColor(dark?0xFF020617:NAVY);
        navBar.setPadding(dp(2),dp(4),dp(2),dp(4));
        String[][] nav={{"home","🏠"},{"tools","🧰"},{"files","📁"},{"history","🕘"},{"settings","⚙️"}};
        for(String[] n:nav){
            Button b=new Button(this);
            boolean active=screen.equals(n[0]);
            b.setText(n[1]+"\n"+I18n.t(n[0]));
            b.setAllCaps(false); b.setTextSize(active?13:11);
            if(active)b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setTextColor(active?0xFFFFFFFF:0xFFCBD5E1);
            b.setBackground(active?round(PURPLE,16):null);
            b.setContentDescription(I18n.t(n[0]));
            b.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
            final String target=n[0];
            b.setOnClickListener(v->{ screen=target; buildShell(); });
            navBar.addView(b);
        }
        root.addView(navBar);
        setContentView(root);
        render();
    }
    private void render(){
        content.removeAllViews();
        if ("home".equals(screen)) renderHome();
        else if ("tools".equals(screen)) renderTools();
        else if ("files".equals(screen)) renderFiles();
        else if ("history".equals(screen)) renderHistory();
        else renderSettings();
    }
    private void header(){
        LinearLayout h=column();
        h.setBackground(round(NAVY,18)); h.setPadding(dp(16),dp(16),dp(16),dp(16));
        TextView title=tv("PDFPilot",26,Color.WHITE,true);
        TextView tag=tv(I18n.t("tagline"),14,0xFFBFDBFE,false);
        h.addView(title); h.addView(tag);
        content.addView(h);
        content.addView(primaryBtn("📂 "+I18n.t("open_pdf"),v->pickPdfForViewer()));
    }
    private View toolCard(ToolCatalog.Tool tool){
        LinearLayout c=column();
        c.setBackground(round(card(),16)); c.setPadding(dp(12),dp(12),dp(12),dp(12));
        c.setMinimumHeight(dp(104));
        ToolIconView badge=new ToolIconView(this,tool);
        badge.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));
        c.addView(badge);
        c.addView(tv(I18n.t(tool.id),15,text(),true));
        c.addView(tv(I18n.t(tool.id+"_d"),12,muted(),false));
        c.addView(tv(I18n.fa?"‹":"›",16,BLUE,true));
        c.setOnClickListener(v->startTool(tool.id));
        c.setContentDescription(I18n.t(tool.id));
        GridLayout.LayoutParams lp=new GridLayout.LayoutParams();
        lp.width=0; lp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);
        lp.setMargins(dp(4),dp(4),dp(4),dp(4));
        c.setLayoutParams(lp);
        return c;
    }
    private void toolGrid(List<ToolCatalog.Tool> tools){
        GridLayout grid=new GridLayout(this);
        grid.setColumnCount(2);
        for(ToolCatalog.Tool t:tools) grid.addView(toolCard(t));
        content.addView(grid);
    }
    private void renderHome(){
        header();
        content.addView(tv(I18n.t("quick"),18,text(),true));
        toolGrid(Arrays.asList(ToolCatalog.TOOLS).subList(0,6));
        List<Store.Entry> favs=store.favorites();
        if(!favs.isEmpty()){
            content.addView(tv("⭐ "+I18n.t("favorites"),18,text(),true));
            for(Store.Entry e:favs) content.addView(fileRow(new File(e.path),e.name));
        }
        content.addView(tv(I18n.t("recent"),18,text(),true));
        List<Store.Entry> recent=store.recent();
        if(recent.isEmpty()) content.addView(tv(I18n.t("no_recent"),14,muted(),false));
        int shown=0;
        for(Store.Entry e:recent){
            File f=new File(e.path);
            if(!f.exists()) continue;
            content.addView(fileRow(f,e.name));
            if(++shown>=8) break;
        }
    }
    private void renderTools(){
        content.addView(tv(I18n.t("all_tools"),22,text(),true));
        EditText search=input(I18n.t("search_tools"),toolQuery,false,false);
        content.addView(search);
        content.addView(primaryBtn(I18n.t("search"),v->{ toolQuery=search.getText().toString().trim(); render(); }));
        List<ToolCatalog.Tool> list=new ArrayList<>();
        for(ToolCatalog.Tool t:ToolCatalog.TOOLS){
            if(toolQuery.isEmpty()
                || I18n.t(t.id).toLowerCase().contains(toolQuery.toLowerCase())
                || t.id.contains(toolQuery.toLowerCase())) list.add(t);
        }
        toolGrid(list);
    }
    File outputDir(){
        File base=getExternalFilesDir(null);
        if(base==null) base=getFilesDir();
        File dir=new File(base,"PDFPilot");
        if(!dir.exists()) dir.mkdirs();
        return dir;
    }
    List<File> outputFiles(){
        File[] files=outputDir().listFiles();
        List<File> out=new ArrayList<>();
        if(files!=null) for(File f:files) if(f.isFile()&&!f.getName().endsWith(".tmp")) out.add(f);
        return out;
    }
    private void renderFiles(){
        content.addView(tv(I18n.t("files"),22,text(),true));
        EditText search=input(I18n.t("search_files"),fileQuery,false,false);
        content.addView(search);
        LinearLayout sorts=row();
        sorts.addView(chipBtn(I18n.t("search"),v->{ fileQuery=search.getText().toString().trim(); render(); }));
        sorts.addView(chipBtn(I18n.t("by_date"),v->{ fileSort="date"; render(); }));
        sorts.addView(chipBtn(I18n.t("by_name"),v->{ fileSort="name"; render(); }));
        sorts.addView(chipBtn(I18n.t("by_size"),v->{ fileSort="size"; render(); }));
        HorizontalScrollView hs=new HorizontalScrollView(this); hs.addView(sorts); content.addView(hs);
        List<File> files=outputFiles();
        // include recent external copies not in output dir
        for(Store.Entry e:store.recent()){
            File f=new File(e.path);
            if(f.exists()&&!files.contains(f)) files.add(f);
        }
        List<File> filtered=new ArrayList<>();
        for(File f:files) if(fileQuery.isEmpty()||normalize(f.getName()).contains(normalize(fileQuery))) filtered.add(f);
        if("name".equals(fileSort)) Collections.sort(filtered,Comparator.comparing(f->f.getName().toLowerCase()));
        else if("size".equals(fileSort)) Collections.sort(filtered,(a,b)->Long.compare(b.length(),a.length()));
        else Collections.sort(filtered,(a,b)->Long.compare(b.lastModified(),a.lastModified()));
        if(filtered.isEmpty()) content.addView(tv(I18n.t("empty_files"),14,muted(),false));
        for(File f:filtered) content.addView(fileRow(f,f.getName()));
    }
    static String normalize(String s){ return FormatUtil.normalize(s); }
    private View fileRow(File f,String name){
        LinearLayout c=row();
        c.setBackground(round(card(),14)); c.setPadding(dp(10),dp(8),dp(10),dp(8));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0,dp(4),0,dp(4)); c.setLayoutParams(lp);
        c.addView(tv(f.getName().toLowerCase().endsWith(".pdf")?"📄":"📎",22,text(),false));
        LinearLayout info=column();
        info.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
        info.addView(tv(name,14,text(),true));
        info.addView(tv(formatSize(f.length())+" • "+formatDate(f.lastModified()),12,muted(),false));
        c.addView(info);
        c.addView(chipBtn(store.isFavorite(f.getAbsolutePath())?"⭐":"☆",v->{
            store.addRecent(f); store.toggleFavorite(f.getAbsolutePath()); render();
        }));
        c.addView(chipBtn("⋮",v->fileActions(f)));
        c.setOnClickListener(v->{ if(f.getName().toLowerCase().endsWith(".pdf")) openViewer(f); else shareFile(f); });
        return c;
    }
    private void fileActions(File f){
        String[] items={I18n.t("open"),I18n.t("share"),I18n.t("rename"),I18n.t("details"),I18n.t("delete")};
        new AlertDialog.Builder(this).setTitle(f.getName()).setItems(items,(d,w)->{
            if(w==0){ if(f.getName().toLowerCase().endsWith(".pdf")) openViewer(f); else shareFile(f); }
            else if(w==1) shareFile(f);
            else if(w==2){
                EditText e=input(I18n.t("rename"),f.getName(),false,false);
                new AlertDialog.Builder(this).setTitle(I18n.t("rename")).setView(e)
                    .setPositiveButton(I18n.t("save"),(dd,ww)->{
                        String name=sanitize(e.getText().toString());
                        File target=new File(f.getParentFile(),name);
                        if(!target.exists()&&f.renameTo(target)){ store.addRecent(target); render(); }
                        else toast(I18n.t("error"));
                    }).setNegativeButton(I18n.t("cancel"),null).show();
            }
            else if(w==3){
                exec.execute(()->{
                    String extra="";
                    if(f.getName().toLowerCase().endsWith(".pdf")){
                        try{ extra="\n"+I18n.t("pages")+": "+PdfOps.pageCount(f,passwords.getOrDefault(f.getAbsolutePath(),"")); }
                        catch(Exception ex){ extra="\n"+I18n.t("password_needed"); }
                    }
                    String msg=f.getAbsolutePath()+"\n"+formatSize(f.length())+"\n"+formatDate(f.lastModified())+extra;
                    runOnUiThread(()->new AlertDialog.Builder(this).setTitle(I18n.t("details"))
                        .setMessage(msg).setPositiveButton(I18n.t("done"),null).show());
                });
            }
            else {
                new AlertDialog.Builder(this).setTitle(I18n.t("confirm_delete")).setMessage(f.getName())
                    .setPositiveButton(I18n.t("delete"),(dd,ww)->{ f.delete(); render(); })
                    .setNegativeButton(I18n.t("cancel"),null).show();
            }
        }).show();
    }
    private void renderHistory(){
        content.addView(tv(I18n.t("history"),22,text(),true));
        List<Store.Entry> history=store.history();
        if(history.isEmpty()) content.addView(tv(I18n.t("empty_history"),14,muted(),false));
        for(Store.Entry e:history){
            LinearLayout c=column();
            c.setBackground(round(card(),14)); c.setPadding(dp(10),dp(8),dp(10),dp(8));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0,dp(4),0,dp(4)); c.setLayoutParams(lp);
            c.addView(tv(I18n.t(e.op)+" — "+e.name,14,text(),true));
            c.addView(tv(formatDate(e.time),12,muted(),false));
            final File f=new File(e.path);
            c.setOnClickListener(v->{ if(f.exists()&&f.getName().toLowerCase().endsWith(".pdf")) openViewer(f); });
            content.addView(c);
        }
        if(!history.isEmpty()) content.addView(primaryBtn(I18n.t("clear_history"),v->{ store.clearHistory(); render(); }));
    }
    private void renderSettings(){
        content.addView(tv(I18n.t("settings"),22,text(),true));
        content.addView(tv(I18n.t("language"),16,text(),true));
        LinearLayout lang=row();
        lang.addView(chipBtn("English"+(!I18n.fa?" ✓":""),v->{ store.put("lang","en"); applyPrefs(); buildShell(); }));
        lang.addView(chipBtn("فارسی"+(I18n.fa?" ✓":""),v->{ store.put("lang","fa"); applyPrefs(); buildShell(); }));
        content.addView(lang);
        content.addView(tv(I18n.t("lang_status"),12,muted(),false));
        content.addView(tv(I18n.t("theme"),16,text(),true));
        LinearLayout theme=row();
        String curTheme=store.get("theme","system");
        theme.addView(chipBtn(I18n.t("light")+("light".equals(curTheme)?" ✓":""),v->{ store.put("theme","light"); applyPrefs(); buildShell(); }));
        theme.addView(chipBtn(I18n.t("dark")+("dark".equals(curTheme)?" ✓":""),v->{ store.put("theme","dark"); applyPrefs(); buildShell(); }));
        theme.addView(chipBtn(I18n.t("system")+("system".equals(curTheme)?" ✓":""),v->{ store.put("theme","system"); applyPrefs(); buildShell(); }));
        content.addView(theme);
        content.addView(tv(I18n.t("calendar"),16,text(),true));
        LinearLayout cal=row();
        cal.addView(chipBtn(I18n.t("gregorian")+(!I18n.solar?" ✓":""),v->{ store.put("calendar","gregorian"); applyPrefs(); buildShell(); }));
        cal.addView(chipBtn(I18n.t("solar")+(I18n.solar?" ✓":""),v->{ store.put("calendar","solar"); applyPrefs(); buildShell(); }));
        content.addView(cal);
        long used=dirSize(outputDir())+dirSize(getCacheDir());
        content.addView(tv(I18n.fmt("storage",formatSize(used)),14,muted(),false));
        content.addView(primaryBtn(I18n.t("clear_temp"),v->{ cleanTemp(); toast(I18n.t("done")); render(); }));
        content.addView(primaryBtn(I18n.t("clear_history"),v->{ store.clearHistory(); render(); }));
        content.addView(primaryBtn(I18n.t("help"),v->infoDialog(I18n.t("help"),I18n.t("help_text"))));
        content.addView(primaryBtn(I18n.t("privacy"),v->infoDialog(I18n.t("privacy"),I18n.t("privacy_text"))));
        LinearLayout about=column();
        about.setBackground(round(card(),16)); about.setPadding(dp(14),dp(12),dp(14),dp(12));
        about.addView(tv(I18n.t("about")+" — PDFPilot",17,text(),true));
        about.addView(tv(I18n.t("tagline"),13,muted(),false));
        about.addView(tv(I18n.t("version")+": 1.0.2",14,text(),false));
        about.addView(tv(I18n.t("dev_team"),14,text(),true));
        TextView email=tv(I18n.t("support_email"),14,BLUE,false);
        email.setOnClickListener(v->{
            ClipboardManager cm=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
            if(cm!=null) cm.setPrimaryClip(ClipData.newPlainText("email","Mozkingdom@gmail.com"));
            toast(I18n.t("copied"));
        });
        about.addView(email);
        about.addView(primaryBtn(I18n.t("licenses"),v->{
            try{ java.io.InputStream in=getAssets().open("licenses.txt");
                byte[] buf=new byte[in.available()]; int n=in.read(buf); in.close();
                infoDialog(I18n.t("licenses"),new String(buf,0,n,"UTF-8"));
            }catch(Exception e){ toast(I18n.t("error")); }
        }));
        content.addView(about);
    }
    private void infoDialog(String title,String body){
        TextView t=tv(body,15,text(),false); t.setPadding(dp(16),dp(12),dp(16),dp(12));
        ScrollView s=new ScrollView(this); s.addView(t);
        new AlertDialog.Builder(this).setTitle(title).setView(s)
            .setPositiveButton(I18n.t("done"),null).show();
    }
    private void showOnboarding(int step){
        String[] titles={I18n.t("onboard1_t"),I18n.t("onboard2_t"),I18n.t("onboard3_t")};
        String[] bodies={I18n.t("onboard1_d"),I18n.t("onboard2_d"),I18n.t("onboard3_d")};
        String[] icons={"🧩","🗜️","🔒"};
        new AlertDialog.Builder(this)
            .setTitle(icons[step]+" PDFPilot — "+titles[step])
            .setMessage(bodies[step]+"\n\n"+I18n.t("tagline"))
            .setPositiveButton(step<2?I18n.t("next"):I18n.t("start"),(d,w)->{
                if(step<2) showOnboarding(step+1);
                else store.putBool("onboarded",true);
            })
            .setNegativeButton(I18n.t("skip"),(d,w)->store.putBool("onboarded",true))
            .setCancelable(false).show();
    }
    // ---------- formatting ----------
    String formatSize(long b){ return FormatUtil.formatSize(b); }
    String formatDate(long m){ return FormatUtil.formatDate(m); }
    long dirSize(File d){ return FormatUtil.dirSize(d); }
    void cleanTemp(){
        try {
            File[] files=getCacheDir().listFiles();
            if(files!=null) for(File f:files)
                if(f.getName().endsWith(".tmp")||f.getName().startsWith("view_")) f.delete();
            File[] outs=outputDir().listFiles();
            if(outs!=null) for(File f:outs) if(f.getName().endsWith(".tmp")) f.delete();
        } catch(Exception ignored){}
    }
    static String sanitize(String n){ return FormatUtil.sanitize(n); }
    File uniqueOutput(String base,String ext){
        String clean=sanitize(base);
        if(clean.toLowerCase().endsWith(ext)) clean=clean.substring(0,clean.length()-ext.length());
        File f=new File(outputDir(),clean+ext);
        int i=1;
        while(f.exists()) f=new File(outputDir(),clean+" ("+(++i)+")"+ext);
        return f;
    }
    String baseName(File f){
        String n=f.getName(); int dot=n.lastIndexOf('.');
        return dot>0?n.substring(0,dot):n;
    }

    // ---------- picking ----------
    void pickPdfForViewer(){ pendingTool="viewer"; pick("application/pdf",false); }
    void startTool(String id){
        pendingTool=id;
        if ("text2pdf".equals(id)) textToPdfDialog();
        else if ("scan".equals(id)) scanScreen();
        else if ("merge".equals(id)) pick("application/pdf",true);
        else if ("images".equals(id)) pick("image/*",true);
        else pick("application/pdf",false);
    }
    void pick(String type,boolean multiple){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(type);
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,multiple);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivityForResult(intent,REQ_PICK); }
        catch(Exception e){ toast(I18n.t("error")+": "+e.getMessage()); }
    }
    String displayName(Uri uri){
        Cursor c=null;
        try {
            c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null);
            if(c!=null&&c.moveToFirst()) return c.getString(0);
        } catch(Exception ignored){}
        finally { if(c!=null)c.close(); }
        return "file_"+System.currentTimeMillis();
    }
    File copyUri(Uri uri) throws Exception {
        String name=sanitize(displayName(uri));
        File dir=new File(getCacheDir(),"imports"); if(!dir.exists())dir.mkdirs();
        if(dir.getFreeSpace()<50L*1024*1024) throw new Exception(I18n.t("insufficient_storage")); File out=new File(dir,System.currentTimeMillis()+"_"+name);
        InputStream in=getContentResolver().openInputStream(uri);
        if(in==null) throw new Exception("cannot open");
        FileOutputStream o=new FileOutputStream(out);
        byte[] buf=new byte[65536]; int n; long total=0;
        while((n=in.read(buf))>0){ o.write(buf,0,n); total+=n; if(total>500L*1024*1024){o.close();in.close();out.delete();throw new Exception("file too large (>500 MB)");} }
        in.close(); o.close();
        if(total==0){ out.delete(); throw new Exception("empty file"); }
        return out;
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK) return;
        if(request==REQ_CAMERA){
            if(cameraTarget!=null&&cameraTarget.exists()&&cameraTarget.length()>0){
                scanPages.add(cameraTarget); scanModes.add(0); scanRot.add(0);
            }
            scanScreen(); return;
        }
        if(data==null) return;
        List<Uri> uris=new ArrayList<>();
        if(data.getClipData()!=null){
            for(int i=0;i<data.getClipData().getItemCount();i++)
                uris.add(data.getClipData().getItemAt(i).getUri());
        } else if(data.getData()!=null) uris.add(data.getData());
        if(uris.isEmpty()) return;
        if(request==REQ_WM_IMAGE){
            exec.execute(()->{
                try {
                    File img=copyUri(uris.get(0));
                    Bitmap bmp=AndroidPdf.decodeFile(img,1200);
                    byte[] jpeg=AndroidPdf.toJpeg(bmp,88); bmp.recycle();
                    runOnUiThread(()->watermarkImageOptions(jpeg));
                } catch(Exception e){ runOnUiThread(()->toast(I18n.t("error")+": "+e.getMessage())); }
            });
            return;
        }
        if(request!=REQ_PICK) return;
        String tool=pendingTool;
        ProgressDialog pd=progress(I18n.t("working"));
        exec.execute(()->{
            try {
                List<File> files=new ArrayList<>();
                for(Uri uri:uris) files.add(copyUri(uri));
                runOnUiThread(()->{ pd.dismiss(); onPicked(tool,files); });
            } catch(Exception e){
                runOnUiThread(()->{ pd.dismiss(); toast(I18n.t("error")+": "+e.getMessage()); });
            }
        });
    }
    File wmSource=null;
    void onPicked(String tool,List<File> files){
        if(files.isEmpty()||tool==null) return;
        if("viewer".equals(tool)){ ensurePassword(files.get(0),()->openViewer(files.get(0))); return; }
        if("scan_gallery".equals(tool)){
            for(File f:files){ scanPages.add(f); scanModes.add(0); scanRot.add(0); }
            scanScreen(); return;
        }
        if("merge".equals(tool)){
            if(files.size()<2){ toast(I18n.t("pick_pdfs")); return; }
            ensureMergePasswords(files,0); return;
        }
        if("images".equals(tool)){ imagesOptions(files); return; }
        File f=files.get(0);
        ensurePassword(f,()->toolOptions(tool,f));
    }
    void ensureMergePasswords(List<File> files,int idx){
        if(idx>=files.size()){ mergeOptions(files); return; }
        ensurePassword(files.get(idx),()->ensureMergePasswords(files,idx+1));
    }
    interface Action { void run(); }
    void ensurePassword(File f,Action next){
        exec.execute(()->{
            boolean needs=false; boolean readable=true;
            try { needs=PdfOps.needsPassword(f); PdfOps.pageCount(f,passwords.getOrDefault(f.getAbsolutePath(),"")); }
            catch(InvalidPasswordException e){ needs=true; }
            catch(Exception e){ readable=false; }
            final boolean n=needs, r=readable; sourceEncrypted=n;
            runOnUiThread(()->{
                if(!r&&!n){ toast(I18n.t("invalid_pdf")); return; }
                if(!n){ next.run(); return; }
                EditText e=input(I18n.t("password"),"",true,false);
                new AlertDialog.Builder(this).setTitle(I18n.t("password_needed")).setView(e)
                    .setPositiveButton(I18n.t("open"),(d,w)->{
                        String pw=e.getText().toString();
                        exec.execute(()->{
                            try {
                                PdfOps.pageCount(f,pw);
                                passwords.put(f.getAbsolutePath(),pw);
                                runOnUiThread(next::run);
                            } catch(Exception ex){
                                runOnUiThread(()->toast(I18n.t("wrong_password")));
                            }
                        });
                    }).setNegativeButton(I18n.t("cancel"),null).show();
            });
        });
    }
    String pw(File f){ return passwords.getOrDefault(f.getAbsolutePath(),""); }
    ProgressDialog progress(String title){
        cancelFlag.set(false);
        ProgressDialog pd=new ProgressDialog(this);
        pd.setTitle(title); pd.setMessage(I18n.t("working"));
        pd.setCancelable(true);
        pd.setButton(AlertDialog.BUTTON_NEGATIVE,I18n.t("cancel"),(d,w)->cancelFlag.set(true));
        pd.show();
        return pd;
    }
    PdfOps.Progress progressCb(ProgressDialog pd){
        return new PdfOps.Progress(){
            public boolean cancelled(){ return cancelFlag.get(); }
            public void on(int done,int total){
                runOnUiThread(()->pd.setMessage(I18n.t("working")+" "+done+"/"+total));
            }
        };
    }
    interface Job { PdfOps.Result run(PdfOps.Progress p) throws Exception; }
    void runJob(String toolId,String sourceName,Job job){
        if(outputDir().getFreeSpace()<20L*1024*1024){ toast(I18n.t("insufficient_storage")); return; }
        ProgressDialog pd=progress(I18n.t(toolId));
        exec.execute(()->{
            try {
                PdfOps.Result r=job.run(progressCb(pd));
                runOnUiThread(()->{
                    pd.dismiss();
                    store.addRecent(r.file);
                    store.addHistory(toolId,sourceName,r.file.getAbsolutePath());
                    successDialog(r);
                    if("files".equals(screen)||"home".equals(screen)) render();
                });
            } catch(PdfOps.Cancelled e){
                runOnUiThread(()->{ pd.dismiss(); toast(I18n.t("cancelled")); });
            } catch(InvalidPasswordException e){
                runOnUiThread(()->{ pd.dismiss(); toast(I18n.t("wrong_password")); });
            } catch(Exception e){
                runOnUiThread(()->{ pd.dismiss(); toast(I18n.t("error")+": "+e.getMessage()); });
            }
        });
    }
    void successDialog(PdfOps.Result r){
        new AlertDialog.Builder(this).setTitle("✅ "+I18n.t("done"))
            .setMessage(I18n.t("output_saved")+r.file.getName()+(sourceEncrypted?"\n"+I18n.t("output_unencrypted"):"")+"\n"
                +formatSize(r.size)+" • "+I18n.fmt("verified",r.pages))
            .setPositiveButton(I18n.t("open"),(d,w)->openViewer(r.file))
            .setNeutralButton(I18n.t("share"),(d,w)->shareFile(r.file))
            .setNegativeButton(I18n.t("done"),null).show();
    }
    void openViewer(File f){
        store.addRecent(f);
        Intent intent=new Intent(this,ViewerActivity.class);
        intent.putExtra("path",f.getAbsolutePath());
        intent.putExtra("password",pw(f));
        startActivity(intent);
    }
    void shareFile(File f){
        Intent intent=new Intent(Intent.ACTION_SEND);
        intent.setType(f.getName().toLowerCase().endsWith(".pdf")?"application/pdf":
            f.getName().toLowerCase().endsWith(".txt")?"text/plain":"application/octet-stream");
        intent.putExtra(Intent.EXTRA_STREAM,ShareProvider.uriFor(f));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(intent,I18n.t("share")));
    }
    Spinner spinner(String[] items){
        Spinner s=new Spinner(this);
        s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,items));
        return s;
    }
    // ---------- tool options ----------
    void toolOptions(String tool,File f){
        switch(tool){
            case "split": splitOptions(f); break;
            case "compress": compressOptions(f); break;
            case "organize": organizeOptions(f); break;
            case "rotate": rotateOptions(f); break;
            case "watermark": watermarkOptions(f); break;
            case "pagenum": pageNumOptions(f); break;
            case "protect": protectOptions(f); break;
            case "unlock": unlockOptions(f); break;
            case "sign": signOptions(f); break;
            case "extract_text": extractText(f); break;
            case "ocr": ocrOptions(f); break;
            case "metadata": metadataOptions(f); break;
            default: toast(I18n.t("error"));
        }
    }
    void mergeOptions(List<File> files){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        layout.addView(tv(files.size()+" PDF",15,text(),true));
        for(File f:files) layout.addView(tv("• "+f.getName(),13,muted(),false));
        EditText name=input("merged.pdf","merged",false,false);
        layout.addView(name);
        new AlertDialog.Builder(this).setTitle(I18n.t("merge")).setView(layout)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                File out=uniqueOutput(name.getText().toString(),".pdf");
                runJob("merge",files.get(0).getName(),p->{
                    List<String> pws=new ArrayList<>();
                    for(File f:files){
                        if(PdfOps.needsPassword(f)&&!passwords.containsKey(f.getAbsolutePath()))
                            throw new java.io.IOException("password needed: "+f.getName());
                        pws.add(pw(f));
                    }
                    return PdfOps.merge(files,pws,out,p);
                });
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    void splitOptions(File f){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        EditText ranges=input(I18n.t("ranges_hint"),"",false,false);
        CheckBox each=new CheckBox(this); each.setText(I18n.t("each_separate")); each.setTextColor(text());
        layout.addView(ranges); layout.addView(each);
        new AlertDialog.Builder(this).setTitle(I18n.t("split")).setView(layout)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                String rangeText=ranges.getText().toString();
                boolean separate=each.isChecked();
                runJob("split",f.getName(),p->{
                    int total=PdfOps.pageCount(f,pw(f));
                    List<Integer> pages=PdfOps.parseRanges(rangeText,total);
                    if(separate){
                        List<PdfOps.Result> results=PdfOps.splitEach(f,pw(f),pages,outputDir(),baseName(f),p);
                        for(PdfOps.Result rr:results) runOnUiThread(()->{store.addRecent(rr.file);store.addHistory("split",f.getName(),rr.file.getAbsolutePath());});
                        return results.get(0);
                    }
                    File out=uniqueOutput(baseName(f)+"_extract",".pdf");
                    return PdfOps.extract(f,pw(f),pages,out,p);
                });
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    void compressOptions(File f){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        layout.addView(tv(formatSize(f.length()),14,muted(),false));
        Spinner preset=spinner(new String[]{I18n.t("high_q"),I18n.t("balanced"),I18n.t("small")});
        preset.setSelection(1);
        CheckBox strip=new CheckBox(this); strip.setText(I18n.t("metadata")+" ✕"); strip.setTextColor(text());
        layout.addView(preset); layout.addView(strip);
        new AlertDialog.Builder(this).setTitle(I18n.t("compress")).setView(layout)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                int[] dims={2200,1600,1100}; int[] quals={88,72,52};
                int idx=preset.getSelectedItemPosition();
                boolean stripMeta=strip.isChecked();
                File out=uniqueOutput(baseName(f)+"_compressed",".pdf");
                ProgressDialog pd=progress(I18n.t("compress"));
                exec.execute(()->{
                    try {
                        PdfOps.Result r=AndroidPdf.compress(f,pw(f),dims[idx],quals[idx],stripMeta,out,progressCb(pd));
                        runOnUiThread(()->{
                            pd.dismiss();
                            long orig=f.length();
                            String pct=orig>0?String.format(Locale.US,"%+.1f%%",(r.size-orig)*100f/orig):"";
                            String msg=I18n.fmt("compress_result",formatSize(orig),formatSize(r.size),pct);
                            if(r.size>=orig){
                                new AlertDialog.Builder(this).setTitle(I18n.t("compress"))
                                    .setMessage(msg+"\n"+I18n.t("larger_warn"))
                                    .setPositiveButton(I18n.t("keep"),(dd,ww)->{
                                        store.addRecent(r.file); store.addHistory("compress",f.getName(),r.file.getAbsolutePath());
                                        successDialog(r);
                                    })
                                    .setNegativeButton(I18n.t("discard"),(dd,ww)->r.file.delete()).show();
                            } else {
                                store.addRecent(r.file); store.addHistory("compress",f.getName(),r.file.getAbsolutePath());
                                toast(msg); successDialog(r);
                            }
                        });
                    } catch(Exception e){
                        runOnUiThread(()->{ pd.dismiss(); toast(I18n.t("error")+": "+e.getMessage()); });
                    }
                });
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    void rotateOptions(File f){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        EditText ranges=input(I18n.t("ranges_hint"),"",false,false);
        Spinner deg=spinner(new String[]{"90°","180°","270°"});
        layout.addView(ranges); layout.addView(deg);
        new AlertDialog.Builder(this).setTitle(I18n.t("rotate")).setView(layout)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                int degrees=(deg.getSelectedItemPosition()+1)*90;
                String rangeText=ranges.getText().toString();
                File out=uniqueOutput(baseName(f)+"_rotated",".pdf");
                runJob("rotate",f.getName(),p->{
                    List<Integer> pages=PdfOps.parseRanges(rangeText,PdfOps.pageCount(f,pw(f)));
                    return PdfOps.rotate(f,pw(f),pages,degrees,out,p);
                });
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    void watermarkOptions(File f){
        wmSource=f;
        String[] items={I18n.t("watermark_text"),I18n.t("images")};
        new AlertDialog.Builder(this).setTitle(I18n.t("watermark")).setItems(items,(d,w)->{
            if(w==0) watermarkTextOptions(f);
            else {
                Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("image/*");
                startActivityForResult(intent,REQ_WM_IMAGE);
            }
        }).show();
    }
    void watermarkTextOptions(File f){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        EditText text=input(I18n.t("watermark_text"),"CONFIDENTIAL",false,false);
        EditText opacity=input(I18n.t("opacity")+" %","30",false,false);
        opacity.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText size=input(I18n.t("size"),"48",false,false);
        size.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText ranges=input(I18n.t("ranges_hint"),"",false,false);
        layout.addView(text); layout.addView(opacity); layout.addView(size); layout.addView(ranges);
        new AlertDialog.Builder(this).setTitle(I18n.t("watermark")).setView(layout)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                float op=parseFloat(opacity.getText().toString(),30)/100f;
                float sz=parseFloat(size.getText().toString(),48);
                String wm=text.getText().toString(), rangeText=ranges.getText().toString();
                File out=uniqueOutput(baseName(f)+"_watermark",".pdf");
                runJob("watermark",f.getName(),p->{
                    List<Integer> pages=PdfOps.parseRanges(rangeText,PdfOps.pageCount(f,pw(f)));
                    return PdfOps.watermarkText(f,pw(f),wm,op,sz,pages,out,p);
                });
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    void watermarkImageOptions(byte[] jpeg){
        File f=wmSource; if(f==null) return;
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        EditText opacity=input(I18n.t("opacity")+" %","35",false,false);
        opacity.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText ranges=input(I18n.t("ranges_hint"),"",false,false);
        layout.addView(opacity); layout.addView(ranges);
        new AlertDialog.Builder(this).setTitle(I18n.t("watermark")).setView(layout)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                float op=parseFloat(opacity.getText().toString(),35)/100f;
                String rangeText=ranges.getText().toString();
                File out=uniqueOutput(baseName(f)+"_watermark",".pdf");
                runJob("watermark",f.getName(),p->{
                    List<Integer> pages=PdfOps.parseRanges(rangeText,PdfOps.pageCount(f,pw(f)));
                    return PdfOps.watermarkImage(f,pw(f),jpeg,op,0.55f,pages,out,p);
                });
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    float parseFloat(String s,float def){
        try{ return Float.parseFloat(s.trim()); }catch(Exception e){ return def; }
    }
    void pageNumOptions(File f){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        EditText start=input(I18n.t("start_number"),"1",false,false);
        start.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText prefix=input("prefix","",false,false);
        EditText suffix=input("suffix","",false,false);
        CheckBox skip=new CheckBox(this); skip.setText(I18n.t("skip_first")); skip.setTextColor(text());
        layout.addView(start); layout.addView(prefix); layout.addView(suffix); layout.addView(skip);
        new AlertDialog.Builder(this).setTitle(I18n.t("pagenum")).setView(layout)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                int startNum=(int)parseFloat(start.getText().toString(),1);
                boolean skipFirst=skip.isChecked();
                String pre=prefix.getText().toString(), suf=suffix.getText().toString();
                File out=uniqueOutput(baseName(f)+"_numbered",".pdf");
                runJob("pagenum",f.getName(),p->PdfOps.pageNumbers(f,pw(f),startNum,skipFirst,pre,suf,11f,out,p));
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    void protectOptions(File f){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        layout.addView(tv(I18n.t("protect_note"),13,muted(),false));
        EditText pw1=input(I18n.t("password"),"",true,false);
        EditText pw2=input(I18n.t("confirm_password"),"",true,false);
        Spinner bits=spinner(new String[]{I18n.t("aes128"),I18n.t("aes256")});
        layout.addView(pw1); layout.addView(pw2); layout.addView(bits);
        new AlertDialog.Builder(this).setTitle(I18n.t("protect")).setView(layout)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                String a=pw1.getText().toString(), b=pw2.getText().toString();
                if(a.isEmpty()||!a.equals(b)){ toast(I18n.t("password_mismatch")); return; }
                int keyLength=bits.getSelectedItemPosition()==1?256:128;
                File out=uniqueOutput(baseName(f)+"_protected",".pdf");
                runJob("protect",f.getName(),p->PdfOps.protect(f,pw(f),a,keyLength,out,p));
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    void unlockOptions(File f){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        layout.addView(tv(I18n.t("unlock_note"),13,muted(),false));
        EditText pwInput=input(I18n.t("password"),pw(f),true,false);
        layout.addView(pwInput);
        new AlertDialog.Builder(this).setTitle(I18n.t("unlock")).setView(layout)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                String password=pwInput.getText().toString();
                File out=uniqueOutput(baseName(f)+"_unlocked",".pdf");
                runJob("unlock",f.getName(),p->PdfOps.unlock(f,password,out,p));
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    void imagesOptions(List<File> files){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        layout.addView(tv(files.size()+" 🖼️",15,text(),true));
        Spinner paper=spinner(new String[]{I18n.t("a4"),I18n.t("letter"),I18n.t("size")+" (original)"});
        Spinner orient=spinner(new String[]{I18n.t("portrait"),I18n.t("landscape")});
        Spinner quality=spinner(new String[]{I18n.t("high_q"),I18n.t("balanced"),I18n.t("small")});
        quality.setSelection(1);
        EditText name=input("images.pdf","images",false,false);
        layout.addView(paper); layout.addView(orient); layout.addView(quality); layout.addView(name);
        new AlertDialog.Builder(this).setTitle(I18n.t("images")).setView(layout)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                int paperIdx=paper.getSelectedItemPosition();
                boolean landscape=orient.getSelectedItemPosition()==1;
                int qIdx=quality.getSelectedItemPosition();
                File out=uniqueOutput(name.getText().toString(),".pdf");
                runJob("images",files.get(0).getName(),p->{
                    int[] dims={2600,1800,1200}; int[] quals={92,82,65};
                    List<byte[]> jpegs=new ArrayList<>();
                    for(File img:files){
                        PdfOps.check(p);
                        Bitmap bmp=AndroidPdf.decodeFile(img,dims[qIdx]);
                        jpegs.add(AndroidPdf.toJpeg(bmp,quals[qIdx]));
                        bmp.recycle();
                    }
                    float pw=paperIdx==0?595f:paperIdx==1?612f:0;
                    float ph=paperIdx==0?842f:paperIdx==1?792f:0;
                    if(landscape&&pw>0){ float t=pw;pw=ph;ph=t; }
                    return PdfOps.imagesToPdf(jpegs,pw,ph,pw>0?36f:0,out,p);
                });
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    void textToPdfDialog(){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        EditText text=input(I18n.t("text_hint"),"",false,true);
        EditText name=input("text.pdf","text",false,false);
        layout.addView(text); layout.addView(name);
        new AlertDialog.Builder(this).setTitle(I18n.t("text2pdf")).setView(layout)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                String contentText=text.getText().toString();
                File out=uniqueOutput(name.getText().toString(),".pdf");
                runJob("text2pdf",out.getName(),p->PdfOps.textToPdf(contentText,595f,842f,48f,12f,out,p));
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    void extractText(File f){
        ProgressDialog pd=progress(I18n.t("extract_text"));
        exec.execute(()->{
            try {
                String text=PdfOps.extractText(f,pw(f),0,0);
                runOnUiThread(()->{ pd.dismiss(); showTextResult("extract_text",f,text); });
            } catch(Exception e){
                runOnUiThread(()->{ pd.dismiss(); toast(I18n.t("error")+": "+e.getMessage()); });
            }
        });
    }
    void showTextResult(String toolId,File source,String text){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        EditText edit=input("",text.trim().isEmpty()?I18n.t("no_text"):text,false,true);
        edit.setMinLines(10);
        ScrollView scroll=new ScrollView(this); scroll.addView(edit);
        layout.addView(scroll);
        new AlertDialog.Builder(this).setTitle(I18n.t(toolId)).setView(layout)
            .setPositiveButton(I18n.t("copy"),(d,w)->{
                ClipboardManager cm=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
                if(cm!=null) cm.setPrimaryClip(ClipData.newPlainText("text",edit.getText().toString()));
                toast(I18n.t("copied"));
            })
            .setNeutralButton(I18n.t("share"),(d,w)->{
                try {
                    File out=uniqueOutput(baseName(source)+"_text",".txt");
                    FileOutputStream o=new FileOutputStream(out);
                    o.write(edit.getText().toString().getBytes("UTF-8")); o.close();
                    store.addRecent(out); store.addHistory(toolId,source.getName(),out.getAbsolutePath());
                    shareFile(out);
                } catch(Exception e){ toast(I18n.t("error")+": "+e.getMessage()); }
            })
            .setNegativeButton(I18n.t("done"),null).show();
    }
    void ocrOptions(File f){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        layout.addView(tv(I18n.t("ocr_note"),13,muted(),false));
        EditText pageInput=input(I18n.t("ocr_page")+" (1)","1",false,false);
        pageInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        layout.addView(pageInput);
        new AlertDialog.Builder(this).setTitle(I18n.t("ocr")).setView(layout)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                int pageNum=Math.max(1,(int)parseFloat(pageInput.getText().toString(),1));
                ProgressDialog pd=progress(I18n.t("ocr"));
                exec.execute(()->{
                    OcrEngine ocr=new OcrEngine(this);
                    try {
                        File renderFile=f;
                        if(PdfOps.needsPassword(f)){
                            renderFile=new File(getCacheDir(),"ocr_"+System.currentTimeMillis()+".pdf");
                            PdfOps.unlock(f,pw(f),renderFile,PdfOps.NONE);
                        }
                        ParcelFileDescriptor fd=ParcelFileDescriptor.open(renderFile,ParcelFileDescriptor.MODE_READ_ONLY);
                        PdfRenderer renderer=new PdfRenderer(fd);
                        if(pageNum>renderer.getPageCount()) throw new Exception("page out of range");
                        PdfRenderer.Page page=renderer.openPage(pageNum-1);
                        int width=1700;
                        int height=Math.max(1,Math.round(width*(float)page.getHeight()/Math.max(1,page.getWidth())));
                        Bitmap bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
                        bmp.eraseColor(Color.WHITE);
                        page.render(bmp,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        page.close(); renderer.close(); fd.close();
                        String text=ocr.recognize(bmp);
                        bmp.recycle();
                        runOnUiThread(()->{ pd.dismiss(); showTextResult("ocr",f,text); });
                    } catch(Exception e){
                        runOnUiThread(()->{ pd.dismiss(); toast(I18n.t("error")+": "+e.getMessage()); });
                    } finally { ocr.close(); }
                });
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    void metadataOptions(File f){
        ProgressDialog pd=progress(I18n.t("metadata"));
        exec.execute(()->{
            try {
                PdfOps.Meta meta=PdfOps.metadata(f,pw(f));
                runOnUiThread(()->{
                    pd.dismiss();
                    LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
                    EditText title=input(I18n.t("title"),meta.title,false,false);
                    EditText author=input(I18n.t("author"),meta.author,false,false);
                    EditText subject=input(I18n.t("subject"),meta.subject,false,false);
                    EditText keywords=input(I18n.t("keywords"),meta.keywords,false,false);
                    layout.addView(tv(I18n.t("title"),13,muted(),true)); layout.addView(title);
                    layout.addView(tv(I18n.t("author"),13,muted(),true)); layout.addView(author);
                    layout.addView(tv(I18n.t("subject"),13,muted(),true)); layout.addView(subject);
                    layout.addView(tv(I18n.t("keywords"),13,muted(),true)); layout.addView(keywords);
                    layout.addView(tv(I18n.t("creator")+": "+meta.creator+"\n"
                        +I18n.t("producer")+": "+meta.producer+"\n"
                        +I18n.t("created")+": "+formatDate(meta.created)+"\n"
                        +I18n.t("modified")+": "+formatDate(meta.modified)+"\n"
                        +I18n.t("pages")+": "+meta.pages+" • "
                        +Math.round(meta.width)+"×"+Math.round(meta.height)+" pt • "
                        +formatSize(f.length()),13,muted(),false));
                    ScrollView scroll=new ScrollView(this); scroll.addView(layout);
                    new AlertDialog.Builder(this).setTitle(I18n.t("metadata")).setView(scroll)
                        .setPositiveButton(I18n.t("save"),(d,w)->{
                            PdfOps.Meta edited=new PdfOps.Meta();
                            edited.title=title.getText().toString();
                            edited.author=author.getText().toString();
                            edited.subject=subject.getText().toString();
                            edited.keywords=keywords.getText().toString();
                            File out=uniqueOutput(baseName(f)+"_metadata",".pdf");
                            runJob("metadata",f.getName(),p->PdfOps.setMetadata(f,pw(f),edited,out,p));
                        }).setNegativeButton(I18n.t("cancel"),null).show();
                });
            } catch(Exception e){
                runOnUiThread(()->{ pd.dismiss(); toast(I18n.t("error")+": "+e.getMessage()); });
            }
        });
    }
    // ---------- organize ----------
    void organizeOptions(File f){
        ProgressDialog pd=progress(I18n.t("organize"));
        exec.execute(()->{
            try {
                int total=PdfOps.pageCount(f,pw(f));
                List<Integer> order=new ArrayList<>();
                for(int i=0;i<total;i++) order.add(i);
                runOnUiThread(()->{ pd.dismiss(); organizeDialog(f,order); });
            } catch(Exception e){
                runOnUiThread(()->{ pd.dismiss(); toast(I18n.t("error")+": "+e.getMessage()); });
            }
        });
    }
    void organizeDialog(File f,List<Integer> order){
        LinearLayout layout=column(); layout.setPadding(dp(12),dp(8),dp(12),dp(8));
        ScrollView scroll=new ScrollView(this); scroll.addView(layout);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(I18n.t("organize"))
            .setView(scroll)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                if(order.isEmpty()){ toast(I18n.t("error")); return; }
                List<Integer> finalOrder=new ArrayList<>(order);
                File out=uniqueOutput(baseName(f)+"_organized",".pdf");
                runJob("organize",f.getName(),p->PdfOps.organize(f,pw(f),finalOrder,out,p));
            }).setNegativeButton(I18n.t("cancel"),null).create();
        Runnable rebuild=new Runnable(){
            public void run(){
                layout.removeAllViews();
                for(int i=0;i<order.size();i++){
                    final int pos=i;
                    LinearLayout r=row();
                    r.setBackground(round(card(),12)); r.setPadding(dp(8),dp(6),dp(8),dp(6));
                    ImageView thumb=new ImageView(MainActivity.this);
                    thumb.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(58)));
                    thumb.setBackgroundColor(0xFFE2E8F0);
                    r.addView(thumb);
                    loadThumb(f,order.get(i),thumb);
                    TextView label=tv(I18n.t("page")+" "+(order.get(i)+1),15,text(),true);
                    label.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
                    r.addView(label);
                    r.addView(chipBtn("↑",v->{ if(pos>0){ Collections.swap(order,pos,pos-1); run(); } }));
                    r.addView(chipBtn("↓",v->{ if(pos<order.size()-1){ Collections.swap(order,pos,pos+1); run(); } }));
                    r.addView(chipBtn("⧉",v->{ order.add(pos+1,order.get(pos)); run(); }));
                    r.addView(chipBtn("🗑",v->{
                        new AlertDialog.Builder(MainActivity.this).setTitle(I18n.t("confirm_delete"))
                            .setMessage(I18n.t("page")+" "+(order.get(pos)+1))
                            .setPositiveButton(I18n.t("delete"),(dd,ww)->{ order.remove(pos); run(); })
                            .setNegativeButton(I18n.t("cancel"),null).show();
                    }));
                    layout.addView(r);
                }
            }
        };
        rebuild.run();
        dialog.show();
    }
    void loadThumb(File f,int pageIndex,ImageView target){
        exec.execute(()->{
            try {
                File renderFile=f;
                if(PdfOps.needsPassword(f)){
                    renderFile=new File(getCacheDir(),"thumb_"+Math.abs(f.getAbsolutePath().hashCode())+".pdf");
                    if(!renderFile.exists()) PdfOps.unlock(f,pw(f),renderFile,PdfOps.NONE);
                }
                ParcelFileDescriptor fd=ParcelFileDescriptor.open(renderFile,ParcelFileDescriptor.MODE_READ_ONLY);
                PdfRenderer renderer=new PdfRenderer(fd);
                PdfRenderer.Page page=renderer.openPage(pageIndex);
                int width=120;
                int height=Math.max(1,Math.round(width*(float)page.getHeight()/Math.max(1,page.getWidth())));
                Bitmap bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
                bmp.eraseColor(Color.WHITE);
                page.render(bmp,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                page.close(); renderer.close(); fd.close();
                runOnUiThread(()->target.setImageBitmap(bmp));
            } catch(Exception ignored){}
        });
    }
    // ---------- sign ----------
    static class SignPad extends View {
        final Path path=new Path(); final Paint paint=new Paint();
        boolean hasStroke=false;
        SignPad(Context c){
            super(c);
            paint.setColor(0xFF1E3A8A); paint.setStrokeWidth(6f);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND); paint.setAntiAlias(true);
            setBackgroundColor(Color.WHITE);
        }
        @Override protected void onDraw(Canvas canvas){ super.onDraw(canvas); canvas.drawPath(path,paint); }
        @Override public boolean onTouchEvent(MotionEvent e){
            float x=e.getX(),y=e.getY();
            if(e.getAction()==MotionEvent.ACTION_DOWN){ path.moveTo(x,y); hasStroke=true; }
            else if(e.getAction()==MotionEvent.ACTION_MOVE) path.lineTo(x,y);
            invalidate(); return true;
        }
        void clear(){ path.reset(); hasStroke=false; invalidate(); }
        Bitmap toBitmap(){
            Bitmap bmp=Bitmap.createBitmap(Math.max(1,getWidth()),Math.max(1,getHeight()),Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(bmp); canvas.drawColor(Color.WHITE); canvas.drawPath(path,paint);
            return bmp;
        }
    }
    void signOptions(File f){
        LinearLayout layout=column(); layout.setPadding(dp(16),dp(8),dp(16),dp(8));
        layout.addView(tv(I18n.t("sign_note"),13,muted(),false));
        layout.addView(tv(I18n.t("draw_sign"),14,text(),true));
        SignPad pad=new SignPad(this);
        pad.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,dp(170)));
        layout.addView(pad);
        layout.addView(chipBtn(I18n.t("clear"),v->pad.clear()));
        EditText pageInput=input(I18n.t("on_page")+" (1)","1",false,false);
        pageInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText note=input(I18n.t("annotation_text"),"",false,false);
        layout.addView(pageInput); layout.addView(note);
        ScrollView scroll=new ScrollView(this); scroll.addView(layout);
        new AlertDialog.Builder(this).setTitle(I18n.t("sign")).setView(scroll)
            .setPositiveButton(I18n.t("apply"),(d,w)->{
                int pageNum=Math.max(1,(int)parseFloat(pageInput.getText().toString(),1));
                String noteText=note.getText().toString();
                byte[] jpeg=null;
                if(pad.hasStroke){
                    Bitmap bmp=pad.toBitmap();
                    jpeg=AndroidPdf.toJpeg(bmp,92); bmp.recycle();
                }
                if(jpeg==null&&noteText.trim().isEmpty()){ toast(I18n.t("draw_sign")); return; }
                final byte[] signJpeg=jpeg;
                File out=uniqueOutput(baseName(f)+"_signed",".pdf");
                runJob("sign",f.getName(),p->PdfOps.sign(f,pw(f),signJpeg,pageNum,0.58f,0.08f,0.34f,noteText,out,p));
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    // ---------- scanner ----------
    void scanScreen(){
        screen="tools"; buildShell();
        content.removeAllViews();
        content.addView(tv("📷 "+I18n.t("scan"),22,text(),true));
        LinearLayout actions=row();
        actions.addView(chipBtn("📷 "+I18n.t("camera"),v->launchCamera()));
        actions.addView(chipBtn("🖼️ "+I18n.t("gallery"),v->{ pendingTool="scan_gallery"; pick("image/*",true); }));
        content.addView(actions);
        if(scanPages.isEmpty()) content.addView(tv(I18n.t("add_page"),14,muted(),false));
        String[] modeNames={I18n.t("color"),I18n.t("grayscale"),I18n.t("bw"),I18n.t("enhance")};
        for(int i=0;i<scanPages.size();i++){
            final int pos=i;
            LinearLayout c=column();
            c.setBackground(round(card(),14)); c.setPadding(dp(10),dp(8),dp(10),dp(8));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0,dp(4),0,dp(4)); c.setLayoutParams(lp);
            ImageView preview=new ImageView(this);
            preview.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,dp(190)));
            preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
            c.addView(preview);
            exec.execute(()->{
                try {
                    Bitmap bmp=AndroidPdf.decodeFile(scanPages.get(pos),700);
                    Bitmap processed=AndroidPdf.process(bmp,scanModes.get(pos));
                    if(processed!=bmp) bmp.recycle();
                    Bitmap rotated=scanRot.get(pos)==0?processed:AndroidPdf.rotate(processed,scanRot.get(pos));
                    runOnUiThread(()->preview.setImageBitmap(rotated));
                } catch(Exception ignored){}
            });
            c.addView(tv(I18n.t("page")+" "+(i+1)+" • "+modeNames[scanModes.get(i)],14,text(),true));
            LinearLayout controls=row();
            controls.addView(chipBtn(I18n.t("rotate90"),v->{ scanRot.set(pos,(scanRot.get(pos)+90)%360); scanScreen(); }));
            controls.addView(chipBtn(modeNames[(scanModes.get(i)+1)%4],v->{ scanModes.set(pos,(scanModes.get(pos)+1)%4); scanScreen(); }));
            controls.addView(chipBtn("↑",v->{
                if(pos>0){ Collections.swap(scanPages,pos,pos-1); Collections.swap(scanModes,pos,pos-1); Collections.swap(scanRot,pos,pos-1); scanScreen(); }
            }));
            controls.addView(chipBtn("↓",v->{
                if(pos<scanPages.size()-1){ Collections.swap(scanPages,pos,pos+1); Collections.swap(scanModes,pos,pos+1); Collections.swap(scanRot,pos,pos+1); scanScreen(); }
            }));
            controls.addView(chipBtn("🗑",v->{ scanPages.remove(pos); scanModes.remove(pos); scanRot.remove(pos); scanScreen(); }));
            HorizontalScrollView hs=new HorizontalScrollView(this); hs.addView(controls); c.addView(hs);
            content.addView(c);
        }
        if(!scanPages.isEmpty()){
            content.addView(primaryBtn(I18n.t("make_pdf"),v->{
                List<File> pages=new ArrayList<>(scanPages);
                List<Integer> modes=new ArrayList<>(scanModes);
                List<Integer> rots=new ArrayList<>(scanRot);
                File out=uniqueOutput("scan_"+new SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(new Date()),".pdf");
                runJob("scan",out.getName(),p->{
                    List<byte[]> jpegs=new ArrayList<>();
                    for(int i=0;i<pages.size();i++){
                        PdfOps.check(p);
                        Bitmap bmp=AndroidPdf.decodeFile(pages.get(i),2000);
                        Bitmap processed=AndroidPdf.process(bmp,modes.get(i));
                        if(processed!=bmp) bmp.recycle();
                        Bitmap rotated=rots.get(i)==0?processed:AndroidPdf.rotate(processed,rots.get(i));
                        jpegs.add(AndroidPdf.toJpeg(rotated,88));
                        rotated.recycle();
                        if(p!=null)p.on(i+1,pages.size());
                    }
                    PdfOps.Result r=PdfOps.imagesToPdf(jpegs,595f,842f,24f,out,p);
                    runOnUiThread(()->{ scanPages.clear(); scanModes.clear(); scanRot.clear(); });
                    return r;
                });
            }));
        }
    }
    void launchCamera(){
        try {
            File dir=new File(getCacheDir(),"camera"); if(!dir.exists())dir.mkdirs();
            cameraTarget=new File(dir,"scan_"+System.currentTimeMillis()+".jpg");
            Intent intent=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT,ShareProvider.uriFor(cameraTarget));
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(intent,REQ_CAMERA);
        } catch(Exception e){ toast(I18n.t("error")+": "+e.getMessage()); }
    }
}
