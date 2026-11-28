package com.walhay.gregifiedenergistics.assembly;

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
import java.util.List;
import java.util.function.BiFunction;

final class AssemblyLinePatterns {

    private AssemblyLinePatterns() {}

    record Substitution(ResourceLocation recipe, int slot, List<ItemStack> candidates) {}

    static List<Substitution> substitutions(GTRecipe recipe) {
        List<Substitution> result = new ArrayList<>();
        var inputs = recipe.getInputContents(ItemRecipeCapability.CAP);
        for (int slot = 0; slot < inputs.size(); slot++) {
            var ingredient = ItemRecipeCapability.CAP.of(inputs.get(slot).content);
            var candidates = candidates(ingredient);
            if (candidates.size() > 1) result.add(new Substitution(recipe.id, slot, candidates));
        }
        return result;
    }

    @Nullable
    static AEProcessingPattern encode(GTRecipe recipe, Level level,
                                      BiFunction<ResourceLocation, Integer, ItemStack> choice) {
        List<GenericStack> inputs = new ArrayList<>();
        List<GenericStack> outputs = new ArrayList<>();
        int slot = 0;
        for (var content : recipe.getInputContents(ItemRecipeCapability.CAP)) {
            var ingredient = ItemRecipeCapability.CAP.of(content.content);
            var candidates = candidates(ingredient);
            ItemStack preferred = choice.apply(recipe.id, slot++);
            var selected = candidates.stream().filter(item -> ItemStack.isSameItemSameTags(item, preferred))
                    .findFirst();
            var stack = selected.orElse(candidates.isEmpty() ? ItemStack.EMPTY : candidates.get(0));
            if (stack.isEmpty() || !deterministic(content)) return null;
            var key = AEItemKey.of(stack);
            int amount = ingredient instanceof SizedIngredient sized ? sized.getAmount() : stack.getCount();
            if (key == null || amount <= 0) return null;
            inputs.add(new GenericStack(key, amount));
        }
        for (var content : recipe.getInputContents(FluidRecipeCapability.CAP)) {
            var ingredient = FluidRecipeCapability.CAP.of(content.content);
            if (!deterministic(content) || ingredient instanceof IntProviderFluidIngredient) return null;
            var fluids = ingredient.getStacks();
            if (fluids.length == 0) return null;
            var stack = GenericStack.fromFluidStack(fluids[0]);
            if (stack == null || stack.amount() <= 0) return null;
            inputs.add(stack);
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
        var encoded = PatternDetailsHelper.encodeProcessingPattern(inputs.toArray(GenericStack[]::new),
                outputs.toArray(GenericStack[]::new));
        return PatternDetailsHelper.decodePattern(encoded, level) instanceof AEProcessingPattern pattern ? pattern :
                null;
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
