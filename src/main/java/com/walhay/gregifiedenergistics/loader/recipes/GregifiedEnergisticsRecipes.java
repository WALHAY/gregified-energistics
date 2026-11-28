package com.walhay.gregifiedenergistics.loader.recipes;

import appeng.core.definitions.AEBlocks;
import com.gregtechceu.gtceu.data.recipe.CustomTags;
import com.walhay.gregifiedenergistics.GregifiedEnergisticsMod;
import net.minecraft.data.recipes.FinishedRecipe;

import java.util.function.Consumer;

import static com.gregtechceu.gtceu.api.GTValues.*;
import static com.gregtechceu.gtceu.api.data.tag.TagPrefix.wireGtQuadruple;
import static com.gregtechceu.gtceu.common.data.GTBlocks.OPTICAL_PIPES;
import static com.gregtechceu.gtceu.common.data.GTItems.*;
import static com.gregtechceu.gtceu.common.data.GTMaterials.*;
import static com.gregtechceu.gtceu.common.data.GTRecipeTypes.ASSEMBLY_LINE_RECIPES;
import static com.gregtechceu.gtceu.common.data.machines.GTResearchMachines.*;
import static com.walhay.gregifiedenergistics.GregifiedEnergisticsMachines.*;

public final class GregifiedEnergisticsRecipes {

    private GregifiedEnergisticsRecipes() {}

    public static void addRecipes(Consumer<FinishedRecipe> provider) {
        ASSEMBLY_LINE_RECIPES.recipeBuilder(GregifiedEnergisticsMod.id("me_assembly_line_bus"))
                .inputItems(DATA_ACCESS_HATCH.asStack())
                .inputItems(AEBlocks.INTERFACE.stack(4))
                .inputItems(ROBOT_ARM_LuV.asStack(2))
                .inputItems(ELECTRIC_MOTOR_LuV.asStack(4))
                .inputItems(CONVEYOR_MODULE_LuV.asStack(2))
                .inputItems(CustomTags.LuV_CIRCUITS, 2)
                .inputItems(CustomTags.IV_CIRCUITS, 4)
                .inputItems(wireGtQuadruple, IndiumTinBariumTitaniumCuprate, 8)
                .inputFluids(SolderingAlloy.getFluid(8 * L), VanadiumGallium.getFluid(8 * L))
                .outputItems(ME_ASSEMBLY_LINE_BUS.asStack())
                .EUt(VA[LuV])
                .duration(1200)
                .scannerResearch(r -> r.researchStack(AEBlocks.INTERFACE.stack()).duration(3600).EUt(VA[LuV]))
                .save(provider);

        ASSEMBLY_LINE_RECIPES.recipeBuilder(GregifiedEnergisticsMod.id("me_assembly_line_optical_bus"))
                .inputItems(ADVANCED_DATA_ACCESS_HATCH.asStack())
                .inputItems(ME_ASSEMBLY_LINE_BUS.asStack())
                .inputItems(ROBOT_ARM_ZPM.asStack(2))
                .inputItems(ELECTRIC_MOTOR_ZPM.asStack(4))
                .inputItems(CONVEYOR_MODULE_ZPM.asStack(2))
                .inputItems(CustomTags.ZPM_CIRCUITS, 2)
                .inputItems(CustomTags.LuV_CIRCUITS, 4)
                .inputItems(OPTICAL_PIPES[0].asStack(16))
                .inputItems(wireGtQuadruple, UraniumRhodiumDinaquadide, 8)
                .inputFluids(SolderingAlloy.getFluid(16 * L), VanadiumGallium.getFluid(16 * L))
                .outputItems(ME_ASSEMBLY_LINE_OPTICAL_BUS.asStack())
                .EUt(100000)
                .duration(1200)
                .stationResearch(r -> r.researchStack(ME_ASSEMBLY_LINE_BUS.asStack()).CWUt(8).EUt(VA[ZPM]))
                .save(provider);
    }
}
