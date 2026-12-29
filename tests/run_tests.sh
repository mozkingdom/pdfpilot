#!/usr/bin/env bash
set -e
export JAVA_HOME=~/workspace/jazvebar-android/toolchain/jdk
export PATH="$JAVA_HOME/bin:$PATH"
ROOT=~/workspace/pdfpilot-android
WORK=/tmp/pdfpilot-tests
rm -rf "$WORK"; mkdir -p "$WORK/src/com/pdfpilot/app" "$WORK/classes" "$WORK/out"
# same PdfOps logic, desktop PDFBox package names
cp "$ROOT/app/src/main/java/com/pdfpilot/app/PdfOps.java" "$WORK/src/com/pdfpilot/app/PdfOps.java"
mkdir -p "$WORK/deps" && (cd "$WORK/deps" && unzip -oq "$ROOT/app/libs/pdfbox-android.aar" classes.jar "assets/*" && mv classes.jar pdfbox.jar)
cp "$ROOT/tests/TestMain.java" "$WORK/src/com/pdfpilot/app/"
python3 -c "
from PIL import Image
im=Image.new('RGB',(400,300),(37,99,235))
im.save('$WORK/fixture.jpg',quality=90)
print('fixture ok')"
CP="$WORK/deps/pdfbox.jar:$ROOT/app/libs/bcprov-jdk15to18.jar"
mkdir -p "$WORK/src/android/util" "$WORK/src/android/graphics"
cat > "$WORK/src/android/util/Log.java" <<'JAVA'
package android.util;
public class Log{public static int d(String t,String m){return 0;}public static int e(String t,String m){return 0;}public static int e(String t,String m,Throwable x){return 0;}public static int w(String t,String m){return 0;}public static int w(String t,String m,Throwable x){return 0;}public static int d(String t,String m,Throwable x){return 0;}public static int i(String t,String m,Throwable x){return 0;}public static int i(String t,String m){return 0;}public static int v(String t,String m){return 0;}}
JAVA
cat > "$WORK/src/android/graphics/BitmapFactory.java" <<'JAVA'
package android.graphics;
import java.io.*;
public class BitmapFactory{
 public static class Options{public boolean inJustDecodeBounds;public int outWidth,outHeight;public String outMimeType;}
 public static Bitmap decodeStream(InputStream in,Rect r,Options o){try{byte[]b=in.readAllBytes();javax.imageio.ImageIO.read(new ByteArrayInputStream(b));java.awt.image.BufferedImage im=javax.imageio.ImageIO.read(new ByteArrayInputStream(b));if(o!=null&&im!=null){o.outWidth=im.getWidth();o.outHeight=im.getHeight();o.outMimeType="image/jpeg";}}catch(Exception e){}return null;}
 public static Bitmap decodeByteArray(byte[]d,int off,int len,Options o){return decodeStream(new ByteArrayInputStream(d,off,len),null,o);}
}
JAVA
cat > "$WORK/src/android/graphics/Bitmap.java" <<'JAVA'
package android.graphics;
public class Bitmap{}
JAVA
cat > "$WORK/src/android/graphics/Rect.java" <<'JAVA'
package android.graphics;
public class Rect{}
JAVA
cat > "$WORK/src/android/graphics/Path.java" <<'JAVA'
package android.graphics;
public class Path{public Path(){}public Path(Path p){}public void op(Path a,Path b,Op o){}public enum Op{DIFFERENCE,INTERSECT,UNION,XOR,REVERSE_DIFFERENCE}public void moveTo(float x,float y){}public void lineTo(float x,float y){}public void close(){}public void reset(){}public void addRect(float a,float b,float c,float d,Direction dir){}public enum Direction{CW,CCW}}
JAVA
cat > "$WORK/src/android/graphics/PointF.java" <<'JAVA'
package android.graphics;
public class PointF{public float x,y;public PointF(){}public PointF(float x,float y){this.x=x;this.y=y;}}
JAVA
cat > "$WORK/src/android/graphics/Matrix.java" <<'JAVA'
package android.graphics;
public class Matrix{public boolean invert(Matrix m){return true;}public void mapPoints(float[]p){}public void setValues(float[]v){}public void getValues(float[]v){v[0]=1;v[4]=1;v[8]=1;}}
JAVA
javac -encoding UTF-8 -cp "$CP" -d "$WORK/classes" "$WORK/src/com/pdfpilot/app/PdfOps.java" "$WORK/src/com/pdfpilot/app/TestMain.java" "$WORK/src/android/util/Log.java" "$WORK/src/android/graphics/BitmapFactory.java" "$WORK/src/android/graphics/Bitmap.java" "$WORK/src/android/graphics/Rect.java" "$WORK/src/android/graphics/Path.java" "$WORK/src/android/graphics/PointF.java" "$WORK/src/android/graphics/Matrix.java"
java -cp "$WORK/classes:$WORK/deps/assets:$CP:$HOME/workspace/jazvebar-android/toolchain/android-sdk/platforms/android-35/android.jar" com.pdfpilot.app.TestMain "$WORK/out" "$WORK/fixture.jpg"
cp "$ROOT/app/src/main/java/com/pdfpilot/app/PathGuard.java" "$ROOT/app/src/main/java/com/pdfpilot/app/FormatUtil.java" "$ROOT/app/src/main/java/com/pdfpilot/app/I18n.java" "$ROOT/app/src/main/java/com/pdfpilot/app/ToolCatalog.java" "$WORK/src/com/pdfpilot/app/"
cat > "$WORK/src/com/pdfpilot/app/ExtraTest.java" <<'JAVA'
package com.pdfpilot.app;
public class ExtraTest{static int p=0,f=0;static void c(String n,boolean b){if(b){p++;System.out.println("PASS "+n);}else{f++;System.out.println("FAIL "+n);}}
public static void main(String[]a){
 c("path inside",PathGuard.isWithin("/data/app/files/x.pdf","/data/app/files"));
 c("path equal",PathGuard.isWithin("/data/app/files","/data/app/files"));
 c("sibling prefix rejected",!PathGuard.isWithin("/data/app/files_evil/x.pdf","/data/app/files"));
 c("parent rejected",!PathGuard.isWithin("/data/app","/data/app/files"));
 c("empty base rejected",!PathGuard.isWithin("/data/app/files/x.pdf",""));
 c("traversal canon rejected",!PathGuard.isWithin("/etc/passwd","/data/app/files"));
 I18n.fa=true;
 c("about fa text",I18n.t("support_email").contains("نظرها و انتقادها")&&I18n.t("support_email").contains("Mozkingdom@gmail.com"));
 c("dev team fa",I18n.t("dev_team").contains("Moz Kingdom"));
 c("tools fa",I18n.t("tools").equals("ابزارها"));
 c("rtl fa",I18n.isRtl());
 I18n.fa=false;c("ltr en",!I18n.isRtl()&&I18n.t("tools").equals("Tools"));
 c("catalog 16 tools",ToolCatalog.TOOLS.length==16);
 java.util.Set<Integer> cols=new java.util.HashSet<>(); for(ToolCatalog.Tool t:ToolCatalog.TOOLS)cols.add(t.color);
 c("distinct icon colors",cols.size()==16);
 I18n.fa=true;c("merge fa spacing",I18n.t("merge").equals("ادغام فایل‌های PDF"));I18n.fa=false;
 boolean allDesc=true;for(ToolCatalog.Tool t:ToolCatalog.TOOLS){if(I18n.t(t.id+"_d").equals(t.id+"_d")||t.icon.isEmpty())allDesc=false;}
 c("all tools icon+desc",allDesc);
 c("formatSize",FormatUtil.formatSize(2048).contains("KB"));
 c("sanitize",FormatUtil.sanitize("a/b:c").equals("a_b_c"));
 System.out.println("EXTRA: "+p+" pass, "+f+" fail");if(f>0)System.exit(1);}}
JAVA
javac -encoding UTF-8 -d "$WORK/classes" "$WORK/src/com/pdfpilot/app/PathGuard.java" "$WORK/src/com/pdfpilot/app/FormatUtil.java" "$WORK/src/com/pdfpilot/app/I18n.java" "$WORK/src/com/pdfpilot/app/ToolCatalog.java" "$WORK/src/com/pdfpilot/app/ExtraTest.java"
java -cp "$WORK/classes" com.pdfpilot.app.ExtraTest
