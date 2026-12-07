package com.locoelectrics.content.motor;

import com.locoelectrics.LocoElectrics;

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
}
