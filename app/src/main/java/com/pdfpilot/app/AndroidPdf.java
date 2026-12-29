// create by moz kingdom team
package com.pdfpilot.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.media.ExifInterface;

import com.tom_roush.pdfbox.cos.COSName;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.pdmodel.PDResources;
import com.tom_roush.pdfbox.pdmodel.graphics.PDXObject;
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory;
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Android-specific image handling: decode/downsample/EXIF/enhance and
 *  real image-recompression compression via PDFBox-Android Bitmap API. */
public class AndroidPdf {

    public static Bitmap decodeFile(File f,int maxDim) throws IOException {
        BitmapFactory.Options bounds=new BitmapFactory.Options();
        bounds.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(f.getAbsolutePath(),bounds);
        if (bounds.outWidth<=0) throw new IOException("unsupported image");
        int sample=1;
        while (Math.max(bounds.outWidth,bounds.outHeight)/sample>maxDim*2) sample*=2;
        BitmapFactory.Options opt=new BitmapFactory.Options();
        opt.inSampleSize=sample;
        Bitmap bmp=BitmapFactory.decodeFile(f.getAbsolutePath(),opt);
        if (bmp==null) throw new IOException("unsupported image");
        bmp=applyExif(f,bmp);
        if (Math.max(bmp.getWidth(),bmp.getHeight())>maxDim){
            float scale=(float)maxDim/Math.max(bmp.getWidth(),bmp.getHeight());
            Bitmap scaled=Bitmap.createScaledBitmap(bmp,
                    Math.max(1,Math.round(bmp.getWidth()*scale)),
                    Math.max(1,Math.round(bmp.getHeight()*scale)),true);
            if (scaled!=bmp) bmp.recycle();
            bmp=scaled;
        }
        return bmp;
    }
    static Bitmap applyExif(File f,Bitmap bmp){
        try {
            ExifInterface exif=new ExifInterface(f.getAbsolutePath());
            int o=exif.getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL);
            Matrix m=new Matrix();
            switch(o){
                case ExifInterface.ORIENTATION_ROTATE_90: m.postRotate(90); break;
                case ExifInterface.ORIENTATION_ROTATE_180: m.postRotate(180); break;
                case ExifInterface.ORIENTATION_ROTATE_270: m.postRotate(270); break;
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: m.postScale(-1,1); break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL: m.postScale(1,-1); break;
                default: return bmp;
            }
            Bitmap out=Bitmap.createBitmap(bmp,0,0,bmp.getWidth(),bmp.getHeight(),m,true);
            if (out!=bmp) bmp.recycle();
            return out;
        } catch(Exception e){ return bmp; }
    }
    public static byte[] toJpeg(Bitmap bmp,int quality){
        // Flatten transparency on white.
        Bitmap flat=bmp;
        if (bmp.hasAlpha()){
            flat=Bitmap.createBitmap(bmp.getWidth(),bmp.getHeight(),Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(flat); c.drawColor(0xFFFFFFFF); c.drawBitmap(bmp,0,0,null);
        }
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        flat.compress(Bitmap.CompressFormat.JPEG,quality,out);
        if (flat!=bmp) flat.recycle();
        return out.toByteArray();
    }
    /** mode: 0 color, 1 grayscale, 2 black&white, 3 enhance */
    public static Bitmap process(Bitmap src,int mode){
        if (mode==0) return src;
        Bitmap out=Bitmap.createBitmap(src.getWidth(),src.getHeight(),Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(out);
        Paint paint=new Paint();
        if (mode==1){
            ColorMatrix cm=new ColorMatrix(); cm.setSaturation(0);
            paint.setColorFilter(new ColorMatrixColorFilter(cm));
            canvas.drawBitmap(src,0,0,paint);
        } else if (mode==3){
            ColorMatrix cm=new ColorMatrix(new float[]{
                1.25f,0,0,0,-30, 0,1.25f,0,0,-30, 0,0,1.25f,0,-30, 0,0,0,1,0});
            paint.setColorFilter(new ColorMatrixColorFilter(cm));
            canvas.drawBitmap(src,0,0,paint);
        } else { // B&W threshold
            int w=src.getWidth(),h=src.getHeight();
            int[] px=new int[w*h];
            src.getPixels(px,0,w,0,0,w,h);
            for(int i=0;i<px.length;i++){
                int c=px[i];
                int gray=(int)(0.299f*((c>>16)&0xFF)+0.587f*((c>>8)&0xFF)+0.114f*(c&0xFF));
                int v=gray>165?255:0;
                px[i]=0xFF000000|(v<<16)|(v<<8)|v;
            }
            out.setPixels(px,0,w,0,0,w,h);
        }
        return out;
    }
    public static Bitmap rotate(Bitmap src,int degrees){
        Matrix m=new Matrix(); m.postRotate(degrees);
        return Bitmap.createBitmap(src,0,0,src.getWidth(),src.getHeight(),m,true);
    }

    /** Real compression: downsample + JPEG-recompress embedded images,
     *  then structural re-save. Reports honestly if output grows. */
    public static PdfOps.Result compress(File in,String pw,int maxDim,int jpegQuality,
                                         boolean stripMeta,File out,PdfOps.Progress p) throws IOException {
        PDDocument doc=PdfOps.load(in,pw);
        try {
            int pages=doc.getNumberOfPages();
            for (int i=0;i<pages;i++){
                PdfOps.check(p);
                PDPage page=doc.getPage(i);
                PDResources res=page.getResources();
                if (res==null) continue;
                List<COSName> names=new ArrayList<>();
                for (COSName name: res.getXObjectNames()) names.add(name);
                for (COSName name: names){
                    PDXObject xo;
                    try { xo=res.getXObject(name); } catch(Exception e){ continue; }
                    if (!(xo instanceof PDImageXObject)) continue;
                    PDImageXObject img=(PDImageXObject)xo;
                    if (img.getWidth()<=maxDim && img.getHeight()<=maxDim && jpegQuality>=85) continue;
                    Bitmap bmp;
                    try { bmp=img.getImage(); } catch(Exception e){ continue; }
                    if (bmp==null) continue;
                    Bitmap work=bmp;
                    if (Math.max(bmp.getWidth(),bmp.getHeight())>maxDim){
                        float s=(float)maxDim/Math.max(bmp.getWidth(),bmp.getHeight());
                        work=Bitmap.createScaledBitmap(bmp,
                                Math.max(1,Math.round(bmp.getWidth()*s)),
                                Math.max(1,Math.round(bmp.getHeight()*s)),true);
                    }
                    byte[] jpeg=toJpeg(work,jpegQuality);
                    PDImageXObject replacement=JPEGFactory.createFromStream(doc,new ByteArrayInputStream(jpeg));
                    res.put(name,replacement);
                    if (work!=bmp) work.recycle();
                    bmp.recycle();
                }
                if (p!=null) p.on(i+1,pages);
            }
            if (stripMeta){
                com.tom_roush.pdfbox.pdmodel.PDDocumentInformation info=doc.getDocumentInformation();
                info.setTitle(null); info.setAuthor(null); info.setSubject(null);
                info.setKeywords(null); info.setCreator(null); info.setProducer(null);
            }
            return PdfOps.commit(doc,out,pages);
        } catch (IOException e){ try{doc.close();}catch(Exception ignored){} throw e; }
    }
}
