package com.locoelectrics.content.modular;

/**
 * Werte pro Block des modularen Motors. Vorlaeufig, spaeter in eine Config verschieben.
 * Gesamtleistung = Anzahl Bloecke * Wert.
 */
public final class ModularMotorStats {
    public static final int RPM = 128;
    /** Stress-Kapazitaet pro RPM und Block. */
    public static final int SU_PER_BLOCK = 16;
    /** FE-Verbrauch pro Tick und Block. */
    public static final int FE_PER_BLOCK = 128;

    private ModularMotorStats() {}
}
