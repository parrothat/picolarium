package org.parrothat.picolarium;

public final class Astronomy {

    private Astronomy() {}

    public static double julianDayUtc(long unixMillis) {
        return (unixMillis / 86400000.0) + 2440587.5;
    }

    public static double gmstHours(double jd) {
        double d = jd - 2451545.0;
        double gmst = 18.697374558 + 24.06570982441908 * d;
        gmst = gmst % 24.0;
        if (gmst < 0) gmst += 24.0;
        return gmst;
    }

    public static double lstHours(double jd, double lonDeg) {
        double lst = gmstHours(jd) + lonDeg / 15.0; // east +
        lst = lst % 24.0;
        if (lst < 0) lst += 24.0;
        return lst;
    }

    public static AltAz radecToAltAz(double raHours, double decDeg, double latDeg, double lonDeg, long unixMillis) {
        double jd = julianDayUtc(unixMillis);
        double lst = lstHours(jd, lonDeg);

        double Hdeg = (lst - raHours) * 15.0;
        Hdeg = normalizeDeg(Hdeg);

        double H = Math.toRadians(Hdeg);
        double dec = Math.toRadians(decDeg);
        double lat = Math.toRadians(latDeg);

        double sinAlt = Math.sin(dec)*Math.sin(lat) + Math.cos(dec)*Math.cos(lat)*Math.cos(H);
        double alt = Math.asin(sinAlt);

        double cosAz = (Math.sin(dec) - Math.sin(alt)*Math.sin(lat)) / (Math.cos(alt)*Math.cos(lat));
        cosAz = clamp(cosAz, -1.0, 1.0);

        double sinAz = -Math.cos(dec) * Math.sin(H) / Math.cos(alt);
        double az = Math.atan2(sinAz, cosAz);
        if (az < 0) az += 2.0*Math.PI;

        return new AltAz(Math.toDegrees(alt), Math.toDegrees(az));
    }

    // az: 0=N, 90=E. Map: +X East, +Y Up, -Z North (forward).
    public static float[] altAzToDirection(float altDeg, float azDeg) {
        double alt = Math.toRadians(altDeg);
        double az = Math.toRadians(azDeg);

        double east  = Math.cos(alt) * Math.sin(az);
        double north = Math.cos(alt) * Math.cos(az);
        double up    = Math.sin(alt);

        return new float[]{(float)east, (float)up, (float)(-north)};
    }

    public static final class AltAz {
        public final double altDeg;
        public final double azDeg;
        public AltAz(double altDeg, double azDeg) { this.altDeg = altDeg; this.azDeg = azDeg; }
    }

    private static double normalizeDeg(double d) {
        d = d % 360.0;
        if (d < 0) d += 360.0;
        return d;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}