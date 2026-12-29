// create by moz kingdom team
package com.pdfpilot.app;
import java.io.File;
/** Exact path-boundary check: a file is inside a base only if it equals the
 *  base or is under base + separator (sibling-prefix paths are rejected). */
public final class PathGuard {
    private PathGuard(){}
    public static boolean isWithin(String canon,String base){
        if(canon==null||base==null||base.isEmpty())return false;
        return canon.equals(base)||canon.startsWith(base+File.separator);
    }
    public static boolean isWithinAny(String canon,String... bases){
        for(String b:bases)if(isWithin(canon,b))return true;return false;
    }
}
