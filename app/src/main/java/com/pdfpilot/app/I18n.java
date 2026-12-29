// create by moz kingdom team
package com.pdfpilot.app;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Complete English/Persian strings + extensible language registry.
 *  Only EN/FA are enabled (complete+tested); other registry entries are
 *  marked incomplete and hidden from selection until fully translated. */
public class I18n {
    public static boolean fa = false;
    public static boolean solar = false;

    public static final String[][] REGISTRY = {
        {"en","English","complete"},{"fa","فارسی","complete"},
        {"ar","العربية","incomplete"},{"es","Español","incomplete"},
        {"fr","Français","incomplete"},{"de","Deutsch","incomplete"},
        {"pt","Português","incomplete"},{"pt-BR","Português (Brasil)","incomplete"},
        {"it","Italiano","incomplete"},{"nl","Nederlands","incomplete"},
        {"tr","Türkçe","incomplete"},{"ru","Русский","incomplete"},
        {"uk","Українська","incomplete"},{"zh-CN","简体中文","incomplete"},
        {"zh-TW","繁體中文","incomplete"},{"ja","日本語","incomplete"},
        {"ko","한국어","incomplete"},{"hi","हिन्दी","incomplete"},
        {"ur","اردو","incomplete"},{"bn","বাংলা","incomplete"},
        {"id","Bahasa Indonesia","incomplete"},{"ms","Bahasa Melayu","incomplete"},
        {"vi","Tiếng Việt","incomplete"},{"th","ไทย","incomplete"},
        {"pl","Polski","incomplete"},{"sv","Svenska","incomplete"},
        {"nb","Norsk bokmål","incomplete"},{"da","Dansk","incomplete"},
        {"fi","Suomi","incomplete"},{"el","Ελληνικά","incomplete"},
        {"he","עברית","incomplete"},{"ro","Română","incomplete"},
        {"cs","Čeština","incomplete"},{"hu","Magyar","incomplete"},
        {"fil","Filipino","incomplete"},{"sw","Kiswahili","incomplete"},
        {"ta","தமிழ்","incomplete"},{"te","తెలుగు","incomplete"},
        {"mr","मराठी","incomplete"},{"az","Azərbaycan","incomplete"}
    };

