package com.walhay.gregifiedenergistics;

import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;
import com.walhay.gregifiedenergistics.assembly.GeneratedAssemblyLinePattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import com.gregtechceu.gtceu.common.data.GTCreativeModeTabs;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

@Mod(GregifiedEnergisticsMod.MOD_ID)
public final class GregifiedEnergisticsMod {

    public static final String MOD_ID = "gregifiedenergistics";
    public static final GTRegistrate REGISTRATE = GTRegistrate.create(MOD_ID);

    public GregifiedEnergisticsMod() {
        REGISTRATE.registerRegistrate();
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        GeneratedAssemblyLinePattern.register(bus);
        bus.addGenericListener(MachineDefinition.class, GregifiedEnergisticsMachines::register);
        bus.addListener(this::addCreativeItems);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, GregifiedEnergisticsConfig.SPEC);
    }

    private void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTab() == GTCreativeModeTabs.MACHINE.get()) {
            event.accept(GregifiedEnergisticsMachines.ME_ASSEMBLY_LINE_BUS.asStack());
            event.accept(GregifiedEnergisticsMachines.ME_ASSEMBLY_LINE_OPTICAL_BUS.asStack());
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
