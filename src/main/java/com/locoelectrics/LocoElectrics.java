package com.locoelectrics;

import com.locoelectrics.content.motor.ModBlockEntities;
import com.locoelectrics.content.motor.ModBlocks;
import com.locoelectrics.content.motor.ModItems;
import com.locoelectrics.content.motor.ModTabs;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

@Mod(LocoElectrics.MOD_ID)
public class LocoElectrics {
    public static final String MOD_ID = "locoelectrics";

    public LocoElectrics(IEventBus modBus) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModTabs.TABS.register(modBus);
        modBus.addListener(this::registerCapabilities);
    }

    /**
     * Strom wird ueber die NeoForge-FE-Capability angebunden. Jede Mod, die FE
     * (IEnergyStorage) in Nachbarbloecke schiebt, kann die Motoren versorgen.
     * Mods mit eigenem Netz (z. B. Power Grid / TFMG) bekommen spaeter Adapter in einem compat-Paket.
     */
    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.MOTOR.get(),
                (be, side) -> be.getEnergy());
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.MODULAR_MOTOR.get(),
                (be, side) -> be.getEnergy());
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.WIRE_HOLDER.get(),
                (be, side) -> be.getEnergy());
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.BATTERY.get(),
                (be, side) -> be.getEnergy());
        // Mastbloecke haben keine BlockEntity: sie leiten FE an den Halter oben am Mast weiter.
        event.registerBlock(
                Capabilities.EnergyStorage.BLOCK,
                (level, pos, state, be, side) -> new com.locoelectrics.content.catenary.MastEnergy(level, pos),
                ModBlocks.CATENARY_MAST.get());
    }
}
