package com.locoelectrics.content.pantograph;

/**
 * Die drei Stromabnehmer-Groessen. Die Groessen unterscheiden sich nur optisch und in der
 * Reichweite (Arbeitshoehe ueber der Sockelplatte), nicht in der Leistung.
 */
public enum PantographSize {
    SMALL("pantograph_small", 1.5, 0.45, 0.040, 1, 0.44, 0.10),
    MEDIUM("pantograph_medium", 2.2, 0.60, 0.050, 2, 0.44, 0.14),
    LARGE("pantograph_large", 3.0, 0.93, 0.065, 2, 0.75, 0.30);

    /** Hoehe des zusammengeklappten Kopfes ueber der Sockelplatte. */
    public static final double MIN_HEIGHT = 0.18;
    /** x-Position (in Fahrtrichtung) des Drehpunkts relativ zur Blockmitte. */
    public static final double PIVOT_X = -0.45;
    /** Versatz des Kopfes in Fahrtrichtung gegenueber dem Drehpunkt. */
    public static final double HEAD_OFFSET = 0.12;
    /** Dicke der Schleifleiste ueber der Kopfmitte. */
    public static final double STRIP_TOP = 0.055;

    private final String id;
    private final double reach;
    private final double halfWidth;
    private final double armThickness;
    private final int barPairs;
    private final double baseHalfWidth;
    private final double frameSpacing;

    PantographSize(String id, double reach, double halfWidth, double armThickness, int barPairs,
                   double baseHalfWidth, double frameSpacing) {
        this.id = id;
        this.reach = reach;
        this.halfWidth = halfWidth;
        this.armThickness = armThickness;
        this.barPairs = barPairs;
        this.baseHalfWidth = baseHalfWidth;
        this.frameSpacing = frameSpacing;
    }

    public String id() { return id; }
    public double reach() { return reach; }
    public double halfWidth() { return halfWidth; }
    public double armThickness() { return armThickness; }
    public int barPairs() { return barPairs; }
    /** Halbe Breite der Sockelplatte (quer zur Fahrtrichtung). */
    public double baseHalfWidth() { return baseHalfWidth; }
    /** Abstand der beiden Rahmenholme von der Mitte. */
    public double frameSpacing() { return frameSpacing; }
    public double armLength() { return reach * 0.55; }

    /** Gelenkpositionen in der Seitenansicht (x vorwaerts, y aufwaerts), Ursprung = Drehpunkt-Boden. */
    public record Pose(double pivotX, double headX, double headY, double kneeX, double kneeY) {}

    public Pose pose(float extension) {
        float e = Math.max(0f, Math.min(1f, extension));
        e = e * e * (3 - 2 * e); // weiches Aus-/Einfahren
        double h = MIN_HEIGHT + (reach - MIN_HEIGHT) * e;
        double hx = PIVOT_X + HEAD_OFFSET;
        double dx = HEAD_OFFSET;
        double d = Math.sqrt(dx * dx + h * h);
        double a = armLength();
        double offset = Math.sqrt(Math.max(0, a * a - d * d / 4));
        // Normale zur Strecke Drehpunkt-Kopf, nach vorn zeigend: Knie knickt in Fahrtrichtung ab
        double nx = h / d;
        double ny = -dx / d;
        double kx = PIVOT_X + dx / 2 + nx * offset;
        double ky = h / 2 + ny * offset;
        return new Pose(PIVOT_X, hx, h, kx, ky);
    }
}
