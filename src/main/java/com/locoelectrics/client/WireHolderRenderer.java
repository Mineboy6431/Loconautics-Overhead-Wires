package com.locoelectrics.client;

import com.locoelectrics.content.catenary.CatenaryGeometry;
import com.locoelectrics.content.catenary.WireHolderBlock;
import com.locoelectrics.content.catenary.WireHolderBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Zeichnet Fahrdraht, Tragseil und Haenger fuer alle Verbindungen, die an diesem Halter "beginnen". */
public class WireHolderRenderer implements BlockEntityRenderer<WireHolderBlockEntity> {

    public WireHolderRenderer(BlockEntityRendererProvider.Context context) {}

    public net.minecraft.world.phys.AABB getRenderBoundingBox(WireHolderBlockEntity be) {
        return be.getRenderBoundingBox();
    }

    @Override
    public boolean shouldRenderOffScreen(WireHolderBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(WireHolderBlockEntity be, float partialTick, PoseStack ps, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        Level level = be.getLevel();
        if (level == null || be.getConnections().isEmpty()) return;

        BlockPos pos = be.getBlockPos();
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof WireHolderBlock)) return;

        VertexConsumer vc = buffer.getBuffer(RenderType.debugQuads());
        Matrix4f m = ps.last().pose();
        float shade = ShapeDrawer.lightFactor(packedLight);
        Vec3 origin = Vec3.atLowerCornerOf(pos);

        Vec3 aC = WireHolderBlock.contactAttach(pos, state).subtract(origin);
        Vec3 aM = WireHolderBlock.messengerAttach(pos, state).subtract(origin);

        for (BlockPos other : be.getConnections()) {
            if (pos.asLong() >= other.asLong()) continue;
            BlockState os = level.getBlockState(other);
            if (!(os.getBlock() instanceof WireHolderBlock)) continue;
            Vec3 bC = WireHolderBlock.contactAttach(other, os).subtract(origin);
            Vec3 bM = WireHolderBlock.messengerAttach(other, os).subtract(origin);
            drawSpan(vc, m, aC, bC, aM, bM, shade);
        }
    }

    private static void drawSpan(VertexConsumer vc, Matrix4f m, Vec3 aC, Vec3 bC, Vec3 aM, Vec3 bM, float shade) {
        double length = aC.distanceTo(bC);
        int segments = Math.max(2, (int) Math.ceil(length / 1.0));

        Vec3 prevC = aC;
        Vec3 prevM = aM;
        for (int i = 1; i <= segments; i++) {
            double t = (double) i / segments;
            Vec3 curC = CatenaryGeometry.contactAt(aC, bC, t);
            Vec3 curM = CatenaryGeometry.messengerAt(aM, bM, t);
            ShapeDrawer.wire(vc, m, prevC, curC, 0.022, 176, 106, 60, shade);  // Fahrdraht (Kupfer)
            ShapeDrawer.wire(vc, m, prevM, curM, 0.018, 135, 138, 145, shade); // Tragseil (Stahl)
            prevC = curC;
            prevM = curM;
        }

        int droppers = CatenaryGeometry.droppers(length);
        for (int i = 1; i <= droppers; i++) {
            double t = (double) i / (droppers + 1);
            ShapeDrawer.wire(vc, m, CatenaryGeometry.contactAt(aC, bC, t), CatenaryGeometry.messengerAt(aM, bM, t),
                    0.008, 150, 150, 155, shade);
        }
    }
}
