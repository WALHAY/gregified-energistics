package com.walhay.gregifiedenergistics;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.pattern.util.RelativeDirection;
import com.walhay.gregifiedenergistics.assembly.AssemblyLineBus;
import com.walhay.gregifiedenergistics.assembly.OpticalAssemblyLineBus;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.generators.ConfiguredModel;

import static com.gregtechceu.gtceu.api.GTValues.LuV;
import static com.gregtechceu.gtceu.api.GTValues.ZPM;
import static com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties.IS_FORMED;
import static com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties.IS_PAINTED;
import static com.gregtechceu.gtceu.common.data.models.GTMachineModels.colorOverlayHullModel;
import static com.gregtechceu.gtceu.common.data.models.GTMachineModels.tieredHullTextures;
import static com.walhay.gregifiedenergistics.GregifiedEnergisticsMod.REGISTRATE;
import static com.walhay.gregifiedenergistics.assembly.OpticalAssemblyLineBus.OPTICAL_PORT;

public final class GregifiedEnergisticsMachines {

    private static final ResourceLocation ME_OVERLAY = GTCEu.id("block/overlay/appeng/me_buffer_hatch");
    private static final ResourceLocation OPTICAL_OVERLAY = GregifiedEnergisticsMod.id("block/overlay/optical_port");

    public static MachineDefinition ME_ASSEMBLY_LINE_BUS;
    public static MachineDefinition ME_ASSEMBLY_LINE_OPTICAL_BUS;

    private GregifiedEnergisticsMachines() {}

    public static void register(GTCEuAPI.RegisterEvent<?, MachineDefinition> event) {
        ME_ASSEMBLY_LINE_BUS = REGISTRATE
                .machine("me_assembly_line_bus", AssemblyLineBus::new)
                .tier(LuV)
                .rotationState(RotationState.ALL)
                .abilities(PartAbility.DATA_ACCESS)
                .colorOverlayTieredHullModel(ME_OVERLAY)
                .langValue("ME Assembly Line Bus")
                .tooltips(Component.translatable("gregifiedenergistics.bus.tooltip"))
                .register();

        ME_ASSEMBLY_LINE_OPTICAL_BUS = REGISTRATE
                .machine("me_assembly_line_optical_bus", OpticalAssemblyLineBus::new)
                .tier(ZPM)
                .rotationState(RotationState.ALL)
                .abilities(PartAbility.OPTICAL_DATA_RECEPTION)
                .modelProperty(IS_FORMED, false)
                .modelProperty(IS_PAINTED, false)
                .modelProperty(OPTICAL_PORT, RelativeDirection.BACK)
                .model((context, provider, builder) -> {
                    var models = provider.models();
                    builder.forAllStatesExcept(state -> {
                        var hull = colorOverlayHullModel(ME_OVERLAY, null, null, state, models);
                        return ConfiguredModel.builder()
                                .modelFile(tieredHullTextures(hull, builder.getOwner().getTier()))
                                .build();
                    }, IS_FORMED, OPTICAL_PORT);
                    var optical = models.getExistingFile(OPTICAL_OVERLAY);
                    for (var side : OPTICAL_PORT.getPossibleValues()) {
                        Direction facing = side.global;
                        builder.part().modelFile(optical)
                                .rotationX(facing == Direction.DOWN ? 90 : facing == Direction.UP ? 270 : 0)
                                .rotationY(facing.getAxis().isVertical() ? 0 : ((int) facing.toYRot() + 180) % 360)
                                .addModel()
                                .condition(OPTICAL_PORT, side);
                    }
                    builder.addReplaceableTextures("bottom", "top", "side");
                })
                .langValue("ME Assembly Line Optical Bus")
                .tooltips(Component.translatable("gregifiedenergistics.optical_bus.tooltip"))
                .register();
    }
}
