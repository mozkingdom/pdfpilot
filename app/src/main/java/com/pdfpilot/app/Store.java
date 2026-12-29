// create by moz kingdom team
package com.pdfpilot.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Recent/favorites/history/bookmarks. Stores names+paths+operation only,
 *  never document content or passwords. */
public class Store {
    private final SharedPreferences prefs;
    public Store(Context c){ prefs=c.getSharedPreferences("pdfpilot",Context.MODE_PRIVATE); }

    public static class Entry {
        public String name="", path="", op=""; public long time=0; public boolean fav=false;
    }
    private List<Entry> read(String key){
        List<Entry> out=new ArrayList<>();
        try {
            JSONArray arr=new JSONArray(prefs.getString(key,"[]"));
            for(int i=0;i<arr.length();i++){
                JSONObject o=arr.getJSONObject(i); Entry e=new Entry();
                e.name=o.optString("n"); e.path=o.optString("p");
                e.op=o.optString("o"); e.time=o.optLong("t"); e.fav=o.optBoolean("f");
                out.add(e);
            }
        } catch(Exception ignored){}
        return out;
    }
    private void write(String key,List<Entry> list){
        try {
            JSONArray arr=new JSONArray();
            for(Entry e:list){
                JSONObject o=new JSONObject();
                o.put("n",e.name); o.put("p",e.path); o.put("o",e.op);
                o.put("t",e.time); o.put("f",e.fav); arr.put(o);
            }
            prefs.edit().putString(key,arr.toString()).apply();
        } catch(Exception ignored){}
    }
    public void addRecent(File f){
        List<Entry> list=read("recent");
        boolean fav=false;
        for(int i=list.size()-1;i>=0;i--) if(list.get(i).path.equals(f.getAbsolutePath())){ fav=list.get(i).fav; list.remove(i); }
        Entry e=new Entry(); e.name=f.getName(); e.path=f.getAbsolutePath();
        e.time=System.currentTimeMillis(); e.fav=fav;
        list.add(0,e);
        while(list.size()>60) list.remove(list.size()-1);
        write("recent",list);
    }
    public List<Entry> recent(){ return read("recent"); }
    public List<Entry> favorites(){
        List<Entry> out=new ArrayList<>();
        for(Entry e:read("recent")) if(e.fav) out.add(e);
        return out;
    }
    public boolean toggleFavorite(String path){
        List<Entry> list=read("recent"); boolean now=false;
        for(Entry e:list) if(e.path.equals(path)){ e.fav=!e.fav; now=e.fav; }
        write("recent",list); return now;
    }
    public boolean isFavorite(String path){
        for(Entry e:read("recent")) if(e.path.equals(path)) return e.fav;
        return false;
    }
    public void addHistory(String op,String name,String path){
        List<Entry> list=read("history");
        Entry e=new Entry(); e.op=op; e.name=name; e.path=path; e.time=System.currentTimeMillis();
        list.add(0,e);
        while(list.size()>200) list.remove(list.size()-1);
        write("history",list);
    }
    public List<Entry> history(){ return read("history"); }
    public void clearHistory(){ prefs.edit().remove("history").apply(); }
    public void setBookmark(String path,int page){
        prefs.edit().putInt("bm_"+Math.abs(path.hashCode()),page).apply();
    }
    public int bookmark(String path){ return prefs.getInt("bm_"+Math.abs(path.hashCode()),-1); }
    public String get(String k,String def){ return prefs.getString(k,def); }
    public void put(String k,String v){ prefs.edit().putString(k,v).apply(); }
    public boolean getBool(String k,boolean def){ return prefs.getBoolean(k,def); }
    public void putBool(String k,boolean v){ prefs.edit().putBoolean(k,v).apply(); }
}
