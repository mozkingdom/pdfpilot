// create by moz kingdom team
package com.pdfpilot.app;

import android.content.Context;
import android.graphics.Bitmap;

import com.googlecode.tesseract.android.TessBaseAPI;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Offline Persian+English OCR (Tesseract 5, tessdata_fast fas+eng). */
public class OcrEngine {
    private final Context context;
    private TessBaseAPI api;
    public OcrEngine(Context c){ context=c.getApplicationContext(); }

    private File ensureTessdata() throws IOException {
        File base=new File(context.getFilesDir(),"ocr");
        File dir=new File(base,"tessdata");
        if(!dir.exists()) dir.mkdirs();
        for(String lang:new String[]{"fas","eng"}){
            File target=new File(dir,lang+".traineddata");
            if(target.exists()&&target.length()>10000) continue;
            InputStream in=context.getAssets().open("tessdata/"+lang+".traineddata");
            FileOutputStream out=new FileOutputStream(target);
            byte[] buf=new byte[65536]; int n;
            while((n=in.read(buf))>0) out.write(buf,0,n);
            in.close(); out.close();
        }
        return base;
    }
    public synchronized String recognize(Bitmap bitmap) throws IOException {
        if(api==null){
            File base=ensureTessdata();
            api=new TessBaseAPI();
            if(!api.init(base.getAbsolutePath(),"fas+eng")){
                api.recycle(); api=null;
                throw new IOException("OCR engine failed to start");
            }
            api.setPageSegMode(3);
            api.setVariable("preserve_interword_spaces","1");
        }
        try {
            api.setImage(bitmap);
            String text=api.getUTF8Text();
            return text==null?"":text.trim();
        } finally { api.clear(); }
    }
    public synchronized void close(){
        if(api!=null){ api.recycle(); api=null; }
    }
}
