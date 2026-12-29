// create by moz kingdom team
package com.pdfpilot.app;

import com.tom_roush.pdfbox.cos.COSName;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream;
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle;
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission;
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException;
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font;
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory;
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject;
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import com.tom_roush.pdfbox.util.Matrix;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** UI-independent PDF operations. Every output is written to a temp file,
 *  reopened and verified (exists, non-zero, expected page count), then
 *  committed. Originals are never modified. */
public class PdfOps {

    public static class Result {
        public File file; public int pages; public long size;
        Result(File f,int p){ file=f; pages=p; size=f.length(); }
    }
    public interface Progress { boolean cancelled(); void on(int done,int total); }
    public static final Progress NONE = new Progress(){
        public boolean cancelled(){ return false; }
        public void on(int d,int t){}
    };
    public static class Cancelled extends IOException { Cancelled(){ super("cancelled"); } }

    static PDDocument load(File f,String pw) throws IOException {
        if (f==null || !f.exists() || f.length()==0) throw new IOException("missing/empty file");
        return PDDocument.load(f, pw==null?"":pw);
    }
    public static boolean needsPassword(File f){
        try { PDDocument d=load(f,""); d.close(); return false; }
        catch (InvalidPasswordException e){ return true; }
        catch (Exception e){ return false; }
    }
    public static int pageCount(File f,String pw) throws IOException {
        PDDocument d=load(f,pw); try{ return d.getNumberOfPages(); } finally{ d.close(); }
    }
    static Result commit(PDDocument doc, File out, int expectedPages) throws IOException {
        File tmp=new File(out.getParentFile(), out.getName()+".tmp");
        try {
            doc.save(tmp);
        } finally { doc.close(); }
        verify(tmp, expectedPages, "");
        if (out.exists()) out.delete();
        if (!tmp.renameTo(out)) { copy(tmp,out); tmp.delete(); }
        return new Result(out, expectedPages);
    }
    static void copy(File a,File b) throws IOException {
        java.io.InputStream in=new java.io.FileInputStream(a);
        java.io.OutputStream o=new FileOutputStream(b);
        byte[] buf=new byte[65536]; int n;
        while((n=in.read(buf))>0) o.write(buf,0,n);
        in.close(); o.close();
    }
    public static void verify(File f,int expectedPages,String pw) throws IOException {
        if (!f.exists() || f.length()==0) throw new IOException("output missing/empty");
        PDDocument d=load(f,pw);
        try {
            if (expectedPages>0 && d.getNumberOfPages()!=expectedPages)
                throw new IOException("page count mismatch: "+d.getNumberOfPages()+" != "+expectedPages);
        } finally { d.close(); }
    }
    static void check(Progress p) throws IOException { if (p!=null && p.cancelled()) throw new Cancelled(); }

    /** Parse "1-3,5,8-10" (1-based) into 0-based indices. Empty = all. */
    public static List<Integer> parseRanges(String s,int total) throws IOException {
        List<Integer> out=new ArrayList<>();
        if (s==null || s.trim().isEmpty()){ for(int i=0;i<total;i++) out.add(i); return out; }
        for (String part: s.split(",")){
            part=part.trim(); if(part.isEmpty()) continue;
            try {
                if (part.contains("-")){
                    String[] ab=part.split("-");
                    int a=Integer.parseInt(ab[0].trim()), b=Integer.parseInt(ab[1].trim());
                    if (a>b) throw new IOException("reversed page range: "+part);
                    for(int i=a;i<=b;i++) addPage(out,i,total);
                } else addPage(out,Integer.parseInt(part),total);
            } catch (NumberFormatException e){ throw new IOException("bad page range: "+part); }
        }
        if (out.isEmpty()) throw new IOException("no pages selected");
        return out;
    }
    private static void addPage(List<Integer> out,int oneBased,int total) throws IOException {
        if (oneBased<1 || oneBased>total) throw new IOException("page out of range: "+oneBased+" / "+total);
        if (!out.contains(oneBased-1)) out.add(oneBased-1);
    }

