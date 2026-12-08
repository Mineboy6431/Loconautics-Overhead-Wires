package com.locoelectrics.content.motor;

import com.locoelectrics.LocoElectrics;
import com.locoelectrics.content.battery.BatteryBlock;
import com.locoelectrics.content.catenary.CatenaryMastBlock;
import com.locoelectrics.content.catenary.WireHolderBlock;
import com.locoelectrics.content.modular.ModularMotorBlock;
import com.locoelectrics.content.pantograph.PantographBlock;
import com.locoelectrics.content.pantograph.PantographSize;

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

    public static final DeferredBlock<ModularMotorBlock> MODULAR_MOTOR = BLOCKS.register("modular_motor",
            () -> new ModularMotorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(2.5f, 5.0f)
                .sound(SoundType.METAL)
                .noOcclusion()
                .requiresCorrectToolForDrops();
    }

    public static final DeferredBlock<BatteryBlock> BATTERY =
            BLOCKS.register("battery", () -> new BatteryBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<CatenaryMastBlock> CATENARY_MAST =
            BLOCKS.register("catenary_mast", () -> new CatenaryMastBlock(metal()));
    public static final DeferredBlock<WireHolderBlock> CATENARY_HOLDER =
            BLOCKS.register("catenary_holder", () -> new WireHolderBlock(metal()));

    public static final DeferredBlock<PantographBlock> PANTOGRAPH_SMALL = registerPantograph(PantographSize.SMALL);
    public static final DeferredBlock<PantographBlock> PANTOGRAPH_MEDIUM = registerPantograph(PantographSize.MEDIUM);
    public static final DeferredBlock<PantographBlock> PANTOGRAPH_LARGE = registerPantograph(PantographSize.LARGE);

    private static DeferredBlock<PantographBlock> registerPantograph(PantographSize size) {
        return BLOCKS.register(size.id(), () -> new PantographBlock(metal(), size));
    }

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
