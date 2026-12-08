package com.locoelectrics.content.battery;

/** Werte pro Block der Multiblock-Batterie. Vorlaeufig, spaeter in eine Config verschieben. */
public final class BatteryStats {
    public static final int MAX_SQUARE = 3;
    public static final int MAX_LENGTH = 9;

    /** Kapazitaet pro Block in FE (3x3x9 = 81 Bloecke = 324 Mio. FE, passt in ein int). */
    public static final int CAPACITY_PER_BLOCK = 4_000_000;
    /** Maximale Ein- und Ausgabe pro Block und Tick in FE. */
    public static final int TRANSFER_PER_BLOCK = 5_000;
    /** Abstand der Ausgabe-/Anzeige-Updates in Ticks. */
    public static final int INTERVAL = 5;

    private BatteryStats() {}
}
