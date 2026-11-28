package com.walhay.gregifiedenergistics.assembly;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.crafting.pattern.AEProcessingPattern;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToLongFunction;

/** Owns accepted CPU inputs until their destination receives them. */
final class AssemblyLineInputQueue {

    private final Map<Integer, GenericStack> items = new LinkedHashMap<>();
    private final Map<Integer, GenericStack> fluids = new LinkedHashMap<>();
    private final Runnable contentsChanged;

    AssemblyLineInputQueue(Runnable contentsChanged) {
        this.contentsChanged = contentsChanged;
    }

    boolean isEmpty() {
        return items.isEmpty() && fluids.isEmpty();
    }

    boolean accept(AssemblyLineInputs inputs, List<? extends IItemHandler> itemBuses,
                   List<? extends IFluidHandler> fluidHatches) {
        if (!isEmpty() || inputs.items().size() > itemBuses.size() ||
                inputs.fluids().size() > fluidHatches.size()) return false;

        for (int slot = 0; slot < inputs.items().size(); slot++) {
            var input = inputs.items().get(slot);
            if (insertItem(itemBuses.get(slot), input, true) != input.amount()) return false;
        }
        for (int slot = 0; slot < inputs.fluids().size(); slot++) {
            var input = inputs.fluids().get(slot);
            if (insertFluid(fluidHatches.get(slot), input, IFluidHandler.FluidAction.SIMULATE) != input.amount()) {
                return false;
            }
        }
        for (int slot = 0; slot < inputs.items().size(); slot++) items.put(slot, inputs.items().get(slot));
        for (int slot = 0; slot < inputs.fluids().size(); slot++) fluids.put(slot, inputs.fluids().get(slot));
        contentsChanged.run();
        return true;
    }

    void deliver(List<? extends IItemHandler> itemBuses, List<? extends IFluidHandler> fluidHatches) {
        deliver(items, itemBuses.size(),
                entry -> insertItem(itemBuses.get(entry.getKey()), entry.getValue(), false));
        deliver(fluids, fluidHatches.size(),
                entry -> insertFluid(fluidHatches.get(entry.getKey()), entry.getValue(),
                        IFluidHandler.FluidAction.EXECUTE));
    }

    private void deliver(Map<Integer, GenericStack> pending, int destinations,
                         ToLongFunction<Map.Entry<Integer, GenericStack>> insert) {
        var iterator = pending.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            if (entry.getKey() >= destinations) continue;
            var input = entry.getValue();
            long amount = insert.applyAsLong(entry);
            if (amount <= 0) continue;
            if (amount >= input.amount()) {
                iterator.remove();
            } else {
                entry.setValue(new GenericStack(input.what(), input.amount() - amount));
            }
            contentsChanged.run();
        }
    }

    private static int insertItem(IItemHandler bus, GenericStack input, boolean simulate) {
        if (bus == null) return 0;
        ItemStack remainder = ((AEItemKey) input.what()).toStack((int) input.amount());
        for (int slot = 0; slot < bus.getSlots() && !remainder.isEmpty(); slot++) {
            remainder = bus.insertItem(slot, remainder, simulate);
        }
        return (int) input.amount() - remainder.getCount();
    }

    private static int insertFluid(IFluidHandler hatch, GenericStack input, IFluidHandler.FluidAction action) {
        if (hatch == null) return 0;
        return hatch.fill(((AEFluidKey) input.what()).toStack((int) input.amount()), action);
    }

    void save(CompoundTag tag) {
        save(tag, "ItemToSend", items);
        save(tag, "FluidToSend", fluids);
    }

    void load(CompoundTag tag) {
        load(tag, "ItemToSend", items, AEItemKey.class);
        load(tag, "FluidToSend", fluids, AEFluidKey.class);
    }

    private static void save(CompoundTag tag, String key, Map<Integer, GenericStack> pending) {
        if (pending.isEmpty()) return;
        var entries = new ListTag();
        pending.forEach((slot, input) -> {
            CompoundTag entry = GenericStack.writeTag(input);
            entry.putInt("Slot", slot);
            entries.add(entry);
        });
        tag.put(key, entries);
    }

    private static void load(CompoundTag tag, String key, Map<Integer, GenericStack> pending, Class<?> type) {
        pending.clear();
        var entries = tag.getList(key, Tag.TAG_COMPOUND);
        for (int index = 0; index < entries.size(); index++) {
            var entry = entries.getCompound(index);
            int slot = entry.getInt("Slot");
            var stack = GenericStack.readTag(entry);
            if (slot >= 0 && slot < AEProcessingPattern.MAX_INPUT_SLOTS && stack != null &&
                    type.isInstance(stack.what()) && stack.amount() > 0 && stack.amount() <= Integer.MAX_VALUE) {
                pending.put(slot, stack);
            }
        }
    }
}
