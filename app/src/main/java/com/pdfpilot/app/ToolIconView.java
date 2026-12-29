// create by moz kingdom team
package com.pdfpilot.app;
import android.content.Context;import android.graphics.Canvas;import android.graphics.Color;import android.graphics.Paint;import android.graphics.Path;import android.graphics.RectF;import android.view.View;
/** Distinct vector icon per tool (emoji glyphs render as identical tofu on some devices). */
public class ToolIconView extends View{
 private final String id;private final int color;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 public ToolIconView(Context c,ToolCatalog.Tool t){super(c);id=t.id;color=t.color;setContentDescription(t.id);}
 protected void onDraw(Canvas cv){super.onDraw(cv);float w=getWidth(),h=getHeight(),u=Math.min(w,h)/48f;
  p.setStyle(Paint.Style.FILL);p.setColor(color);cv.drawRoundRect(new RectF(0,0,w,h),14*u,14*u,p);
  p.setColor(Color.WHITE);p.setStrokeWidth(3.2f*u);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
  float cx=w/2,cy=h/2;
  switch(id){
   case "merge":rect(cv,cx-13*u,cy-11*u,15*u,20*u);rect(cv,cx-2*u,cy-11*u,15*u,20*u);line(cv,cx-6*u,cy,cx+6*u,cy);break;
   case "split":line(cv,cx-11*u,cy-12*u,cx+11*u,cy+12*u);line(cv,cx+11*u,cy-12*u,cx-11*u,cy+12*u);circle(cv,cx-12*u,cy+12*u,4*u);circle(cv,cx+12*u,cy+12*u,4*u);break;
   case "compress":line(cv,cx-13*u,cy-13*u,cx-3*u,cy-3*u);line(cv,cx+13*u,cy-13*u,cx+3*u,cy-3*u);line(cv,cx-13*u,cy+13*u,cx-3*u,cy+3*u);line(cv,cx+13*u,cy+13*u,cx+3*u,cy+3*u);break;
   case "images":rect(cv,cx-14*u,cy-11*u,28*u,22*u);circle(cv,cx-7*u,cy-5*u,3.5f*u);path(cv,cx-14*u,cy+11*u,cx-3*u,cy,cx+3*u,cy+6*u,cx+8*u,cy+1*u,cx+14*u,cy+11*u);break;
   case "text2pdf":rect(cv,cx-10*u,cy-14*u,20*u,28*u);line(cv,cx-6*u,cy-6*u,cx+6*u,cy-6*u);line(cv,cx-6*u,cy,cx+6*u,cy);line(cv,cx-6*u,cy+6*u,cx+2*u,cy+6*u);break;
   case "scan":rect(cv,cx-14*u,cy-10*u,28*u,20*u);circle(cv,cx,cy,6*u);circle(cv,cx+9*u,cy-6*u,2*u);break;
   case "organize":rect(cv,cx-13*u,cy-12*u,11*u,24*u);rect(cv,cx+2*u,cy-12*u,11*u,24*u);line(cv,cx-9*u,cy-5*u,cx-5*u,cy-5*u);line(cv,cx+6*u,cy+5*u,cx+10*u,cy+5*u);break;
   case "rotate":p.setStyle(Paint.Style.STROKE);cv.drawArc(new RectF(cx-12*u,cy-12*u,cx+12*u,cy+12*u),-40,290,false,p);p.setStyle(Paint.Style.FILL);path(cv,cx+13*u,cy-13*u,cx+5*u,cy-12*u,cx+11*u,cy-4*u);break;
   case "watermark":path(cv,cx,cy-15*u,cx+10*u,cy+2*u,cx+7*u,cy+11*u,cx,cy+14*u,cx-7*u,cy+11*u,cx-10*u,cy+2*u);break;
   case "pagenum":text(cv,"1",cx-7*u,cy+7*u,20*u);text(cv,"2",cx+6*u,cy+7*u,20*u);break;
   case "protect":rect(cv,cx-11*u,cy-2*u,22*u,15*u);p.setStyle(Paint.Style.STROKE);cv.drawArc(new RectF(cx-8*u,cy-14*u,cx+8*u,cy+2*u),180,180,false,p);p.setStyle(Paint.Style.FILL);circle(cv,cx,cy+5*u,3*u);break;
   case "unlock":rect(cv,cx-11*u,cy-2*u,22*u,15*u);p.setStyle(Paint.Style.STROKE);cv.drawArc(new RectF(cx-8*u,cy-14*u,cx+8*u,cy+2*u),180,130,false,p);p.setStyle(Paint.Style.FILL);circle(cv,cx,cy+5*u,3*u);break;
   case "sign":path(cv,cx-13*u,cy+8*u,cx-5*u,cy-10*u,cx,cy+8*u,cx+6*u,cy-6*u,cx+13*u,cy+8*u);line(cv,cx-13*u,cy+13*u,cx+13*u,cy+13*u);break;
   case "extract_text":text(cv,"T",cx,cy+9*u,26*u);line(cv,cx-12*u,cy-12*u,cx+12*u,cy-12*u);break;
   case "ocr":p.setStyle(Paint.Style.STROKE);cv.drawOval(new RectF(cx-15*u,cy-9*u,cx+15*u,cy+9*u),p);p.setStyle(Paint.Style.FILL);circle(cv,cx,cy,5*u);break;
   default:circle(cv,cx,cy-9*u,3*u);line(cv,cx,cy-2*u,cx,cy+12*u);break;
  }}
 private void line(Canvas c,float a,float b,float d,float e){p.setStyle(Paint.Style.STROKE);c.drawLine(a,b,d,e,p);p.setStyle(Paint.Style.FILL);}
 private void rect(Canvas c,float x,float y,float w,float h){p.setStyle(Paint.Style.STROKE);c.drawRoundRect(new RectF(x,y,x+w,y+h),3,3,p);p.setStyle(Paint.Style.FILL);}
 private void circle(Canvas c,float x,float y,float r){c.drawCircle(x,y,r,p);}
 private void text(Canvas c,String s,float x,float y,float size){p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);p.setFakeBoldText(true);c.drawText(s,x,y,p);}
 private void path(Canvas c,float...v){Path q=new Path();q.moveTo(v[0],v[1]);for(int i=2;i<v.length;i+=2)q.lineTo(v[i],v[i+1]);q.close();p.setStyle(Paint.Style.STROKE);c.drawPath(q,p);p.setStyle(Paint.Style.FILL);}
}
