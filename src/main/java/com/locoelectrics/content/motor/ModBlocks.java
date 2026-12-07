package com.locoelectrics.content.motor;

import com.locoelectrics.LocoElectrics;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(LocoElectrics.MOD_ID);

    public static final DeferredBlock<MotorBlock> MOTOR_SMALL = register(MotorSize.SMALL);
    public static final DeferredBlock<MotorBlock> MOTOR_MEDIUM = register(MotorSize.MEDIUM);
    public static final DeferredBlock<MotorBlock> MOTOR_LARGE = register(MotorSize.LARGE);

    private static DeferredBlock<MotorBlock> register(MotorSize size) {
        return BLOCKS.register(size.id(), () -> new MotorBlock(
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.METAL)
                        .strength(3.5f, 6.0f)
                        .sound(SoundType.METAL)
                        .requiresCorrectToolForDrops(),
                size));
    }
}
