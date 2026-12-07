package com.locoelectrics.content.catenary;

import net.minecraft.world.phys.Vec3;

/**
 * Geometrie einer Oberleitung zwischen zwei Haltern: ein fast gerader Fahrdraht, darueber ein
 * durchhaengendes Tragseil, dazwischen senkrechte Haenger. Am Mast ist der Abstand gross,
 * in Feldmitte klein - wie bei echten Kettenfahrleitungen.
 */
public final class CatenaryGeometry {
    public static final double SUPPORT_CLEARANCE = 0.9;
    public static final double MID_CLEARANCE = 0.25;
    public static final double CONTACT_SAG_PER_BLOCK = 0.004;
    public static final double DROPPER_SPACING = 2.5;

    private CatenaryGeometry() {}

    public static Vec3 contactAt(Vec3 a, Vec3 b, double t) {
        double sag = CONTACT_SAG_PER_BLOCK * a.distanceTo(b) * 4 * t * (1 - t);
        return a.lerp(b, t).subtract(0, sag, 0);
    }

    public static Vec3 messengerAt(Vec3 a, Vec3 b, double t) {
        double sag = (SUPPORT_CLEARANCE - MID_CLEARANCE) + CONTACT_SAG_PER_BLOCK * a.distanceTo(b);
        return a.lerp(b, t).subtract(0, sag * 4 * t * (1 - t), 0);
    }

    public static int droppers(double length) {
        return Math.max(0, (int) Math.floor(length / DROPPER_SPACING) - 1);
    }

    private static double clamp01(double v) {
        return v < 0 ? 0 : Math.min(v, 1);
    }

    /** Kuerzester Abstand zweier Strecken (Ericson, Real-Time Collision Detection). */
    public static double segmentDistance(Vec3 p1, Vec3 q1, Vec3 p2, Vec3 q2) {
        final double eps = 1.0E-9;
        Vec3 d1 = q1.subtract(p1);
        Vec3 d2 = q2.subtract(p2);
        Vec3 r = p1.subtract(p2);
        double a = d1.dot(d1);
        double e = d2.dot(d2);
        double f = d2.dot(r);
        double s;
        double t;
        if (a <= eps && e <= eps) return r.length();
        if (a <= eps) {
            s = 0;
            t = clamp01(f / e);
        } else {
            double c = d1.dot(r);
            if (e <= eps) {
                t = 0;
                s = clamp01(-c / a);
            } else {
                double b = d1.dot(d2);
                double denom = a * e - b * b;
                s = denom > eps ? clamp01((b * f - c * e) / denom) : 0;
                t = (b * s + f) / e;
                if (t < 0) {
                    t = 0;
                    s = clamp01(-c / a);
                } else if (t > 1) {
                    t = 1;
                    s = clamp01((b - c) / a);
                }
            }
        }
        return p1.add(d1.scale(s)).distanceTo(p2.add(d2.scale(t)));
    }
}
