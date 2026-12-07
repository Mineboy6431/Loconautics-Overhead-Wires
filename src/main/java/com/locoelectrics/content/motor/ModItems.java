package com.locoelectrics.content.motor;

import com.locoelectrics.LocoElectrics;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LocoElectrics.MOD_ID);

    public static final DeferredItem<BlockItem> MOTOR_SMALL =
            ITEMS.register("motor_small", () -> new BlockItem(ModBlocks.MOTOR_SMALL.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> MOTOR_MEDIUM =
            ITEMS.register("motor_medium", () -> new BlockItem(ModBlocks.MOTOR_MEDIUM.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> MOTOR_LARGE =
            ITEMS.register("motor_large", () -> new BlockItem(ModBlocks.MOTOR_LARGE.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> MODULAR_MOTOR =
            ITEMS.register("modular_motor", () -> new BlockItem(ModBlocks.MODULAR_MOTOR.get(), new Item.Properties()));
}
