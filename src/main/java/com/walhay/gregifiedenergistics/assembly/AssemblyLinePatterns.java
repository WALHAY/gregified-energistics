package com.walhay.gregifiedenergistics.assembly;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.crafting.pattern.AEProcessingPattern;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.IntProviderFluidIngredient;
import com.gregtechceu.gtceu.api.recipe.ingredient.IntProviderIngredient;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.BiFunction;

final class AssemblyLinePatterns {

    private AssemblyLinePatterns() {}

    @Nullable
    static IPatternDetails encode(GTRecipe recipe, Level level,
                                  BiFunction<ResourceLocation, Integer, ItemStack> legacyPreference) {
        List<List<GenericStack>> inputs = new ArrayList<>();
        List<GenericStack> outputs = new ArrayList<>();
        int slot = 0;
        for (var content : recipe.getInputContents(ItemRecipeCapability.CAP)) {
            if (!deterministic(content)) return null;
            var ingredient = ItemRecipeCapability.CAP.of(content.content);
            var preferred = legacyPreference.apply(recipe.id, slot++);
            var options = new LinkedHashSet<GenericStack>();
            GenericStack first = null;
            for (var stack : candidates(ingredient)) {
                var key = AEItemKey.of(stack);
                int amount = ingredient instanceof SizedIngredient sized ? sized.getAmount() : stack.getCount();
                if (key == null || amount <= 0) continue;
                var option = new GenericStack(key, amount);
                options.add(option);
                if (ItemStack.isSameItemSameTags(stack, preferred)) first = option;
            }
            if (options.isEmpty()) return null;
            var ordered = new ArrayList<>(options);
            if (first != null) {
                ordered.remove(first);
                ordered.add(0, first);
            }
            inputs.add(ordered);
        }
        for (var content : recipe.getInputContents(FluidRecipeCapability.CAP)) {
            var ingredient = FluidRecipeCapability.CAP.of(content.content);
            if (!deterministic(content) || ingredient instanceof IntProviderFluidIngredient) return null;
            var options = Arrays.stream(ingredient.getStacks()).map(GenericStack::fromFluidStack)
                    .filter(stack -> stack != null && stack.amount() > 0).distinct().toList();
            if (options.isEmpty()) return null;
            inputs.add(options);
        }

        for (var content : recipe.getOutputContents(ItemRecipeCapability.CAP)) {
            if (!deterministic(content)) continue;
            var ingredient = ItemRecipeCapability.CAP.of(content.content);
            var items = candidates(ingredient);
            if (items.size() != 1) return null;
            var stack = GenericStack.fromItemStack(items.get(0));
            if (stack == null) return null;
            outputs.add(stack);
        }
        for (var content : recipe.getOutputContents(FluidRecipeCapability.CAP)) {
            if (!deterministic(content)) continue;
            var ingredient = FluidRecipeCapability.CAP.of(content.content);
            if (ingredient instanceof IntProviderFluidIngredient) return null;
            var fluids = ingredient.getStacks();
            if (fluids.length != 1) return null;
            var stack = GenericStack.fromFluidStack(fluids[0]);
            if (stack == null) return null;
            outputs.add(stack);
        }
        if (inputs.isEmpty() || inputs.size() > AEProcessingPattern.MAX_INPUT_SLOTS ||
                outputs.isEmpty() || outputs.size() > AEProcessingPattern.MAX_OUTPUT_SLOTS) return null;
        if (inputs.stream().anyMatch(options -> options.size() > 1)) {
            return GeneratedAssemblyLinePattern.encode(inputs, outputs);
        }
        var exactInputs = inputs.stream().map(options -> options.get(0)).toArray(GenericStack[]::new);
        var encoded = PatternDetailsHelper.encodeProcessingPattern(exactInputs, outputs.toArray(GenericStack[]::new));
        return PatternDetailsHelper.decodePattern(encoded, level);
    }

    private static List<ItemStack> candidates(Ingredient ingredient) {
        if (ingredient instanceof IntProviderIngredient ||
                ingredient instanceof SizedIngredient sized && sized.getInner() instanceof IntProviderIngredient) {
            return List.of();
        }
        return Arrays.stream(ingredient.getItems()).filter(stack -> !stack.isEmpty()).toList();
    }

    private static boolean deterministic(Content content) {
        return content.chance >= content.maxChance;
    }
}
