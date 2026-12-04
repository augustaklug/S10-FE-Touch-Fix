package br.com.touchfix.s10fe;

import android.content.Context;
import android.content.SharedPreferences;

final class Config {
    static final long[] INTERVALS={500,1000,2000,250};
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("touchfix",Context.MODE_PRIVATE);}
    static boolean enabled(Context c){return prefs(c).getBoolean("enabled",false);}
    static void enabled(Context c,boolean value){prefs(c).edit().putBoolean("enabled",value).apply();}
    static boolean autoBoot(Context c){return prefs(c).getBoolean("autoBoot",false);}
    static boolean economy(Context c){return prefs(c).getBoolean("economy",false);}
    static boolean keepCpu(Context c){return prefs(c).getBoolean("keepCpu",false);}
    static boolean notesBoost(Context c){return prefs(c).getBoolean("notesBoost",false);}
    static int index(Context c){return Math.max(0,Math.min(INTERVALS.length-1,prefs(c).getInt("interval",1)));}
    static long interval(Context c){return INTERVALS[index(c)];}
}