    public static Result merge(List<File> inputs,List<String> passwords,File out,Progress p) throws IOException {
        PDDocument doc=new PDDocument(); int total=0;
        try {
            for (int i=0;i<inputs.size();i++){
                check(p);
                PDDocument src=load(inputs.get(i), passwords!=null&&i<passwords.size()?passwords.get(i):"");
                try { for (PDPage page: src.getPages()){ doc.importPage(page); total++; } }
                finally { src.close(); }
                if(p!=null)p.on(i+1,inputs.size());
            }
            if (total==0) throw new IOException("no pages");
            return commit(doc,out,total);
        } catch (IOException e){ try{doc.close();}catch(Exception ignored){} throw e; }
    }

    public static Result extract(File in,String pw,List<Integer> pages,File out,Progress p) throws IOException {
        PDDocument src=load(in,pw); PDDocument doc=new PDDocument();
        try {
            for (int i=0;i<pages.size();i++){ check(p); doc.importPage(src.getPage(pages.get(i))); if(p!=null)p.on(i+1,pages.size()); }
            Result r=commit(doc,out,pages.size()); src.close(); return r;
        } catch (IOException e){ try{doc.close();src.close();}catch(Exception ignored){} throw e; }
    }

    /** Split into one file per selected page; returns outputs. */
    public static List<Result> splitEach(File in,String pw,List<Integer> pages,File outDir,String base,Progress p) throws IOException {
        List<Result> res=new ArrayList<>();
        for (int i=0;i<pages.size();i++){
            check(p);
            File out=new File(outDir, base+"_page"+(pages.get(i)+1)+".pdf"); int k=1; while(out.exists()) out=new File(outDir, base+"_page"+(pages.get(i)+1)+" ("+(++k)+").pdf");
            res.add(extract(in,pw,java.util.Collections.singletonList(pages.get(i)),out,p));
            if(p!=null)p.on(i+1,pages.size());
        }
        return res;
    }

    /** Reorder/duplicate/delete: order = 0-based page indices in final order. */
    public static Result organize(File in,String pw,List<Integer> order,File out,Progress p) throws IOException {
        return extract(in,pw,order,out,p);
    }

    public static Result rotate(File in,String pw,List<Integer> pages,int degrees,File out,Progress p) throws IOException {
        PDDocument doc=load(in,pw);
        try {
            for (int idx: pages){ check(p);
                PDPage page=doc.getPage(idx);
                page.setRotation(((page.getRotation()+degrees)%360+360)%360);
            }
            int n=doc.getNumberOfPages();
            return commit(doc,out,n);
        } catch (IOException e){ try{doc.close();}catch(Exception ignored){} throw e; }
    }

