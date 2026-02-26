package org.parrothat.picolarium;

public final class PlanetEphemeris {

    private PlanetEphemeris(){}

    public enum Kind { SUN, PLANET, DWARF, LOCAL }

    public static final class Body {
        public final String name, desc;
        public final Kind kind;
        Body(String name, String desc, Kind kind) {
            this.name = name; this.desc = desc; this.kind = kind;
        }
    }

    // Order matters (we compute by index)
    public static final Body[] BODIES = new Body[] {
            new Body("Sun", "Our star.", Kind.SUN),
            new Body("Mercury", "The closest planet to the Sun.", Kind.PLANET),
            new Body("Venus", "The brightest planet in the sky.", Kind.PLANET),
            new Body("Earth", "You're standing on it.", Kind.LOCAL),
            new Body("Mars", "The red planet.", Kind.PLANET),
            new Body("Jupiter", "The largest planet.", Kind.PLANET),
            new Body("Saturn", "A gas giant with rings.", Kind.PLANET),
            new Body("Uranus", "An ice giant.", Kind.PLANET),
            new Body("Neptune", "A distant ice giant.", Kind.PLANET),
            new Body("Pluto", "A dwarf planet in the Kuiper belt.", Kind.DWARF),
            new Body("Makemake", "A dwarf planet in the Kuiper belt.", Kind.DWARF),
    };

    public static final class RaDec {
        public final double raHours;
        public final double decDeg;
        RaDec(double raHours, double decDeg) { this.raHours = raHours; this.decDeg = decDeg; }
    }

    // Table 2a (3000 BC – 3000 AD)
    // a0, aDot, e0, eDot, I0, IDot, L0, LDot, varpi0, varpiDot, Omega0, OmegaDot
    private static final double[][] T2A = new double[][]{
            // Mercury
            {0.38709843, 0.00000000, 0.20563661, 0.00002123, 7.00559432, -0.00590158,
                    252.25166724, 149472.67486623, 77.45771895, 0.15940013, 48.33961819, -0.12214182},
            // Venus
            {0.72332102, -0.00000026, 0.00676399, -0.00005107, 3.39777545, 0.00043494,
                    181.97970850, 58517.81560260, 131.76755713, 0.05679648, 76.67261496, -0.27274174},
            // EM Bary (Earth)
            {1.00000018, -0.00000003, 0.01673163, -0.00003661, -0.00054346, -0.01337178,
                    100.46691572, 35999.37306329, 102.93005885, 0.31795260, -5.11260389, -0.24123856},
            // Mars
            {1.52371243, 0.00000097, 0.09336511, 0.00009149, 1.85181869, -0.00724757,
                    -4.56813164, 19140.29934243, -23.91744784, 0.45223625, 49.71320984, -0.26852431},
            // Jupiter
            {5.20248019, -0.00002864, 0.04853590, 0.00018026, 1.29861416, -0.00322699,
                    34.33479152, 3034.90371757, 14.27495244, 0.18199196, 100.29282654, 0.13024619},
            // Saturn
            {9.54149883, -0.00003065, 0.05550825, -0.00032044, 2.49424102, 0.00451969,
                    50.07571329, 1222.11494724, 92.86136063, 0.54179478, 113.63998702, -0.25015002},
            // Uranus
            {19.18797948, -0.00020455, 0.04685740, -0.00001550, 0.77298127, -0.00180155,
                    314.20276625, 428.49512595, 172.43404441, 0.09266985, 73.96250215, 0.05739699},
            // Neptune
            {30.06952752, 0.00006447, 0.00895439, 0.00000818, 1.77005520, 0.00022400,
                    304.22289287, 218.46515314, 46.68158724, 0.01009938, 131.78635853, -0.00606302},
    };

    // Table 2b correction terms for M (Jupiter..Neptune): b, c, s, f
    private static final double[][] T2B = new double[][]{
            // Jupiter
            {-0.00012452, 0.06064060, -0.35635438, 38.35125000},
            // Saturn
            { 0.00025899,-0.13434469,  0.87320147, 38.35125000},
            // Uranus
            { 0.00058331,-0.97731848,  0.17689245,  7.67025000},
            // Neptune
            {-0.00041348, 0.68346318, -0.10162547,  7.67025000},
    };

