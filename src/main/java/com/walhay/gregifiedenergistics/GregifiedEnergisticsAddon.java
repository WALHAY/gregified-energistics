package com.walhay.gregifiedenergistics;

import com.gregtechceu.gtceu.api.addon.GTAddon;
import com.gregtechceu.gtceu.api.addon.IGTAddon;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;
import com.walhay.gregifiedenergistics.loader.recipes.GregifiedEnergisticsRecipes;
import com.walhay.gregifiedenergistics.mixin.BlockPatternAccessor;
import net.minecraft.data.recipes.FinishedRecipe;

import java.util.function.Consumer;

@GTAddon
public final class GregifiedEnergisticsAddon implements IGTAddon {

    @Override
    public GTRegistrate getRegistrate() {
        return GregifiedEnergisticsMod.REGISTRATE;
    }

    @Override
    public void initializeAddon() {
        var definition = GTMultiMachines.ASSEMBLY_LINE;
        var original = definition.getPatternFactory();
        definition.setPatternFactory(() -> {
            var pattern = original.get();
            var aisles = ((BlockPatternAccessor) pattern).gregifiedenergistics$getBlockMatches();
            // In the controller aisle, the bottom row is FIF. Only this I accepts an ME bus.
            var firstInput = aisles[0][0][1];
            aisles[0][0][1] = firstInput.or(Predicates.blocks(
                    GregifiedEnergisticsMachines.ME_ASSEMBLY_LINE_BUS.getBlock(),
                    GregifiedEnergisticsMachines.ME_ASSEMBLY_LINE_OPTICAL_BUS.getBlock()));
            return pattern;
        });
    }

    @Override
    public String addonModId() {
        return GregifiedEnergisticsMod.MOD_ID;
    }

    @Override
    public void addRecipes(Consumer<FinishedRecipe> provider) {
        GregifiedEnergisticsRecipes.addRecipes(provider);
    }
}
