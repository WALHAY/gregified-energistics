package com.walhay.gregifiedenergistics;

import com.gregtechceu.gtceu.api.addon.GTAddon;
import com.gregtechceu.gtceu.api.addon.IGTAddon;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;
import com.gregtechceu.gtceu.config.ConfigHolder;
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
            if (!ConfigHolder.INSTANCE.machines.enableResearch) {
                var layers = ((BlockPatternAccessor) pattern).gregifiedenergistics$getBlockMatches();
                var dataGrates = layers[1][2][0];
                var optionalBus = dataGrates.or(Predicates.blocks(
                        GregifiedEnergisticsMachines.ME_ASSEMBLY_LINE_BUS.getBlock(),
                        GregifiedEnergisticsMachines.ME_ASSEMBLY_LINE_OPTICAL_BUS.getBlock())
                        .setMaxGlobalLimited(1)).sort();
                // The rear aisles share the original data-hatch predicate at their D positions.
                layers[1][2][0] = optionalBus;
                layers[2][2][0] = optionalBus;
            }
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