    // Simple Kepler dwarfs (same approach as before)
    private static final KeplerBody PLUTO = new KeplerBody(
            39.4821, 0.24883, 17.14001, 110.30, 113.76, 0.003973966, jdFromYmd(1990, 1, 13)
    );
    private static final KeplerBody MAKEMAKE = new KeplerBody(
            45.4307, 0.161250, 28.98347, 79.6194, 294.835, 0.00321870, jdFromYmd(1879, 8, 16)
    );

    private static final class KeplerBody {
        final double a, e, iDeg, nodeDeg, argPeriDeg, nDegPerDay, tpJd;
        KeplerBody(double a, double e, double iDeg, double nodeDeg, double argPeriDeg,
                   double nDegPerDay, double tpJd) {
            this.a=a; this.e=e; this.iDeg=iDeg; this.nodeDeg=nodeDeg; this.argPeriDeg=argPeriDeg;
            this.nDegPerDay=nDegPerDay; this.tpJd=tpJd;
        }
    }

    public static RaDec[] computeRaDecAll(double jdUtc) {
        // Earth heliocentric ecliptic
        Vec3 earthHelio = t2aHeliocentricEcliptic(jdUtc, 2);

        RaDec[] out = new RaDec[BODIES.length];

        // Sun geocentric
        out[0] = eclToRaDec(new Vec3(-earthHelio.x, -earthHelio.y, -earthHelio.z));
        // Mercury
        out[1] = eclToRaDec(t2aHeliocentricEcliptic(jdUtc, 0).minus(earthHelio));
        // Venus
        out[2] = eclToRaDec(t2aHeliocentricEcliptic(jdUtc, 1).minus(earthHelio));
        // Earth (LOCAL marker): NaN signals “special handling”
        out[3] = new RaDec(Double.NaN, Double.NaN);
        // Mars
        out[4] = eclToRaDec(t2aHeliocentricEcliptic(jdUtc, 3).minus(earthHelio));
        // Jupiter (idx 4 in T2A)
        out[5] = eclToRaDec(t2aHeliocentricEcliptic(jdUtc, 4).minus(earthHelio));
        // Saturn
        out[6] = eclToRaDec(t2aHeliocentricEcliptic(jdUtc, 5).minus(earthHelio));
        // Uranus
        out[7] = eclToRaDec(t2aHeliocentricEcliptic(jdUtc, 6).minus(earthHelio));
        // Neptune
        out[8] = eclToRaDec(t2aHeliocentricEcliptic(jdUtc, 7).minus(earthHelio));

        // Pluto/Makemake: Kepler heliocentric then geocentric
        out[9]  = eclToRaDec(keplerHeliocentricEcliptic(jdUtc, PLUTO).minus(earthHelio));
        out[10] = eclToRaDec(keplerHeliocentricEcliptic(jdUtc, MAKEMAKE).minus(earthHelio));

        return out;
    }

    private static Vec3 t2aHeliocentricEcliptic(double jdUtc, int idx) {
        double T = (jdUtc - 2451545.0) / 36525.0;

        double[] e = T2A[idx];

        double a = e[0] + e[1]*T;
        double ecc = e[2] + e[3]*T;
        double Ideg = e[4] + e[5]*T;
        double Ldeg = e[6] + e[7]*T;
        double varpiDeg = e[8] + e[9]*T;
        double OmegaDeg = e[10] + e[11]*T;

        double omegaDeg = varpiDeg - OmegaDeg;

        // M = L - varpi + bT^2 + c cos(fT) + s sin(fT) (only Jupiter..Neptune) :contentReference[oaicite:2]{index=2}
        double Mdeg = Ldeg - varpiDeg;

        // idx mapping for outer correction: Jupiter idx=4, Saturn=5, Uranus=6, Neptune=7 in T2A
        if (idx >= 4 && idx <= 7) {
            double[] corr = T2B[idx - 4];
            double b = corr[0], c = corr[1], s = corr[2], f = corr[3];
            double arg = Math.toRadians(f * T);
            Mdeg = Mdeg + b*T*T + c*Math.cos(arg) + s*Math.sin(arg);
        }

        Mdeg = wrap180(Mdeg);

        double I = Math.toRadians(Ideg);
        double L = Math.toRadians(Ldeg);
        double Omega = Math.toRadians(OmegaDeg);
        double omega = Math.toRadians(omegaDeg);
        double M = Math.toRadians(Mdeg);

        double E = solveKepler(M, ecc);

        double xPrime = a * (Math.cos(E) - ecc);
        double yPrime = a * (Math.sqrt(1.0 - ecc*ecc) * Math.sin(E));

        double cosw = Math.cos(omega), sinw = Math.sin(omega);
        double cosO = Math.cos(Omega), sinO = Math.sin(Omega);
        double cosI = Math.cos(I),     sinI = Math.sin(I);

        double x = (cosw*cosO - sinw*sinO*cosI) * xPrime + (-sinw*cosO - cosw*sinO*cosI) * yPrime;
        double y = (cosw*sinO + sinw*cosO*cosI) * xPrime + (-sinw*sinO + cosw*cosO*cosI) * yPrime;
        double z = (sinw*sinI) * xPrime + (cosw*sinI) * yPrime;

        return new Vec3(x, y, z);
    }

