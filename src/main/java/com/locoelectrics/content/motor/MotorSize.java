package com.locoelectrics.content.motor;

/**
 * Die drei Motorgroessen. Werte sind vorlaeufig und sollten spaeter in eine Config wandern.
 *
 * rpm        - Drehzahl, die der Motor erzeugt
 * suPerRpm   - Stress-Kapazitaet pro RPM (Gesamt = suPerRpm * rpm)
 * fePerTick  - FE-Verbrauch pro Tick im Betrieb
 */
public enum MotorSize {
    SMALL("motor_small", 64, 8, 64),
    MEDIUM("motor_medium", 128, 32, 512),
    LARGE("motor_large", 256, 64, 2048);

    private final String id;
    private final int rpm;
    private final int suPerRpm;
    private final int fePerTick;

    MotorSize(String id, int rpm, int suPerRpm, int fePerTick) {
        this.id = id;
        this.rpm = rpm;
        this.suPerRpm = suPerRpm;
        this.fePerTick = fePerTick;
    }

    public String id() { return id; }
    public int rpm() { return rpm; }
    public int suPerRpm() { return suPerRpm; }
    public int fePerTick() { return fePerTick; }
}