    public static Result watermarkText(File in,String pw,String text,float opacity,float fontSize,
                                       List<Integer> pages,File out,Progress p) throws IOException {
        fontSize=Math.max(8f,Math.min(120f,fontSize)); String safe=safeLatin(text);
        if (safe.trim().isEmpty()) throw new IOException("watermark text has no Latin characters (standard PDF font limit)");
        PDDocument doc=load(in,pw);
        try {
            for (int idx: pages){ check(p);
                PDPage page=doc.getPage(idx);
                PDRectangle box=page.getMediaBox();
                PDPageContentStream cs=new PDPageContentStream(doc,page,PDPageContentStream.AppendMode.APPEND,true,true);
                PDExtendedGraphicsState gs=new PDExtendedGraphicsState();
                gs.setNonStrokingAlphaConstant(Math.max(0.05f,Math.min(1f,opacity)));
                cs.setGraphicsStateParameters(gs);
                cs.setNonStrokingColor(0.45f,0.45f,0.55f);
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD,fontSize);
                float w=PDType1Font.HELVETICA_BOLD.getStringWidth(safe)/1000f*fontSize;
                cs.setTextMatrix(Matrix.getRotateInstance(Math.toRadians(35),
                        box.getWidth()/2f-w/2f, box.getHeight()/2f));
                cs.showText(safe);
                cs.endText(); cs.close();
            }
            int n=doc.getNumberOfPages();
            return commit(doc,out,n);
        } catch (IOException e){ try{doc.close();}catch(Exception ignored){} throw e; }
    }

    public static Result watermarkImage(File in,String pw,byte[] jpeg,float opacity,float scale,
                                        List<Integer> pages,File out,Progress p) throws IOException {
        PDDocument doc=load(in,pw);
        try {
            PDImageXObject img=JPEGFactory.createFromStream(doc,new ByteArrayInputStream(jpeg));
            for (int idx: pages){ check(p);
                PDPage page=doc.getPage(idx); PDRectangle box=page.getMediaBox();
                float w=box.getWidth()*scale, h=w*img.getHeight()/Math.max(1,img.getWidth());
                PDPageContentStream cs=new PDPageContentStream(doc,page,PDPageContentStream.AppendMode.APPEND,true,true);
                PDExtendedGraphicsState gs=new PDExtendedGraphicsState();
                gs.setNonStrokingAlphaConstant(Math.max(0.05f,Math.min(1f,opacity)));
                cs.setGraphicsStateParameters(gs);
                cs.drawImage(img,(box.getWidth()-w)/2f,(box.getHeight()-h)/2f,w,h);
                cs.close();
            }
            int n=doc.getNumberOfPages();
            return commit(doc,out,n);
        } catch (IOException e){ try{doc.close();}catch(Exception ignored){} throw e; }
    }

    public static Result pageNumbers(File in,String pw,int start,boolean skipFirst,
                                     String prefix,String suffix,float fontSize,File out,Progress p) throws IOException {
        PDDocument doc=load(in,pw);
        try {
            int n=doc.getNumberOfPages();
            for (int i=0;i<n;i++){ check(p);
                if (skipFirst && i==0) continue;
                PDPage page=doc.getPage(i); PDRectangle box=page.getMediaBox();
                String label=safeLatin((prefix==null?"":prefix)+(start+i-(skipFirst?1:0))+(suffix==null?"":suffix));
                PDPageContentStream cs=new PDPageContentStream(doc,page,PDPageContentStream.AppendMode.APPEND,true,true);
                cs.setNonStrokingColor(0.2f,0.2f,0.25f);
                cs.beginText(); cs.setFont(PDType1Font.HELVETICA,fontSize);
                float w=PDType1Font.HELVETICA.getStringWidth(label)/1000f*fontSize;
                cs.newLineAtOffset((box.getWidth()-w)/2f, 28f);
                cs.showText(label); cs.endText(); cs.close();
            }
            return commit(doc,out,n);
        } catch (IOException e){ try{doc.close();}catch(Exception ignored){} throw e; }
    }

    /** Visual signature image + optional text annotation on one page (1-based). */
    public static Result sign(File in,String pw,byte[] jpeg,int pageOneBased,
                              float xFrac,float yFrac,float wFrac,String note,File out,Progress p) throws IOException {
        PDDocument doc=load(in,pw);
        try {
            int n=doc.getNumberOfPages();
            if (pageOneBased<1||pageOneBased>n) throw new IOException("page out of range");
            PDPage page=doc.getPage(pageOneBased-1); PDRectangle box=page.getMediaBox();
            PDPageContentStream cs=new PDPageContentStream(doc,page,PDPageContentStream.AppendMode.APPEND,true,true);
            if (jpeg!=null && jpeg.length>0){
                PDImageXObject img=JPEGFactory.createFromStream(doc,new ByteArrayInputStream(jpeg));
                float w=box.getWidth()*wFrac, h=w*img.getHeight()/Math.max(1,img.getWidth());
                cs.drawImage(img, box.getWidth()*xFrac, box.getHeight()*yFrac, w, h);
            }
            String safe=safeLatin(note==null?"":note);
            if (!safe.trim().isEmpty()){
                cs.setNonStrokingColor(0.1f,0.1f,0.4f);
                cs.beginText(); cs.setFont(PDType1Font.HELVETICA,11f);
                cs.newLineAtOffset(box.getWidth()*xFrac, Math.max(20f,box.getHeight()*yFrac-16f));
                cs.showText(safe); cs.endText();
            }
            cs.close();
            return commit(doc,out,n);
        } catch (IOException e){ try{doc.close();}catch(Exception ignored){} throw e; }
    }

    public static Result protect(File in,String pw,String newPassword,int keyLength,File out,Progress p) throws IOException {
        if (newPassword==null||newPassword.isEmpty()) throw new IOException("empty password");
        PDDocument doc=load(in,pw);
        int n=doc.getNumberOfPages();
        AccessPermission ap=new AccessPermission();
        StandardProtectionPolicy policy=new StandardProtectionPolicy(newPassword,newPassword,ap);
        policy.setEncryptionKeyLength(keyLength==256?256:128);
        policy.setPreferAES(true);
        doc.protect(policy);
        File tmp=new File(out.getParentFile(), out.getName()+".tmp");
        try { doc.save(tmp); } finally { doc.close(); }
        // verify: opens with password, fails without
        verify(tmp,n,newPassword);
        boolean failsWithout=false;
        try { PDDocument d=load(tmp,""); d.close(); }
        catch (InvalidPasswordException e){ failsWithout=true; }
        if (!failsWithout){ tmp.delete(); throw new IOException("protection verification failed"); }
        if (out.exists()) out.delete();
        if (!tmp.renameTo(out)){ copy(tmp,out); tmp.delete(); }
        return new Result(out,n);
    }

    public static Result unlock(File in,String password,File out,Progress p) throws IOException {
        PDDocument doc=load(in,password); // throws InvalidPasswordException if wrong
        int n=doc.getNumberOfPages();
        doc.setAllSecurityToBeRemoved(true);
        return commit(doc,out,n);
    }

    public static String extractText(File in,String pw,int fromPage,int toPage) throws IOException {
        PDDocument doc=load(in,pw);
        try {
            PDFTextStripper stripper=new PDFTextStripper();
            stripper.setSortByPosition(true);
            if (fromPage>0) stripper.setStartPage(fromPage);
            if (toPage>0) stripper.setEndPage(toPage);
            String text=stripper.getText(doc);
            return text==null?"":text;
        } finally { doc.close(); }
    }

    public static int findText(File in,String pw,String query) throws IOException {
        PDDocument doc=load(in,pw);
        try { String q=query.toLowerCase();
            for(int i=0;i<doc.getNumberOfPages();i++){
                PDFTextStripper st=new PDFTextStripper(); st.setSortByPosition(true);
                st.setStartPage(i+1); st.setEndPage(i+1);
                if(st.getText(doc).toLowerCase().contains(q)) return i;
            } return -1;
        } finally { doc.close(); }
    }
    public static class Meta {
        public String title="",author="",subject="",keywords="",creator="",producer="";
        public long created=0,modified=0; public int pages=0; public float width=0,height=0;
    }
    public static Meta metadata(File in,String pw) throws IOException {
        PDDocument doc=load(in,pw);
        try {
            Meta m=new Meta(); PDDocumentInformation info=doc.getDocumentInformation();
            m.title=nz(info.getTitle()); m.author=nz(info.getAuthor());
            m.subject=nz(info.getSubject()); m.keywords=nz(info.getKeywords());
            m.creator=nz(info.getCreator()); m.producer=nz(info.getProducer());
            if (info.getCreationDate()!=null) m.created=info.getCreationDate().getTimeInMillis();
            if (info.getModificationDate()!=null) m.modified=info.getModificationDate().getTimeInMillis();
            m.pages=doc.getNumberOfPages();
            if (m.pages>0){ PDRectangle b=doc.getPage(0).getMediaBox(); m.width=b.getWidth(); m.height=b.getHeight(); }
            return m;
        } finally { doc.close(); }
    }
    public static Result setMetadata(File in,String pw,Meta m,File out,Progress p) throws IOException {
        PDDocument doc=load(in,pw);
        try {
            PDDocumentInformation info=doc.getDocumentInformation();
            info.setTitle(m.title); info.setAuthor(m.author);
            info.setSubject(m.subject); info.setKeywords(m.keywords);
            Calendar now=Calendar.getInstance(); info.setModificationDate(now);
            int n=doc.getNumberOfPages();
            Result r=commit(doc,out,n);
            Meta check=metadata(out,"");
            if (!nz(check.title).equals(nz(m.title))) throw new IOException("metadata verify failed");
            return r;
        } catch (IOException e){ try{doc.close();}catch(Exception ignored){} throw e; }
    }

    /** Images (JPEG bytes) to PDF. pageW/H in points; margin points; fit inside. */
    public static Result imagesToPdf(List<byte[]> jpegs,float pageW,float pageH,float margin,
                                     File out,Progress p) throws IOException {
        if (jpegs.isEmpty()) throw new IOException("no images");
        PDDocument doc=new PDDocument();
        try {
            for (int i=0;i<jpegs.size();i++){ check(p);
                PDImageXObject img=JPEGFactory.createFromStream(doc,new ByteArrayInputStream(jpegs.get(i)));
                float iw=img.getWidth(), ih=img.getHeight();
                float pw=pageW>0?pageW:iw*72f/150f, ph=pageH>0?pageH:ih*72f/150f;
                PDPage page=new PDPage(new PDRectangle(pw,ph));
                doc.addPage(page);
                float availW=pw-2*margin, availH=ph-2*margin;
                float scale=Math.min(availW/iw, availH/ih);
                float w=iw*scale, h=ih*scale;
                PDPageContentStream cs=new PDPageContentStream(doc,page);
                cs.drawImage(img,(pw-w)/2f,(ph-h)/2f,w,h);
                cs.close();
                if(p!=null)p.on(i+1,jpegs.size());
            }
            return commit(doc,out,jpegs.size());
        } catch (IOException e){ try{doc.close();}catch(Exception ignored){} throw e; }
    }

    public static Result textToPdf(String text,float pageW,float pageH,float margin,float fontSize,
                                   File out,Progress p) throws IOException {
        String safe=safeLatin(text==null?"":text);
        if (safe.trim().isEmpty())
            throw new IOException("No Latin text to write (standard PDF font cannot shape Persian; see Help).");
        PDDocument doc=new PDDocument();
        try {
            PDType1Font font=PDType1Font.HELVETICA;
            float leading=fontSize*1.45f;
            float maxW=pageW-2*margin;
            List<String> lines=new ArrayList<>();
            for (String para: safe.split("\n",-1)){
                StringBuilder line=new StringBuilder();
                for (String word0: para.split(" ")){
                    String word=word0;
                    while (font.getStringWidth(word)/1000f*fontSize>maxW && word.length()>1){
                        int cut=word.length()-1;
                        while(cut>1 && font.getStringWidth(word.substring(0,cut))/1000f*fontSize>maxW) cut--;
                        if(line.length()>0){ lines.add(line.toString()); line=new StringBuilder(); }
                        lines.add(word.substring(0,cut)); word=word.substring(cut);
                    }
                    String trial=line.length()==0?word:line+" "+word;
                    if (font.getStringWidth(trial)/1000f*fontSize>maxW && line.length()>0){
                        lines.add(line.toString()); line=new StringBuilder(word);
                    } else line=new StringBuilder(trial);
                }
                lines.add(line.toString());
            }
            int perPage=Math.max(1,(int)((pageH-2*margin)/leading));
            int pages=0;
            for (int start=0;start<lines.size();start+=perPage){
                check(p);
                PDPage page=new PDPage(new PDRectangle(pageW,pageH));
                doc.addPage(page); pages++;
                PDPageContentStream cs=new PDPageContentStream(doc,page);
                cs.beginText(); cs.setFont(font,fontSize); cs.setLeading(leading);
                cs.newLineAtOffset(margin,pageH-margin-fontSize);
                for (int i=start;i<Math.min(lines.size(),start+perPage);i++){
                    cs.showText(lines.get(i)); cs.newLine();
                }
                cs.endText(); cs.close();
            }
            return commit(doc,out,pages);
        } catch (IOException e){ try{doc.close();}catch(Exception ignored){} throw e; }
    }

    /** Structural compression: re-save (streams recompressed by writer),
     *  optionally strip metadata. Image recompression is Android-side. */
    public static Result compressStructural(File in,String pw,boolean stripMeta,File out,Progress p) throws IOException {
        PDDocument doc=load(in,pw);
        try {
            if (stripMeta){
                PDDocumentInformation info=doc.getDocumentInformation();
                info.setTitle(null); info.setAuthor(null); info.setSubject(null);
                info.setKeywords(null); info.setCreator(null); info.setProducer(null);
            }
            int n=doc.getNumberOfPages();
            return commit(doc,out,n);
        } catch (IOException e){ try{doc.close();}catch(Exception ignored){} throw e; }
    }

    static String nz(String s){ return s==null?"":s; }
    /** Standard Type1 fonts support WinAnsi only; keep printable Latin. */
    public static String safeLatin(String s){
        if (s==null) return "";
        StringBuilder b=new StringBuilder();
        for (char c: s.toCharArray()){
            if (c=='\n'||c=='\t') b.append(c=='\t'?' ':c);
            else if (c>=32 && c<127) b.append(c);
            else if (c>=160 && c<=255) b.append(c);
        }
        return b.toString();
    }
}
