package com.walhay.gregifiedenergistics.assembly;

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
    static AssemblyLineInputs read(AEProcessingPattern pattern, KeyCounter[] supplied) {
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
