// create by moz kingdom team
package com.pdfpilot.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.pdf.PdfRenderer;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.print.PageRange;
import android.print.PrintJob;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

/** Lazy PDF viewer: one page rendered at a time, thumbnail strip with
 *  bounded cache, pinch zoom, text search, bookmark, share, print. */
public class ViewerActivity extends Activity {
    private File file; private String password="";
    private PdfRenderer renderer; private ParcelFileDescriptor fd;
    private int page=0, rotation=0;
    private ImageView image; private TextView counter; private LinearLayout thumbs;
    private final Map<Integer,Bitmap> thumbCache=new HashMap<>(); private final Object renderLock=new Object(); private final java.util.concurrent.ExecutorService renderExec=java.util.concurrent.Executors.newSingleThreadExecutor();
    private float scale=1f; private Matrix matrix=new Matrix();
    private ScaleGestureDetector scaler;
    private boolean fullscreen=false;
    private Store store;

    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        store=new Store(this);
        I18n.fa="fa".equals(store.get("lang","en"));
        String path=getIntent().getStringExtra("path");
        password=getIntent().getStringExtra("password");
        if (password==null) password="";
        file=new File(path==null?"":path);
        if (saved!=null) page=saved.getInt("page",0);
        buildUi();
        openRenderer();
    }
    @Override protected void onSaveInstanceState(Bundle out){ super.onSaveInstanceState(out); out.putInt("page",page); }

    private int dp(int v){ return Math.round(v*getResources().getDisplayMetrics().density); }
    private Button btn(String text,View.OnClickListener l){
        Button b=new Button(this); b.setText(text); b.setAllCaps(false);
        b.setTextSize(13); b.setOnClickListener(l);
        b.setMinWidth(dp(44)); b.setMinHeight(dp(44));
        return b;
    }
    private void buildUi(){
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF111827);
        LinearLayout bar=new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(4),dp(4),dp(4),dp(4));
        bar.addView(btn("‹",v->{ if(page>0){page--; showPage();} }));
        counter=new TextView(this); counter.setTextColor(Color.WHITE); counter.setTextSize(14);
        counter.setPadding(dp(8),0,dp(8),0);
        bar.addView(counter);
        bar.addView(btn("›",v->{ if(renderer!=null&&page<renderer.getPageCount()-1){page++; showPage();} }));
        bar.addView(btn("⟳",v->{ rotation=(rotation+90)%360; showPage(); }));
        bar.addView(btn("🔍",v->searchDialog()));
        bar.addView(btn("🔖",v->{ store.setBookmark(file.getAbsolutePath(),page);
            Toast.makeText(this,I18n.fmt("bookmarked",page+1),Toast.LENGTH_SHORT).show(); }));
        bar.addView(btn("⛶",v->toggleFullscreen()));
        bar.addView(btn(I18n.t("share"),v->share()));
        bar.addView(btn(I18n.t("print"),v->print()));
        HorizontalScrollView barScroll=new HorizontalScrollView(this);
        barScroll.addView(bar); root.addView(barScroll);

        image=new ImageView(this);
        image.setScaleType(ImageView.ScaleType.MATRIX);
        image.setBackgroundColor(0xFF374151);
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,0,1f);
        root.addView(image,ip);
        scaler=new ScaleGestureDetector(this,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(ScaleGestureDetector d){
                scale=Math.max(0.5f,Math.min(5f,scale*d.getScaleFactor()));
                applyMatrix(); return true;
            }
        });
        image.setOnTouchListener((v,event)->{
            scaler.onTouchEvent(event);
            if (event.getAction()==MotionEvent.ACTION_UP && scale<=1.01f){
                float x=event.getX();
                if (x<v.getWidth()*0.25f && page>0){ page--; showPage(); }
                else if (x>v.getWidth()*0.75f && renderer!=null && page<renderer.getPageCount()-1){ page++; showPage(); }
            }
            return true;
        });
        thumbs=new LinearLayout(this);
        thumbs.setOrientation(LinearLayout.HORIZONTAL);
        HorizontalScrollView thumbScroll=new HorizontalScrollView(this);
        thumbScroll.addView(thumbs);
        root.addView(thumbScroll);
        setContentView(root);
    }
    private void applyMatrix(){
        if (image.getDrawable()==null) return;
        int vw=image.getWidth(), vh=image.getHeight();
        int iw=image.getDrawable().getIntrinsicWidth(), ih=image.getDrawable().getIntrinsicHeight();
        if (vw==0||iw==0) return;
        float fit=Math.min((float)vw/iw,(float)vh/ih);
        float s=fit*scale;
        matrix.reset();
        matrix.postScale(s,s);
        matrix.postTranslate((vw-iw*s)/2f,(vh-ih*s)/2f);
        image.setImageMatrix(matrix);
    }
    private File decryptedCopy(){
        // PdfRenderer cannot open encrypted PDFs; decrypt to cache with password.
        try {
            File out=new File(getCacheDir(),"view_"+Math.abs(file.getAbsolutePath().hashCode())+".pdf");
            PdfOps.unlock(file,password,out,PdfOps.NONE);
            return out;
        } catch(Exception e){ return null; }
    }
    private void openRenderer(){
        new Thread(()->{
            File toOpen=file;
            if (PdfOps.needsPassword(file)){
                toOpen=decryptedCopy();
                if (toOpen==null){
                    runOnUiThread(()->{ Toast.makeText(this,I18n.t("wrong_password"),Toast.LENGTH_LONG).show(); finish(); });
                    return;
                }
            }
            try {
                fd=ParcelFileDescriptor.open(toOpen,ParcelFileDescriptor.MODE_READ_ONLY);
                renderer=new PdfRenderer(fd);
                int bm=store.bookmark(file.getAbsolutePath());
                if (page==0 && bm>0 && bm<renderer.getPageCount()) page=bm;
                runOnUiThread(()->{ buildThumbs(); showPage(); });
            } catch(Exception e){
                runOnUiThread(()->{ Toast.makeText(this,I18n.t("invalid_pdf"),Toast.LENGTH_LONG).show(); finish(); });
            }
        }).start();
    }
    private Bitmap renderPage(int index,int width){ synchronized(renderLock){
        PdfRenderer.Page p=renderer.openPage(index);
        try {
            float ratio=(float)p.getHeight()/Math.max(1,p.getWidth());
            int height=Math.max(1,Math.round(width*ratio));
            Bitmap bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
            bmp.eraseColor(Color.WHITE);
            p.render(bmp,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            if (rotation!=0){
                Matrix m=new Matrix(); m.postRotate(rotation);
                Bitmap rot=Bitmap.createBitmap(bmp,0,0,bmp.getWidth(),bmp.getHeight(),m,true);
                if (rot!=bmp) bmp.recycle();
                return rot;
            }
            return bmp;
        } finally { p.close(); }
    } }
    private void showPage(){
        if (renderer==null) return;
        scale=1f;
        counter.setText((page+1)+" / "+renderer.getPageCount());
        int width=Math.min(1600,Math.max(720,getResources().getDisplayMetrics().widthPixels));
        renderExec.execute(()->{
            try {
                Bitmap bmp=renderPage(page,width);
                runOnUiThread(()->{ image.setImageBitmap(bmp); image.post(this::applyMatrix); });
            } catch(Exception e){
                runOnUiThread(()->Toast.makeText(this,I18n.t("error")+": "+e.getMessage(),Toast.LENGTH_LONG).show());
            }
        });
    }
    private void buildThumbs(){
        thumbs.removeAllViews();
        int count=Math.min(renderer.getPageCount(),200);
        for(int i=0;i<count;i++){
            final int index=i;
            ImageView iv=new ImageView(this);
            iv.setLayoutParams(new LinearLayout.LayoutParams(dp(56),dp(76)));
            iv.setPadding(dp(3),dp(3),dp(3),dp(3));
            iv.setBackgroundColor(0xFF1F2937);
            iv.setOnClickListener(v->{ page=index; showPage(); });
            thumbs.addView(iv);
            renderExec.execute(()->{
                try {
                    Bitmap bmp;
                    synchronized(thumbCache){
                        bmp=thumbCache.get(index);
                        if (bmp==null){
                            if (thumbCache.size()>40) thumbCache.clear();
                            bmp=renderPage(index,140);
                            thumbCache.put(index,bmp);
                        }
                    }
                    Bitmap shown=bmp;
                    runOnUiThread(()->iv.setImageBitmap(shown));
                } catch(Exception ignored){}
            });
        }
    }
    private void searchDialog(){
        EditText input=new EditText(this);
        input.setHint(I18n.t("search"));
        new AlertDialog.Builder(this).setTitle(I18n.t("search")).setView(input)
            .setPositiveButton(I18n.t("search"),(d,w)->{
                String query=input.getText().toString().trim();
                if (query.isEmpty()) return;
                Toast.makeText(this,I18n.t("working"),Toast.LENGTH_SHORT).show();
                new Thread(()->{
                    try {
                        int found=PdfOps.findText(file,password,query);
                        if(found>=0){ runOnUiThread(()->{page=found;showPage();}); return; }
                        runOnUiThread(()->Toast.makeText(this,I18n.t("not_found"),Toast.LENGTH_LONG).show());
                    } catch(Exception e){
                        runOnUiThread(()->Toast.makeText(this,I18n.t("error")+": "+e.getMessage(),Toast.LENGTH_LONG).show());
                    }
                }).start();
            }).setNegativeButton(I18n.t("cancel"),null).show();
    }
    private void toggleFullscreen(){
        fullscreen=!fullscreen;
        if (fullscreen){
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        }
    }
    private void share(){
        Intent intent=new Intent(Intent.ACTION_SEND);
        intent.setType("application/pdf");
        intent.putExtra(Intent.EXTRA_STREAM,ShareProvider.uriFor(file));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(intent,I18n.t("share")));
    }
    private void print(){
        PrintManager pm=(PrintManager)getSystemService(Context.PRINT_SERVICE);
        if (pm==null) return;
        PrintDocumentAdapter adapter=new PrintDocumentAdapter(){
            @Override public void onLayout(PrintAttributes oldA,PrintAttributes newA,
                    android.os.CancellationSignal signal,LayoutResultCallback cb,Bundle extras){
                PrintDocumentInfo info=new PrintDocumentInfo.Builder(file.getName())
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(renderer!=null?renderer.getPageCount():PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build();
                cb.onLayoutFinished(info,true);
            }
            @Override public void onWrite(PageRange[] ranges,ParcelFileDescriptor dest,
                    android.os.CancellationSignal signal,WriteResultCallback cb){
                try {
                    File printFile=PdfOps.needsPassword(file)?decryptedCopy():file; if(printFile==null){cb.onWriteFailed(I18n.t("wrong_password"));return;} FileInputStream in=new FileInputStream(printFile);
                    OutputStream out=new ParcelFileDescriptor.AutoCloseOutputStream(dest);
                    byte[] buf=new byte[65536]; int n;
                    while((n=in.read(buf))>0) out.write(buf,0,n);
                    in.close(); out.close();
                    cb.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES});
                } catch(Exception e){ cb.onWriteFailed(e.getMessage()); }
            }
        };
        pm.print(file.getName(),adapter,new PrintAttributes.Builder().build());
    }
    @Override protected void onDestroy(){
        super.onDestroy();
        renderExec.shutdownNow(); try { if (renderer!=null) renderer.close(); } catch(Exception ignored){}
        try { if (fd!=null) fd.close(); } catch(Exception ignored){}
    }
}
