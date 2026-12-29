// create by moz kingdom team
package com.pdfpilot.app;
import java.io.File;import java.text.SimpleDateFormat;import java.util.Date;import java.util.Locale;
/** Formatting/date/file helpers extracted from MainActivity (1.0.1 refactor). */
public final class FormatUtil {
    private FormatUtil(){}
    public static String formatSize(long b){ if(b<1024)return b+" B"; if(b<1024*1024)return String.format(Locale.US,"%.1f KB",b/1024f); return String.format(Locale.US,"%.2f MB",b/1024f/1024f); }
    public static String formatDate(long m){ if(m<=0)return ""; if(I18n.solar){int[] j=toJalali(m);return String.format(Locale.US,"%04d/%02d/%02d",j[0],j[1],j[2]);} return new SimpleDateFormat("yyyy/MM/dd HH:mm",Locale.US).format(new Date(m)); }
    public static int[] toJalali(long millis){ java.util.Calendar c=java.util.Calendar.getInstance();c.setTimeInMillis(millis);int gy=c.get(java.util.Calendar.YEAR),gm=c.get(java.util.Calendar.MONTH)+1,gd=c.get(java.util.Calendar.DAY_OF_MONTH);int[] gdm={0,31,59,90,120,151,181,212,243,273,304,334};int jy=(gy<=1600)?0:979;gy-=(gy<=1600)?621:1600;int gy2=gm>2?gy+1:gy;int days=(365*gy)+((gy2+3)/4)-((gy2+99)/100)+((gy2+399)/400)-80+gd+gdm[gm-1];jy+=33*(days/12053);days%=12053;jy+=4*(days/1461);days%=1461;if(days>365){jy+=(days-1)/365;days=(days-1)%365;}int jm=days<186?1+days/31:7+(days-186)/30;int jd=1+(days<186?days%31:(days-186)%30);return new int[]{jy,jm,jd}; }
    public static long dirSize(File d){ long t=0;File[] f=d==null?null:d.listFiles();if(f!=null)for(File x:f)t+=x.isDirectory()?dirSize(x):x.length();return t; }
    public static String sanitize(String n){ String s=n==null?"file":n.trim().replaceAll("[\\\\/:*?\"<>|]","_");return s.isEmpty()?"file":s; }
    public static String normalize(String s){ return s.toLowerCase().replace('ي','ی').replace('ك','ک').replace("\u200c"," "); }
}
