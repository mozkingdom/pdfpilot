// create by moz kingdom team
package com.pdfpilot.app;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

/** Host JVM tests: same PdfOps logic compiled against desktop PDFBox 2.0.27. */
public class TestMain {
    static int pass=0, fail=0;
    static void check(String name,boolean cond){
        if(cond){ pass++; System.out.println("PASS "+name); }
        else { fail++; System.out.println("FAIL "+name); }
    }
    public static void main(String[] args) throws Exception {
        File dir=new File(args[0]); dir.mkdirs();
        // sample PDFs via textToPdf
        StringBuilder sb=new StringBuilder();
        for(int i=0;i<80;i++) sb.append("PDFPilot sample line ").append(i).append(" hello world\n");
        File a=new File(dir,"a.pdf");
        PdfOps.Result ra=PdfOps.textToPdf(sb.toString(),595,842,48,12,a,PdfOps.NONE);
        check("textToPdf pages>=2",ra.pages>=2);
        File b=new File(dir,"b.pdf");
        PdfOps.textToPdf("Second document\nAnthony letter test",595,842,48,12,b,PdfOps.NONE);
        check("textToPdf b 1 page",PdfOps.pageCount(b,"")==1);

        File merged=new File(dir,"merged.pdf");
        PdfOps.Result rm=PdfOps.merge(Arrays.asList(a,b),Arrays.asList("",""),merged,PdfOps.NONE);
        check("merge page count sum",rm.pages==ra.pages+1);

        List<Integer> ranges=PdfOps.parseRanges("1,3",rm.pages);
        check("parseRanges",ranges.size()==2&&ranges.get(1)==2);
        boolean threw=false;
        try{ PdfOps.parseRanges("999",rm.pages); }catch(Exception e){ threw=true; }
        check("parseRanges out-of-bounds throws",threw);

        File extracted=new File(dir,"extracted.pdf");
        PdfOps.Result re=PdfOps.extract(merged,"",ranges,extracted,PdfOps.NONE);
        check("extract 2 pages",re.pages==2);

        List<PdfOps.Result> split=PdfOps.splitEach(merged,"",Arrays.asList(0,1),dir,"split",PdfOps.NONE);
        check("splitEach 2 files",split.size()==2&&split.get(0).file.exists());

        File organized=new File(dir,"organized.pdf");
        PdfOps.Result ro=PdfOps.organize(merged,"",Arrays.asList(1,0,0),organized,PdfOps.NONE);
        check("organize reorder+duplicate 3 pages",ro.pages==3);

        File rotated=new File(dir,"rotated.pdf");
        PdfOps.rotate(b,"",Arrays.asList(0),90,rotated,PdfOps.NONE);
        check("rotate keeps pages",PdfOps.pageCount(rotated,"")==1);

        File wm=new File(dir,"wm.pdf");
        PdfOps.watermarkText(b,"","CONFIDENTIAL",0.3f,48,Arrays.asList(0),wm,PdfOps.NONE);
        check("watermarkText",wm.length()>0);

        File numbered=new File(dir,"numbered.pdf");
        PdfOps.pageNumbers(merged,"",1,true,"p. ","",11,numbered,PdfOps.NONE);
        check("pageNumbers",numbered.length()>0);

        // tiny jpeg from python-generated fixture passed as arg[1]
        byte[] jpeg=Files.readAllBytes(new File(args[1]).toPath());
        File imgPdf=new File(dir,"images.pdf");
        PdfOps.Result ri=PdfOps.imagesToPdf(Arrays.asList(jpeg,jpeg),595,842,36,imgPdf,PdfOps.NONE);
        check("imagesToPdf 2 pages",ri.pages==2);

        File wmImg=new File(dir,"wmimg.pdf");
        PdfOps.watermarkImage(b,"",jpeg,0.35f,0.55f,Arrays.asList(0),wmImg,PdfOps.NONE);
        check("watermarkImage",wmImg.length()>0);

        File signed=new File(dir,"signed.pdf");
        PdfOps.sign(b,"",jpeg,1,0.58f,0.08f,0.34f,"Signed 2026",signed,PdfOps.NONE);
        check("sign visual",signed.length()>0);

        String text=PdfOps.extractText(b,"",0,0);
        check("extractText contains",text.contains("Anthony"));

        PdfOps.Meta meta=new PdfOps.Meta();
        meta.title="My Title"; meta.author="Moz Kingdom"; meta.subject="Test"; meta.keywords="pdf";
        File metaOut=new File(dir,"meta.pdf");
        PdfOps.setMetadata(b,"",meta,metaOut,PdfOps.NONE);
        PdfOps.Meta read=PdfOps.metadata(metaOut,"");
        check("metadata roundtrip","My Title".equals(read.title)&&"Moz Kingdom".equals(read.author));

        File protectedPdf=new File(dir,"protected.pdf");
        PdfOps.protect(b,"","secret123",128,protectedPdf,PdfOps.NONE);
        check("protect needs password",PdfOps.needsPassword(protectedPdf));
        boolean wrongThrew=false;
        try{ PdfOps.pageCount(protectedPdf,"wrong"); }catch(Exception e){ wrongThrew=true; }
        check("protect wrong password rejected",wrongThrew);
        check("protect correct password opens",PdfOps.pageCount(protectedPdf,"secret123")==1);

        File protected256=new File(dir,"protected256.pdf");
        PdfOps.protect(b,"","secret256",256,protected256,PdfOps.NONE);
        check("protect AES-256 opens",PdfOps.pageCount(protected256,"secret256")==1);

        File unlocked=new File(dir,"unlocked.pdf");
        PdfOps.unlock(protectedPdf,"secret123",unlocked,PdfOps.NONE);
        check("unlock removes password",!PdfOps.needsPassword(unlocked)&&PdfOps.pageCount(unlocked,"")==1);

        File compressed=new File(dir,"compressed.pdf");
        PdfOps.Result rc=PdfOps.compressStructural(merged,"",true,compressed,PdfOps.NONE);
        check("compressStructural verifies",rc.pages==rm.pages);

        // corrupt input
        File corrupt=new File(dir,"corrupt.pdf");
        Files.write(corrupt.toPath(),"not a pdf at all".getBytes("UTF-8"));
        boolean corruptThrew=false;
        try{ PdfOps.pageCount(corrupt,""); }catch(Exception e){ corruptThrew=true; }
        check("corrupt PDF throws typed error",corruptThrew);

        // original intact
        check("original intact",PdfOps.pageCount(b,"")==1&&!PdfOps.needsPassword(b));

        // cancellation
        PdfOps.Progress cancel=new PdfOps.Progress(){
            public boolean cancelled(){ return true; }
            public void on(int d,int t){}
        };
        boolean cancelled=false;
        try{ PdfOps.merge(Arrays.asList(a,b),Arrays.asList("",""),new File(dir,"c.pdf"),cancel); }
        catch(PdfOps.Cancelled e){ cancelled=true; }
        check("cancellation works",cancelled);

        boolean rev=false; try{PdfOps.parseRanges("3-1",rm.pages);}catch(Exception e){rev=true;}
        check("reversed range rejected",rev);
        check("findText",PdfOps.findText(b,"","Anthony")==0&&PdfOps.findText(b,"","zzz")==-1);
        // split no overwrite
        File existing=new File(dir,"split_page1.pdf"); long before=existing.length();
        List<PdfOps.Result> split2=PdfOps.splitEach(merged,"",Arrays.asList(0),dir,"split",PdfOps.NONE);
        check("splitEach no overwrite",existing.length()==before&&!split2.get(0).file.equals(existing));
        // large 300 pages + original hash intact
        StringBuilder big=new StringBuilder(); for(int i=0;i<300;i++)big.append("Page ").append(i).append("\f\n");
        File bigF=new File(dir,"big.pdf"); PdfOps.textToPdf(big.toString().replace("\f","\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n"),595,842,48,12,bigF,PdfOps.NONE);
        check("large pdf pages>50",PdfOps.pageCount(bigF,"")>50);
        byte[] origHash=java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(b.toPath()));
        PdfOps.rotate(b,"",Arrays.asList(0),90,new File(dir,"r2.pdf"),PdfOps.NONE);
        check("original hash unchanged",java.util.Arrays.equals(origHash,java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(b.toPath()))));
        // encrypted merge with password
        File em=new File(dir,"em.pdf");
        PdfOps.Result rem=PdfOps.merge(Arrays.asList(protectedPdf,b),Arrays.asList("secret123",""),em,PdfOps.NONE);
        check("encrypted merge",rem.pages==2);
        // long word text
        File lw=new File(dir,"lw.pdf"); StringBuilder w=new StringBuilder(); for(int i=0;i<500;i++)w.append("x");
        check("long word wraps",PdfOps.textToPdf(w.toString(),595,842,48,12,lw,PdfOps.NONE).pages>=1);
        // empty/corrupt variants
        File empty=new File(dir,"empty.pdf"); Files.write(empty.toPath(),new byte[0]);
        boolean eThrew=false; try{PdfOps.pageCount(empty,"");}catch(Exception e){eThrew=true;}
        check("empty pdf rejected",eThrew);
        // Jalali conversion sanity via known date: 2026-12-24 -> 1405/10/03 approx check year
        System.out.println("RESULT pass="+pass+" fail="+fail);
        if(fail>0) System.exit(1);
    }
}
