package com.locoelectrics.client;

import com.locoelectrics.content.pantograph.PantographBlock;
import com.locoelectrics.content.pantograph.PantographBlockEntity;
import com.locoelectrics.content.pantograph.PantographSize;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Einholm-Stromabnehmer: Drehpunkt, Unterarm, Knie, Oberarm und Schleifstueck mit Kohleleiste.
 * Die Ausfahrhoehe wird aus der (interpolierten) Ausfahrung berechnet, so faehrt der Arm sichtbar ein.
 */
public class PantographRenderer implements BlockEntityRenderer<PantographBlockEntity> {

    public PantographRenderer(BlockEntityRendererProvider.Context context) {}

    public net.minecraft.world.phys.AABB getRenderBoundingBox(PantographBlockEntity be) {
        return be.getRenderBoundingBox();
    }

    @Override
    public boolean shouldRenderOffScreen(PantographBlockEntity be) {
        return true;
    }

    @Override
    public void render(PantographBlockEntity be, float partialTick, PoseStack ps, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof PantographBlock block)) return;
        PantographSize size = block.getSize();
        Direction facing = state.getValue(PantographBlock.FACING);

        float ext = Mth.lerp(partialTick, be.getLastExtension(), be.getExtension());
        PantographSize.Pose pose = size.pose(ext);
        VertexConsumer vc = buffer.getBuffer(RenderType.debugQuads());
        float shade = ShapeDrawer.lightFactor(packedLight);

        ps.pushPose();
        ps.translate(0.5, PantographBlock.BASE_HEIGHT, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(PantographBlock.yaw(facing)));

        double t = size.armThickness();
        double spacing = size.frameSpacing();
        double hw = size.halfWidth();

        // Drehpunkt-Lager quer ueber dem Sockel
        var m = ps.last().pose();
        double bracket = size.baseHalfWidth() * 0.9;
        ShapeDrawer.box(vc, m, pose.pivotX() - 0.05, 0, -bracket, pose.pivotX() + 0.05, 0.10, bracket, 60, 62, 66, shade);

        for (int i = 0; i < size.barPairs(); i++) {
            double z = (i == 0 ? 1 : -1) * spacing;
            if (size.barPairs() == 1 && i == 0) {
                bar(vc, ps, pose.pivotX(), 0.05, pose.kneeX(), pose.kneeY(), 0, t, 70, 72, 78, shade);
                bar(vc, ps, pose.kneeX(), pose.kneeY(), pose.headX(), pose.headY(), 0, t * 0.85, 85, 87, 92, shade);
            } else {
                bar(vc, ps, pose.pivotX(), 0.05, pose.kneeX(), pose.kneeY(), z, t, 70, 72, 78, shade);
                bar(vc, ps, pose.kneeX(), pose.kneeY(), pose.headX(), pose.headY(), z, t * 0.85, 85, 87, 92, shade);
            }
        }

        // Kniegelenk als Querstange
        m = ps.last().pose();
        double kz = size.barPairs() == 1 ? 0.05 : spacing + 0.02;
        ShapeDrawer.box(vc, m, pose.kneeX() - 0.03, pose.kneeY() - 0.03, -kz, pose.kneeX() + 0.03, pose.kneeY() + 0.03, kz, 55, 57, 60, shade);

        // Schleifstueck: Querbalken mit Kohleleiste obendrauf
        ShapeDrawer.box(vc, m, pose.headX() - 0.07, pose.headY() - 0.025, -hw, pose.headX() + 0.07, pose.headY() + 0.025, hw, 95, 98, 104, shade);
        ShapeDrawer.box(vc, m, pose.headX() - 0.035, pose.headY() + 0.025, -hw * 0.92, pose.headX() + 0.035, PantographSize.STRIP_TOP + pose.headY(), hw * 0.92, 28, 28, 30, shade);
        // abgewinkelte Enden ("Hoerner")
        ShapeDrawer.box(vc, m, pose.headX() - 0.06, pose.headY() - 0.02, -hw - 0.07, pose.headX() + 0.06, pose.headY() + 0.04, -hw, 95, 98, 104, shade);
        ShapeDrawer.box(vc, m, pose.headX() - 0.06, pose.headY() - 0.02, hw, pose.headX() + 0.06, pose.headY() + 0.04, hw + 0.07, 95, 98, 104, shade);

        ps.popPose();
    }

    private static void bar(VertexConsumer vc, PoseStack ps, double x0, double y0, double x1, double y1, double z,
                            double thickness, int r, int g, int b, float shade) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double length = Math.sqrt(dx * dx + dy * dy);
        ps.pushPose();
        ps.translate(x0, y0, z);
        ps.mulPose(Axis.ZP.rotation((float) Math.atan2(dy, dx)));
        ShapeDrawer.box(vc, ps.last().pose(), 0, -thickness / 2, -thickness / 2, length, thickness / 2, thickness / 2, r, g, b, shade);
        ps.popPose();
    }
}
