package com.locoelectrics.content.motor;

import com.locoelectrics.LocoElectrics;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LocoElectrics.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + LocoElectrics.MOD_ID))
                    .icon(() -> new ItemStack(ModItems.MOTOR_MEDIUM.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.MOTOR_SMALL.get());
                        output.accept(ModItems.MOTOR_MEDIUM.get());
                        output.accept(ModItems.MOTOR_LARGE.get());
                        output.accept(ModItems.MODULAR_MOTOR.get());
                        output.accept(ModItems.BATTERY.get());
                        output.accept(ModItems.PANTOGRAPH_SMALL.get());
                        output.accept(ModItems.PANTOGRAPH_MEDIUM.get());
                        output.accept(ModItems.PANTOGRAPH_LARGE.get());
                        output.accept(ModItems.CATENARY_MAST.get());
                        output.accept(ModItems.CATENARY_HOLDER.get());
                        output.accept(ModItems.CATENARY_WIRE.get());
                    })
                    .build());
}
