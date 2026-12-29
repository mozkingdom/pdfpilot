// create by moz kingdom team
package com.pdfpilot.app;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/** Serves only files inside app storage (outputs/camera) via content:// URIs. */
public class ShareProvider extends ContentProvider {
    public static Uri uriFor(File f){
        return Uri.parse("content://com.pdfpilot.app.shareprovider/"+Uri.encode(f.getAbsolutePath()));
    }
    private File fileFor(Uri uri){
        String path=Uri.decode(uri.getLastPathSegment());
        File f=new File(path);
        try {
            String canon=f.getCanonicalPath();
            File base=getContext().getExternalFilesDir(null);
            String basePath=base!=null?base.getCanonicalPath():"";
            String internal=getContext().getFilesDir().getCanonicalPath();
            String cache=getContext().getCacheDir().getCanonicalPath();
            if (!PathGuard.isWithinAny(canon,basePath,internal,cache))
                return null;
        } catch(Exception e){ return null; }
        return f;
    }
    @Override public boolean onCreate(){ return true; }
    @Override public Cursor query(Uri uri,String[] proj,String sel,String[] args,String sort){
        File f=fileFor(uri);
        MatrixCursor c=new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE});
        if (f!=null) c.addRow(new Object[]{f.getName(),f.length()});
        return c;
    }
    @Override public String getType(Uri uri){
        File f=fileFor(uri);
        if (f==null) return "application/octet-stream";
        String n=f.getName().toLowerCase();
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".jpg")||n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".txt")) return "text/plain";
        return "application/octet-stream";
    }
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode) throws FileNotFoundException {
        File f=fileFor(uri);
        if (f==null || !f.exists()) throw new FileNotFoundException();
        if (mode!=null&&(mode.contains("w")||mode.contains("t"))) throw new FileNotFoundException("read-only");
        return ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public Uri insert(Uri uri,ContentValues v){ return null; }
    @Override public int delete(Uri uri,String s,String[] a){ return 0; }
    @Override public int update(Uri uri,ContentValues v,String s,String[] a){ return 0; }
}
