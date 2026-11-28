package com.walhay.gregifiedenergistics;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.walhay.gregifiedenergistics.assembly.AssemblyLineBus;
import com.walhay.gregifiedenergistics.assembly.OpticalAssemblyLineBus;
import net.minecraft.network.chat.Component;

import static com.gregtechceu.gtceu.api.GTValues.LuV;
import static com.gregtechceu.gtceu.api.GTValues.ZPM;
import static com.walhay.gregifiedenergistics.GregifiedEnergisticsMod.REGISTRATE;

public final class GregifiedEnergisticsMachines {

    public static MachineDefinition ME_ASSEMBLY_LINE_BUS;
    public static MachineDefinition ME_ASSEMBLY_LINE_OPTICAL_BUS;

    private GregifiedEnergisticsMachines() {}

    public static void register(GTCEuAPI.RegisterEvent<?, MachineDefinition> event) {
        ME_ASSEMBLY_LINE_BUS = REGISTRATE
                .machine("me_assembly_line_bus", AssemblyLineBus::new)
                .tier(LuV)
                .rotationState(RotationState.ALL)
                .abilities(PartAbility.DATA_ACCESS)
                .colorOverlayTieredHullModel("me_assembly_line_bus")
                .langValue("ME Assembly Line Bus")
                .tooltips(Component.translatable("gregifiedenergistics.bus.tooltip"))
                .register();

        ME_ASSEMBLY_LINE_OPTICAL_BUS = REGISTRATE
                .machine("me_assembly_line_optical_bus", OpticalAssemblyLineBus::new)
                .tier(ZPM)
                .rotationState(RotationState.ALL)
                .abilities(PartAbility.OPTICAL_DATA_RECEPTION)
                .colorOverlayTieredHullModel("me_assembly_line_optical_bus")
                .langValue("ME Assembly Line Optical Bus")
                .tooltips(Component.translatable("gregifiedenergistics.optical_bus.tooltip"))
                .register();
    }
}
