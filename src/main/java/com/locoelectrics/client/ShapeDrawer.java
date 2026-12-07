package com.locoelectrics.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Kleine Helfer zum Zeichnen von Quadern und Draehten aus Quads (ohne Texturen, mit einfacher Schattierung). */
final class ShapeDrawer {
    private ShapeDrawer() {}

    static float lightFactor(int packedLight) {
        float f = Math.max(LightTexture.block(packedLight), LightTexture.sky(packedLight)) / 15f;
        return 0.3f + 0.7f * f;
    }

    private static int c(int v, float shade) {
        return Math.max(0, Math.min(255, (int) (v * shade)));
    }

    private static void v(VertexConsumer vc, Matrix4f m, double x, double y, double z, int r, int g, int b) {
        vc.addVertex(m, (float) x, (float) y, (float) z).setColor(r, g, b, 255);
    }

    static void quad(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 cc, Vec3 d, int r, int g, int bl, float shade) {
        int rr = c(r, shade);
        int gg = c(g, shade);
        int bb = c(bl, shade);
        v(vc, m, a.x, a.y, a.z, rr, gg, bb);
        v(vc, m, b.x, b.y, b.z, rr, gg, bb);
        v(vc, m, cc.x, cc.y, cc.z, rr, gg, bb);
        v(vc, m, d.x, d.y, d.z, rr, gg, bb);
    }

    /** Draht als Band aus zwei sich kreuzenden Quads (von jeder Seite sichtbar). */
    static void wire(VertexConsumer vc, Matrix4f m, Vec3 p0, Vec3 p1, double halfWidth, int r, int g, int b, float shade) {
        Vec3 dir = p1.subtract(p0);
        if (dir.lengthSqr() < 1.0E-8) return;
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-8) side = new Vec3(1, 0, 0);
        side = side.normalize().scale(halfWidth);
        Vec3 up = side.cross(dir).normalize().scale(halfWidth);

        quad(vc, m, p0.add(side), p0.subtract(side), p1.subtract(side), p1.add(side), r, g, b, shade);
        quad(vc, m, p0.add(up), p0.subtract(up), p1.subtract(up), p1.add(up), r, g, b, shade * 0.9f);
    }

    static void box(VertexConsumer vc, Matrix4f m, double x0, double y0, double z0, double x1, double y1, double z1,
                    int r, int g, int b, float shade) {
        Vec3 a = new Vec3(x0, y0, z0);
        Vec3 bb = new Vec3(x1, y0, z0);
        Vec3 cc = new Vec3(x1, y0, z1);
        Vec3 d = new Vec3(x0, y0, z1);
        Vec3 e = new Vec3(x0, y1, z0);
        Vec3 f = new Vec3(x1, y1, z0);
        Vec3 gg = new Vec3(x1, y1, z1);
        Vec3 h = new Vec3(x0, y1, z1);
        quad(vc, m, e, f, gg, h, r, g, b, shade);          // oben
        quad(vc, m, a, bb, cc, d, r, g, b, shade * 0.5f);  // unten
        quad(vc, m, a, bb, f, e, r, g, b, shade * 0.8f);   // z0
        quad(vc, m, d, cc, gg, h, r, g, b, shade * 0.8f);  // z1
        quad(vc, m, a, d, h, e, r, g, b, shade * 0.65f);   // x0
        quad(vc, m, bb, cc, gg, f, r, g, b, shade * 0.65f); // x1
    }
}
