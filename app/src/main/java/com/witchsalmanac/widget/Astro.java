package com.witchsalmanac.widget;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * A line-by-line Java port of the astronomy in Witch's Almanac (index.html):
 * sunLon, moonPos, crossings, fullMoonName and the phase part of dayInfo.
 * Keep it in step with the web app. Do not "improve" the maths here,
 * or the widget and the app will disagree.
 */
public final class Astro {
    private Astro() {}

    static final double RAD = Math.PI / 180, J2000 = 2451545;

    static double norm(double a) { return ((a % 360) + 360) % 360; }
    static double toJD(long ms) { return ms / 86400000.0 + 2440587.5; }
    static long fromJD(double j) { return (long) ((j - 2440587.5) * 86400000.0); }

    static double sunLon(double d) {
        double g = (357.528 + 0.9856003 * d) * RAD;
        return norm(280.460 + 0.9856474 * d + 1.915 * Math.sin(g) + 0.020 * Math.sin(2 * g));
    }

    /** @return {longitude, latitude} in degrees */
    static double[] moonPos(double d) {
        double L0 = 218.3165 + 13.17639648 * d, M = (134.9634 + 13.06499295 * d) * RAD, Ms = (357.5291 + 0.98560028 * d) * RAD,
               D = (297.8502 + 12.19074912 * d) * RAD, F = (93.2721 + 13.22935024 * d) * RAD;
        double lon = L0 + 6.289 * Math.sin(M) + 1.274 * Math.sin(2 * D - M) + 0.658 * Math.sin(2 * D) - 0.186 * Math.sin(Ms) - 0.059 * Math.sin(2 * M - 2 * D)
                - 0.057 * Math.sin(M - 2 * D + Ms) + 0.053 * Math.sin(M + 2 * D) + 0.046 * Math.sin(2 * D - Ms) + 0.041 * Math.sin(M - Ms) - 0.035 * Math.sin(D)
                - 0.031 * Math.sin(M + Ms) - 0.015 * Math.sin(2 * F - 2 * D) + 0.011 * Math.sin(M - 4 * D);
        double lat = 5.128 * Math.sin(F) + 0.2806 * Math.sin(M + F) + 0.2777 * Math.sin(M - F) + 0.1732 * Math.sin(2 * D - F);
        return new double[]{norm(lon), lat};
    }

    interface Fn { double f(double j); }
    static double elongJ(double j) { double d = j - J2000; return norm(moonPos(d)[0] - sunLon(d)); }
    static double sunLonJ(double j) { return sunLon(j - J2000); }

    static final class Cross { final double t, j; Cross(double t, double j) { this.t = t; this.j = j; } }

    static List<Cross> crossings(Fn fn, double j0, double j1, double[] targets, double step) {
        List<Cross> out = new ArrayList<>();
        double a = j0, fa = fn.f(a);
        while (a < j1) {
            double b = Math.min(a + step, j1), fb = fn.f(b);
            for (double t : targets) {
                double da = norm(fa - t + 180) - 180, db = norm(fb - t + 180) - 180;
                if (da < 0 && db >= 0 && da > -90) {
                    double lo = a, hi = b;
                    for (int i = 0; i < 30; i++) { double mid = (lo + hi) / 2; if (norm(fn.f(mid) - t + 180) - 180 < 0) lo = mid; else hi = mid; }
                    out.add(new Cross(t, (lo + hi) / 2));
                }
            }
            a = b; fa = fb;
        }
        return out;
    }

    /* ---------- Lore (same text as the web app) ---------- */
    static final String[] SIGNS = {"Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"};
    /** Index = JavaScript getDay(): 0 = Sunday. */
    static final String[] DAY_RULERS = {"Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn"};
    static final String[] FM_NAMES = {"Wolf", "Snow", "Worm", "Pink", "Flower", "Strawberry", "Buck", "Sturgeon", "Corn", "Hunter’s", "Beaver", "Cold"};
    static String glyph(String planet) {
        switch (planet) {
            case "Sun": return "☉"; case "Moon": return "☽"; case "Mars": return "♂"; case "Mercury": return "☿";
            case "Jupiter": return "♃"; case "Venus": return "♀"; default: return "♄";
        }
    }

