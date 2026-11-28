package com.walhay.gregifiedenergistics.assembly;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.crafting.pattern.AEProcessingPattern;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

record AssemblyLineInputs(List<GenericStack> items, List<GenericStack> fluids) {

    @Nullable
    static AssemblyLineInputs read(IPatternDetails pattern, KeyCounter[] supplied) {
        if (pattern instanceof GeneratedAssemblyLinePattern generated) return readGenerated(generated, supplied);
        if (pattern instanceof AEProcessingPattern processing) return readProcessing(processing, supplied);
        return null;
    }

    @Nullable
    private static AssemblyLineInputs readGenerated(GeneratedAssemblyLinePattern pattern, KeyCounter[] supplied) {
        var positions = pattern.getInputs();
        if (supplied.length != positions.length) return null;
        var ordered = new GenericStack[positions.length];
        for (int i = 0; i < positions.length; i++) {
            GenericStack input = null;
            for (var entry : supplied[i]) {
                long amount = entry.getLongValue();
                if (amount == 0) continue;
                if (input != null || amount < 0 || amount > Integer.MAX_VALUE) return null;
                input = new GenericStack(entry.getKey(), amount);
            }
            if (input == null || !contains(positions[i].getPossibleInputs(), input)) return null;
            ordered[pattern.positionForInput(i)] = input;
        }
        List<GenericStack> items = new ArrayList<>();
        List<GenericStack> fluids = new ArrayList<>();
        for (var input : ordered) {
            if (input.what() instanceof AEItemKey) items.add(input);
            else if (input.what() instanceof AEFluidKey) fluids.add(input);
            else return null;
        }
        return new AssemblyLineInputs(items, fluids);
    }

    private static boolean contains(GenericStack[] candidates, GenericStack input) {
        for (var candidate : candidates) {
            if (candidate.equals(input)) return true;
        }
        return false;
    }

    @Nullable
    private static AssemblyLineInputs readProcessing(AEProcessingPattern pattern, KeyCounter[] supplied) {
        if (supplied.length != pattern.getInputs().length) return null;
        var available = new KeyCounter();
        for (var counter : supplied) available.addAll(counter);
        List<GenericStack> items = new ArrayList<>();
        List<GenericStack> fluids = new ArrayList<>();

        // The CPU merges repeated keys. Deliver them to the original positions on the Assembly Line.
        for (var input : pattern.getSparseInputs()) {
            if (input == null) continue;
            if (input.amount() <= 0 || input.amount() > Integer.MAX_VALUE ||
                    available.get(input.what()) < input.amount()) return null;
            if (input.what() instanceof AEItemKey) {
                items.add(input);
            } else if (input.what() instanceof AEFluidKey) {
                fluids.add(input);
            } else {
                return null;
            }
            available.remove(input.what(), input.amount());
        }
        for (var leftover : available) {
            if (leftover.getLongValue() != 0) return null;
        }
        return new AssemblyLineInputs(items, fluids);
    }
}