    private static final Map<String,String[]> S = new HashMap<>();
    private static void p(String k,String en,String faT){ S.put(k,new String[]{en,faT}); }
    static {
        p("tagline","Every PDF Task. One Powerful Tool.","هر کار PDF، یک ابزار قدرتمند.");
        p("home","Home","خانه"); p("tools","Tools","ابزارها"); p("files","Files","فایل‌ها");
        p("history","History","تاریخچه"); p("settings","Settings","تنظیمات");
        p("search_tools","Search tools…","جستجوی ابزار…");
        p("search_files","Search files…","جستجوی فایل…");
        p("recent","Recent documents","اسناد اخیر"); p("favorites","Favorites","علاقه‌مندی‌ها");
        p("quick","Quick tools","ابزارهای سریع"); p("all_tools","All tools","همه ابزارها");
        p("no_recent","No documents yet. Open a PDF or use a tool to start.","هنوز سندی نیست. یک PDF باز کن یا از ابزارها شروع کن.");
        p("open_pdf","Open PDF","باز کردن PDF");
        p("merge","Merge PDFs","ادغام فایل‌های PDF"); p("merge_d","Combine several PDFs into one","چند PDF را یکی کن");
        p("split","Split / Extract","تقسیم / استخراج"); p("split_d","Extract pages or ranges","صفحه یا بازه استخراج کن");
        p("compress","Compress","فشرده‌سازی"); p("compress_d","Reduce file size","حجم فایل را کم کن");
        p("images","Images to PDF","عکس به PDF"); p("images_d","JPG/PNG/WebP to PDF","عکس‌ها را PDF کن");
        p("text2pdf","Text to PDF","متن به PDF"); p("text2pdf_d","Type or paste text","متن بنویس یا بچسبان");
        p("scan","Scan to PDF","اسکن به PDF"); p("scan_d","Camera or gallery pages","با دوربین یا گالری");
        p("organize","Organize pages","مرتب‌سازی صفحه‌ها"); p("organize_d","Reorder, delete, duplicate","جابه‌جا، حذف، تکثیر");
        p("rotate","Rotate pages","چرخاندن صفحه‌ها"); p("rotate_d","Permanent rotation","چرخش دائمی");
        p("watermark","Watermark","واترمارک"); p("watermark_d","Text or image watermark","واترمارک متن یا عکس");
        p("pagenum","Page numbers","شماره صفحه"); p("pagenum_d","Add page numbers","شماره صفحه اضافه کن");
        p("protect","Protect","رمزگذاری"); p("protect_d","Add open password","رمز باز کردن بگذار");
        p("unlock","Unlock","حذف رمز"); p("unlock_d","Remove password you know","رمزی که می‌دانی را حذف کن");
        p("sign","Sign / Annotate","امضا / یادداشت"); p("sign_d","Visual signature & text","امضای تصویری و متن");
        p("extract_text","Extract text","استخراج متن"); p("extract_text_d","Copy, search, export","کپی، جستجو، خروجی");
        p("ocr","OCR (Persian/English)","OCR فارسی/انگلیسی"); p("ocr_d","Offline text recognition","تشخیص متن آفلاین");
        p("metadata","Metadata","متادیتا"); p("metadata_d","View & edit document info","مشاهده و ویرایش اطلاعات سند");
        p("viewer","PDF Viewer","مشاهده‌گر PDF");
        p("pick_pdf","Choose a PDF","یک PDF انتخاب کن");
        p("pick_pdfs","Choose PDFs (2 or more)","فایل‌های PDF را انتخاب کن (۲ یا بیشتر)");
        p("pick_images","Choose images","عکس‌ها را انتخاب کن");
        p("working","Working…","در حال انجام…"); p("cancel","Cancel","لغو");
        p("done","Done","انجام شد"); p("open","Open","باز کردن"); p("share","Share","اشتراک‌گذاری");
        p("delete","Delete","حذف"); p("rename","Rename","تغییر نام"); p("details","Details","جزئیات");
        p("favorite","Favorite","علاقه‌مندی"); p("unfavorite","Remove favorite","حذف از علاقه‌مندی‌ها");
        p("error","Something went wrong","مشکلی پیش آمد");
        p("invalid_pdf","This file is not a readable PDF.","این فایل PDF خوانا نیست.");
        p("password_needed","This PDF is password-protected. Enter its password:","این PDF رمز دارد. رمزش را وارد کن:");
        p("wrong_password","Wrong password.","رمز اشتباه است.");
        p("password","Password","رمز"); p("confirm_password","Confirm password","تکرار رمز");
        p("password_mismatch","Passwords do not match.","رمزها یکی نیستند.");
        p("protect_note","AES encryption (PDF standard). Permission flags in PDF are advisory; anyone with the open password can read the file. Keep the password safe — it cannot be recovered.","رمزگذاری AES (استاندارد PDF). محدودیت‌های PDF جنبه توصیه‌ای دارند؛ هرکس رمز باز کردن را داشته باشد فایل را می‌خواند. رمز را نگه دار — قابل بازیابی نیست.");
        p("output_unencrypted","Note: the output is not password-protected.","توجه: خروجی رمز ندارد.");
        p("unlock_note","Only unlock PDFs you own or are authorized to open, with the correct password. The original stays unchanged.","فقط PDFهایی را که مال خودت است یا اجازه داری، با رمز درست باز کن. فایل اصلی دست‌نخورده می‌ماند.");
        p("output_saved","Saved: ","ذخیره شد: ");
        p("pages","pages","صفحه"); p("page","Page","صفحه");
        p("ranges_hint","Pages/ranges, e.g. 1-3,5,8-10 (empty = all)","صفحه/بازه، مثل 1-3,5,8-10 (خالی = همه)");
        p("each_separate","Each page as separate file","هر صفحه یک فایل جدا");
        p("quality","Quality","کیفیت"); p("high_q","High quality (light)","کیفیت بالا (کم‌فشرده)");
        p("balanced","Balanced","متعادل"); p("small","Smallest file","کمترین حجم");
        p("compress_result","Original %s → Output %s (%s)","اصلی %s ← خروجی %s (%s)");
        p("larger_warn","Output is larger than the original. Keep it anyway?","خروجی از اصلی بزرگ‌تر شد. نگهش دارم؟");
        p("keep","Keep","نگه دار"); p("discard","Discard","دور بینداز");
        p("watermark_text","Watermark text","متن واترمارک");
        p("opacity","Opacity","شفافیت"); p("size","Size","اندازه");
        p("sign_note","Visual signature only — not a cryptographic/legal digital signature.","فقط امضای تصویری است — امضای دیجیتال رمزنگاری/قانونی نیست.");
        p("draw_sign","Draw your signature","امضایت را بکش"); p("clear","Clear","پاک کن");
        p("annotation_text","Annotation text (optional)","متن یادداشت (اختیاری)");
        p("on_page","On page","روی صفحه");
        p("title","Title","عنوان"); p("author","Author","نویسنده");
        p("subject","Subject","موضوع"); p("keywords","Keywords","کلیدواژه‌ها");
        p("creator","Creator","سازنده"); p("producer","Producer","تولیدکننده");
        p("created","Created","ساخته‌شده"); p("modified","Modified","ویرایش‌شده");
        p("save","Save","ذخیره"); p("copy","Copy","کپی"); p("copied","Copied","کپی شد");
        p("no_text","No selectable text found (scanned/image PDF?). Try OCR.","متن قابل انتخاب پیدا نشد (PDF اسکن‌شده/تصویری؟). OCR را امتحان کن.");
        p("ocr_note","OCR runs fully offline. Results may contain errors — review before use. Original is unchanged.","OCR کاملاً آفلاین است. نتیجه ممکن است خطا داشته باشد — قبل از استفاده بررسی کن. فایل اصلی دست‌نخورده می‌ماند.");
        p("ocr_page","OCR page","صفحه OCR");
        p("language","Language","زبان"); p("theme","Theme","تم");
        p("light","Light","روشن"); p("dark","Dark","تیره"); p("system","System","سیستم");
        p("calendar","Calendar","تقویم"); p("gregorian","Gregorian","میلادی");
        p("solar","Solar Hijri","شمسی");
        p("about","About","درباره"); p("version","Version","نسخه");
        p("dev_team","Developer team: Moz Kingdom","تیم سازنده: Moz Kingdom");
        p("support_email","Support & feedback email: Mozkingdom@gmail.com","ایمیل پشتیبانی برای نظرها و انتقادها: Mozkingdom@gmail.com");
        p("privacy","Privacy","حریم خصوصی"); p("licenses","Open-source licenses","مجوزهای متن‌باز");
        p("privacy_text","All processing is on this device. No account, no internet permission, no uploads, no analytics. Documents are never sent anywhere. Outputs are saved in the app folder; share/export only when you choose. History stores file names and operation types only — never document content or passwords.","همه پردازش روی همین گوشی است. بدون حساب، بدون دسترسی اینترنت، بدون آپلود، بدون ردیابی. اسناد هیچ‌جا فرستاده نمی‌شوند. خروجی‌ها در پوشه برنامه ذخیره می‌شوند؛ اشتراک فقط با انتخاب خودت. تاریخچه فقط نام فایل و نوع عملیات را نگه می‌دارد — نه محتوای سند و نه رمز.");
        p("help","Help","راهنما");
        p("help_text","Pick a tool, choose files, set options, and the verified result is saved to Files. Originals are never changed. DOCX/HTML conversion is not included because no reliable offline engine fits this app — no fake buttons. Persian text inside PDF content (watermark/text-to-PDF) is limited by standard PDF fonts; the app interface is fully Persian.","یک ابزار انتخاب کن، فایل‌ها را برگزین، گزینه‌ها را تنظیم کن و نتیجه تأییدشده در «فایل‌ها» ذخیره می‌شود. فایل‌های اصلی هرگز تغییر نمی‌کنند. تبدیل DOCX/HTML نیست چون موتور آفلاین مطمئنی برای این برنامه نیست — دکمه الکی نداریم. متن فارسی داخل محتوای PDF (واترمارک/متن به PDF) به‌خاطر فونت استاندارد PDF محدود است؛ رابط برنامه کاملاً فارسی است.");
        p("clear_history","Clear history","پاک کردن تاریخچه");
        p("clear_temp","Clean temporary files","پاک‌سازی فایل‌های موقت");
        p("storage","App storage used: %s","حجم استفاده‌شده برنامه: %s");
        p("onboard1_t","Edit & organize","ویرایش و مرتب‌سازی");
        p("onboard1_d","Merge, split, rotate and organize PDF pages offline.","صفحه‌های PDF را آفلاین ادغام، تقسیم، بچرخان و مرتب کن.");
        p("onboard2_t","Convert & compress","تبدیل و فشرده‌سازی");
        p("onboard2_d","Images/text to PDF, scan with camera, shrink files.","عکس/متن به PDF، اسکن با دوربین، کم کردن حجم.");
        p("onboard3_t","Private by design","خصوصی از اساس");
        p("onboard3_d","No account, no internet, your documents stay on your phone.","بدون حساب، بدون اینترنت، اسنادت روی گوشی خودت می‌ماند.");
        p("next","Next","بعدی"); p("skip","Skip","رد کن"); p("start","Start","شروع");
        p("sort","Sort","مرتب‌سازی"); p("by_date","Newest","جدیدترین");
        p("by_name","Name","نام"); p("by_size","Size","حجم");
        p("empty_files","No output files yet.","هنوز فایل خروجی نیست.");
        p("empty_history","No operations yet.","هنوز عملیاتی انجام نشده.");
        p("confirm_delete","Delete this file?","این فایل حذف شود؟");
        p("camera","Camera","دوربین"); p("gallery","Gallery","گالری");
        p("add_page","Add page","افزودن صفحه"); p("make_pdf","Make PDF","ساخت PDF");
        p("grayscale","Grayscale","سیاه‌وسفید خاکستری"); p("bw","Black & white","سیاه و سفید");
        p("enhance","Enhance","بهبود کیفیت"); p("color","Color","رنگی");
        p("rotate90","Rotate 90°","چرخش ۹۰°");
        p("up","Move up","بالا ببر"); p("down","Move down","پایین ببر");
        p("duplicate","Duplicate","تکثیر"); p("apply","Apply","اعمال");
        p("search","Search","جستجو"); p("not_found","Not found","پیدا نشد");
        p("bookmark","Bookmark","نشانک"); p("bookmarked","Bookmarked page %d","صفحه %d نشانک شد");
        p("fit","Fit page","تمام صفحه"); p("fullscreen","Fullscreen","تمام‌صفحه");
        p("print","Print","چاپ"); p("thumbnails","Pages","صفحه‌ها");
        p("text_hint","Type or paste your text here…","متنت را اینجا بنویس یا بچسبان…");
        p("paper","Paper","کاغذ"); p("a4","A4","A4"); p("letter","Letter","Letter");
        p("landscape","Landscape","افقی"); p("portrait","Portrait","عمودی");
        p("start_number","Start number","شماره شروع");
        p("skip_first","Skip first page","صفحه اول بدون شماره");
        p("aes128","AES-128","AES-128"); p("aes256","AES-256","AES-256");
        p("verified","Output verified (%d pages)","خروجی تأیید شد (%d صفحه)");
        p("insufficient_storage","Not enough storage space.","فضای ذخیره‌سازی کافی نیست.");
        p("cancelled","Cancelled","لغو شد");
        p("lang_status","Other languages are registered but incomplete and hidden until fully translated.","زبان‌های دیگر ثبت شده‌اند ولی ناقص‌اند و تا ترجمه کامل پنهان می‌مانند.");
    }
    public static String t(String k){
        String[] v=S.get(k); if(v==null) return k;
        return fa? v[1] : v[0];
    }
    public static String fmt(String k,Object... a){
        return String.format(Locale.US,t(k),a);
    }
    public static boolean isRtl(){ return fa; }
}
