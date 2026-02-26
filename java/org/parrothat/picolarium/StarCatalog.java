package org.parrothat.picolarium;

public final class StarCatalog {

    private StarCatalog(){}

    public static final class Star {
        public final String name, desc;
        public final float raHours, decDeg, mag;
        public final float r, g, b; // label + dot color
        public Star(String name, String desc, float raHours, float decDeg, float mag, float r, float g, float b) {
            this.name = name; this.desc = desc;
            this.raHours = raHours; this.decDeg = decDeg; this.mag = mag;
            this.r = r; this.g = g; this.b = b;
        }
    }

    public static final Star[] STARS = new Star[] {
            new Star("Sirius", "The brightest star in the night sky.", 6.7525f,  -16.7161f, -1.46f, 0.85f, 0.90f, 1.00f),
            new Star("Canopus", "A bright giant star in Carina.",       6.3992f,  -52.6957f, -0.74f, 1.00f, 0.95f, 0.85f),
            new Star("Arcturus", "An orange giant in Boötes.",         14.2610f,   19.1825f, -0.05f, 1.00f, 0.80f, 0.55f),
            new Star("Vega", "A bright star in Lyra.",                 18.6156f,   38.7837f,  0.03f, 0.80f, 0.88f, 1.00f),
            new Star("Capella", "A bright star system in Auriga.",      5.2782f,   45.9979f,  0.08f, 1.00f, 0.95f, 0.70f),
            new Star("Rigel", "A blue supergiant in Orion.",            5.2423f,   -8.2016f,  0.12f, 0.75f, 0.85f, 1.00f),
            new Star("Procyon", "A bright star in Canis Minor.",        7.6550f,    5.2250f,  0.38f, 0.95f, 0.95f, 1.00f),
            new Star("Betelgeuse", "A red supergiant in Orion.",        5.9195f,    7.4070f,  0.42f, 1.00f, 0.60f, 0.45f),
            new Star("Altair", "One corner of the Summer Triangle.",   19.8464f,    8.8683f,  0.77f, 0.90f, 0.93f, 1.00f),
            new Star("Aldebaran", "An orange giant in Taurus.",         4.5987f,   16.5093f,  0.85f, 1.00f, 0.78f, 0.50f),
            new Star("Spica", "A bright star in Virgo.",               13.4199f,  -11.1614f,  0.97f, 0.78f, 0.86f, 1.00f),
            new Star("Antares", "A red supergiant in Scorpius.",        16.4901f,  -26.4319f,  1.06f, 1.00f, 0.55f, 0.42f),
            new Star("Fomalhaut", "A bright star in Piscis Austrinus.",22.9608f,  -29.6222f,  1.16f, 0.95f, 0.95f, 1.00f),
            new Star("Deneb", "A distant supergiant in Cygnus.",        20.6905f,   45.2803f,  1.25f, 0.85f, 0.90f, 1.00f),
            new Star("Regulus", "A bright star in Leo.",               10.1395f,   11.9672f,  1.35f, 0.95f, 0.95f, 1.00f),
    };
}