    /* ---------- One day, as the app's dayInfo sees it ---------- */
    public static final class Day {
        public LocalDate date;
        public double E, illum;
        public boolean waxing;
        public String phaseName, cat, sign, ruler;
        public String eventType;   // new, first, full, last or null
        public String eventName;   // traditional full moon name, or null
        public long eventTime;
        public String title() { return eventName != null ? eventName : phaseName; }
    }

    static long startOf(LocalDate d, ZoneId z) { return d.atStartOfDay(z).toInstant().toEpochMilli(); }
    static LocalDate localDate(long ms, ZoneId z) { return Instant.ofEpochMilli(ms).atZone(z).toLocalDate(); }

    static String fullMoonName(double jEv, LocalDate dt, boolean south, ZoneId z) {
        String name = FM_NAMES[dt.getMonthValue() - 1] + " Moon";
        if (!south) {
            int y = dt.getYear();
            List<Cross> eq = crossings(Astro::sunLonJ, toJD(startOf(LocalDate.of(y, 9, 15), z)), toJD(startOf(LocalDate.of(y, 10, 1), z)), new double[]{180}, 1);
            if (!eq.isEmpty() && Math.abs(jEv - eq.get(0).j) <= 15) name = "Harvest Moon";
        }
        LocalDate prev = localDate(fromJD(jEv - 29.53), z);
        if (prev.getMonthValue() == dt.getMonthValue() && prev.getYear() == dt.getYear()) name += " · Blue Moon";
        return name;
    }

    public static Day day(LocalDate dt, ZoneId z, boolean south) {
        double j0 = toJD(startOf(dt, z)), j1 = toJD(startOf(dt.plusDays(1), z)),
               jn = toJD(dt.atTime(12, 0).atZone(z).toInstant().toEpochMilli());
        double[] mp = moonPos(jn - J2000);
        double E = norm(mp[0] - sunLon(jn - J2000)), illum = (1 - Math.cos(E * RAD)) / 2;
        boolean waxing = E < 180;
        Day r = new Day();
        r.date = dt; r.E = E; r.illum = illum; r.waxing = waxing;
        List<Cross> evs = crossings(Astro::elongJ, j0, j1, new double[]{0, 90, 180, 270}, 0.125);
        if (!evs.isEmpty()) {
            Cross ev = evs.get(0);
            r.eventType = new String[]{"new", "first", "full", "last"}[(int) (ev.t / 90)];
            r.eventTime = fromJD(ev.j);
            if (ev.t == 180) r.eventName = fullMoonName(ev.j, dt, south, z);
        }
        if ("new".equals(r.eventType)) { r.phaseName = "New Moon"; r.cat = "new"; }
        else if ("full".equals(r.eventType)) { r.phaseName = "Full Moon"; r.cat = "full"; }
        else {
            if ("first".equals(r.eventType)) r.phaseName = "First Quarter";
            else if ("last".equals(r.eventType)) r.phaseName = "Last Quarter";
            else if (!waxing && illum < 0.04) r.phaseName = "Dark Moon";
            else r.phaseName = E < 90 ? "Waxing Crescent" : E < 180 ? "Waxing Gibbous" : E < 270 ? "Waning Gibbous" : "Waning Crescent";
            r.cat = illum >= 0.985 ? "full" : (!waxing && illum < 0.04) ? "dark" : waxing ? "waxing" : "waning";
        }
        r.sign = SIGNS[(int) Math.floor(mp[0] / 30)];
        r.ruler = DAY_RULERS[dt.getDayOfWeek().getValue() % 7];
        return r;
    }

    /** First day from {@code from} (inclusive) with the given lunar event, like the app's nextWhere. */
    public static Day next(String eventType, LocalDate from, ZoneId z, boolean south) {
        for (int i = 0; i < 400; i++) {
            Day d = day(from.plusDays(i), z, south);
            if (eventType.equals(d.eventType)) return d;
        }
        return null;
    }

    /** Eyebrow text and colour key, the same as the app's Tonight screen. */
    static String eyebrow(String cat) {
        switch (cat) {
            case "new": return "new moon · seeding";
            case "waxing": return "waxing · drawing in";
            case "full": return "full moon · peak power";
            case "waning": return "waning · sending away";
            default: return "dark moon · hexing & rest";
        }
    }
}
