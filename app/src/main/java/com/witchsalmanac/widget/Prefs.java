package com.witchsalmanac.widget;

import android.content.Context;
import android.content.SharedPreferences;

/** The two settings the widget needs. */
final class Prefs {
    private final SharedPreferences sp;

    Prefs(Context c) { sp = c.getSharedPreferences("almanac_widget", Context.MODE_PRIVATE); }

    /** South of the equator the moon's lit side is mirrored. Set by the app from its location. */
    boolean south() { return sp.getBoolean("south", false); }
    void setSouth(boolean v) { sp.edit().putBoolean("south", v).apply(); }

    /** See-through background for glass-style home screens. */
    boolean translucent() { return sp.getBoolean("translucent", false); }
    void setTranslucent(boolean v) { sp.edit().putBoolean("translucent", v).apply(); }
}
