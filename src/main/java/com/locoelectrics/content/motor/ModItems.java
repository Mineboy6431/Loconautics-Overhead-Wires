package com.locoelectrics.content.motor;

import com.locoelectrics.LocoElectrics;
import com.locoelectrics.content.catenary.CatenaryWireItem;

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

    public static final DeferredItem<BlockItem> CATENARY_MAST =
            ITEMS.register("catenary_mast", () -> new BlockItem(ModBlocks.CATENARY_MAST.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> CATENARY_HOLDER =
            ITEMS.register("catenary_holder", () -> new BlockItem(ModBlocks.CATENARY_HOLDER.get(), new Item.Properties()));
    public static final DeferredItem<CatenaryWireItem> CATENARY_WIRE =
            ITEMS.register("catenary_wire", () -> new CatenaryWireItem(new Item.Properties()));
    public static final DeferredItem<BlockItem> PANTOGRAPH_SMALL =
            ITEMS.register("pantograph_small", () -> new BlockItem(ModBlocks.PANTOGRAPH_SMALL.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> PANTOGRAPH_MEDIUM =
            ITEMS.register("pantograph_medium", () -> new BlockItem(ModBlocks.PANTOGRAPH_MEDIUM.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> PANTOGRAPH_LARGE =
            ITEMS.register("pantograph_large", () -> new BlockItem(ModBlocks.PANTOGRAPH_LARGE.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> BATTERY =
            ITEMS.register("battery", () -> new BlockItem(ModBlocks.BATTERY.get(), new Item.Properties()));
}
