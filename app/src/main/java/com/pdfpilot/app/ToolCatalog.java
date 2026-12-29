// create by moz kingdom team
package com.pdfpilot.app;
/** Tool catalog extracted from MainActivity (1.0.1 refactor). */
public final class ToolCatalog {
    public static final class Tool { public final String id,icon; public final int color; Tool(String i,String ic,int c){id=i;icon=ic;color=c;} }
    public static final Tool[] TOOLS={
        new Tool("merge","🧩",0xFF7C3AED),new Tool("split","✂️",0xFFDB2777),new Tool("compress","🗜️",0xFF059669),
        new Tool("images","🖼️",0xFFD97706),new Tool("text2pdf","📝",0xFF2563EB),new Tool("scan","📷",0xFF0891B2),
        new Tool("organize","🗂️",0xFF4F46E5),new Tool("rotate","⟳",0xFF0D9488),new Tool("watermark","💧",0xFF9333EA),
        new Tool("pagenum","🔢",0xFFCA8A04),new Tool("protect","🔒",0xFFDC2626),new Tool("unlock","🔓",0xFF16A34A),
        new Tool("sign","✍️",0xFF7C2D12),new Tool("extract_text","🔤",0xFF0369A1),new Tool("ocr","👁️",0xFFBE185D),
        new Tool("metadata","ℹ️",0xFF475569)};
    private ToolCatalog(){}
}