    private static Vec3 keplerHeliocentricEcliptic(double jdUtc, KeplerBody b) {
        double days = jdUtc - b.tpJd;
        double Mdeg = (b.nDegPerDay * days) % 360.0;
        if (Mdeg < 0) Mdeg += 360.0;

        double M = Math.toRadians(Mdeg);
        double E = solveKepler(M, b.e);

        double xPrime = b.a * (Math.cos(E) - b.e);
        double yPrime = b.a * (Math.sqrt(1.0 - b.e*b.e) * Math.sin(E));

        double I = Math.toRadians(b.iDeg);
        double Omega = Math.toRadians(b.nodeDeg);
        double omega = Math.toRadians(b.argPeriDeg);

        double cosw = Math.cos(omega), sinw = Math.sin(omega);
        double cosO = Math.cos(Omega), sinO = Math.sin(Omega);
        double cosI = Math.cos(I),     sinI = Math.sin(I);

        double x = (cosw*cosO - sinw*sinO*cosI) * xPrime + (-sinw*cosO - cosw*sinO*cosI) * yPrime;
        double y = (cosw*sinO + sinw*cosO*cosI) * xPrime + (-sinw*sinO + cosw*cosO*cosI) * yPrime;
        double z = (sinw*sinI) * xPrime + (cosw*sinI) * yPrime;

        return new Vec3(x, y, z);
    }

    private static RaDec eclToRaDec(Vec3 ecl) {
        double eps = Math.toRadians(23.43928);

        double x = ecl.x;
        double y = Math.cos(eps) * ecl.y - Math.sin(eps) * ecl.z;
        double z = Math.sin(eps) * ecl.y + Math.cos(eps) * ecl.z;

        double ra = Math.atan2(y, x);
        if (ra < 0) ra += 2.0*Math.PI;

        double rxy = Math.sqrt(x*x + y*y);
        double dec = Math.atan2(z, rxy);

        return new RaDec(Math.toDegrees(ra)/15.0, Math.toDegrees(dec));
    }

    private static double solveKepler(double M, double e) {
        double E = M + e * Math.sin(M);
        for (int k = 0; k < 8; k++) {
            double f = E - e * Math.sin(E) - M;
            double fp = 1.0 - e * Math.cos(E);
            E = E - f / fp;
        }
        return E;
    }

    private static double wrap180(double deg) {
        deg = deg % 360.0;
        if (deg > 180.0) deg -= 360.0;
        if (deg < -180.0) deg += 360.0;
        return deg;
    }

    private static double jdFromYmd(int y, int m, int d) {
        int a = (14 - m) / 12;
        int yy = y + 4800 - a;
        int mm = m + 12*a - 3;
        int jdn = d + (153*mm + 2)/5 + 365*yy + yy/4 - yy/100 + yy/400 - 32045;
        return jdn - 0.5;
    }

    private static final class Vec3 {
        final double x,y,z;
        Vec3(double x,double y,double z){this.x=x; this.y=y; this.z=z;}
        Vec3 minus(Vec3 o){ return new Vec3(x-o.x, y-o.y, z-o.z); }
    }
}