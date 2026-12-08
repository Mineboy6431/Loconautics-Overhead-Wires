package com.locoelectrics.content.motor;

import com.locoelectrics.LocoElectrics;
import com.locoelectrics.content.battery.BatteryBlockEntity;
import com.locoelectrics.content.catenary.WireHolderBlockEntity;
import com.locoelectrics.content.modular.ModularMotorBlockEntity;
import com.locoelectrics.content.pantograph.PantographBlockEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, LocoElectrics.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MotorBlockEntity>> MOTOR =
            BLOCK_ENTITIES.register("motor", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new MotorBlockEntity(ModBlockEntities.MOTOR.get(), pos, state),
                    ModBlocks.MOTOR_SMALL.get(),
                    ModBlocks.MOTOR_MEDIUM.get(),
                    ModBlocks.MOTOR_LARGE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ModularMotorBlockEntity>> MODULAR_MOTOR =
            BLOCK_ENTITIES.register("modular_motor", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new ModularMotorBlockEntity(ModBlockEntities.MODULAR_MOTOR.get(), pos, state),
                    ModBlocks.MODULAR_MOTOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WireHolderBlockEntity>> WIRE_HOLDER =
            BLOCK_ENTITIES.register("wire_holder", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new WireHolderBlockEntity(ModBlockEntities.WIRE_HOLDER.get(), pos, state),
                    ModBlocks.CATENARY_HOLDER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PantographBlockEntity>> PANTOGRAPH =
            BLOCK_ENTITIES.register("pantograph", () -> BlockEntityType.Builder.of(
                    PantographBlockEntity::new,
                    ModBlocks.PANTOGRAPH_SMALL.get(),
                    ModBlocks.PANTOGRAPH_MEDIUM.get(),
                    ModBlocks.PANTOGRAPH_LARGE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BatteryBlockEntity>> BATTERY =
            BLOCK_ENTITIES.register("battery", () -> BlockEntityType.Builder.of(
                    BatteryBlockEntity::new,
                    ModBlocks.BATTERY.get()).build(null));
}
