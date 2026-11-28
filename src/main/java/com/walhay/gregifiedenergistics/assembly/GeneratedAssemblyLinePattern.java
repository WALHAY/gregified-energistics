package com.walhay.gregifiedenergistics.assembly;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.IPatternDetailsDecoder;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.crafting.pattern.AEProcessingPattern;
import com.walhay.gregifiedenergistics.GregifiedEnergisticsMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

public final class GeneratedAssemblyLinePattern implements IPatternDetails {

    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, GregifiedEnergisticsMod.MOD_ID);
    private static final RegistryObject<Item> PATTERN =
            ITEMS.register("assembly_line_pattern", () -> new Item(new Item.Properties().stacksTo(1)));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        PatternDetailsHelper.registerDecoder(new IPatternDetailsDecoder() {
            @Override
            public boolean isEncodedPattern(ItemStack stack) {
                return stack.is(PATTERN.get()) && stack.hasTag();
            }

            @Override
            public IPatternDetails decodePattern(AEItemKey key, Level level) {
                return key.getItem() == PATTERN.get() ? decode(key) : null;
            }

            @Override
            public IPatternDetails decodePattern(ItemStack stack, Level level, boolean tryRecovery) {
                return isEncodedPattern(stack) ? decode(AEItemKey.of(stack.getItem(), stack.getTag())) : null;
            }
        });
    }

    private final AEItemKey definition;
    private final Input[] inputs;
    private final GenericStack[] outputs;

    private GeneratedAssemblyLinePattern(AEItemKey definition, Input[] inputs, GenericStack[] outputs) {
        this.definition = definition;
        this.inputs = inputs;
        // Let AE2 reserve rigid inputs first, then route each choice to its original position.
        Arrays.sort(inputs, Comparator.comparingInt(input -> input.options().length));
        var quantities = new LinkedHashMap<AEKey, Long>();
        for (var output : outputs) quantities.merge(output.what(), output.amount(), Long::sum);
        this.outputs = quantities.entrySet().stream()
                .map(entry -> new GenericStack(entry.getKey(), entry.getValue())).toArray(GenericStack[]::new);
    }

    static GeneratedAssemblyLinePattern encode(List<List<GenericStack>> inputs, List<GenericStack> outputs) {
        var tag = new CompoundTag();
        var inputTags = new ListTag();
        var positions = new Input[inputs.size()];
        for (int i = 0; i < positions.length; i++) {
            var candidates = inputs.get(i);
            inputTags.add(writeStacks(candidates));
            positions[i] = new Input(i, candidates.toArray(GenericStack[]::new));
        }
        tag.put("Inputs", inputTags);
        tag.put("Outputs", writeStacks(outputs));
        return new GeneratedAssemblyLinePattern(AEItemKey.of(PATTERN.get(), tag), positions,
                outputs.toArray(GenericStack[]::new));
    }

    @Nullable
    private static GeneratedAssemblyLinePattern decode(AEItemKey definition) {
        var tag = definition.getTag();
        if (tag == null) return null;
        var inputTags = tag.getList("Inputs", Tag.TAG_LIST);
        var outputs = readStacks(tag.getList("Outputs", Tag.TAG_COMPOUND));
        if (inputTags.isEmpty() || inputTags.size() > AEProcessingPattern.MAX_INPUT_SLOTS ||
                outputs == null || outputs.length > AEProcessingPattern.MAX_OUTPUT_SLOTS) return null;
        var inputs = new Input[inputTags.size()];
        for (int i = 0; i < inputs.length; i++) {
            var candidates = readStacks(inputTags.getList(i));
            if (candidates == null) return null;
            inputs[i] = new Input(i, candidates);
        }
        return new GeneratedAssemblyLinePattern(definition, inputs, outputs);
    }

    private static ListTag writeStacks(List<GenericStack> stacks) {
        var tags = new ListTag();
        for (var stack : stacks) tags.add(GenericStack.writeTag(stack));
        return tags;
    }

    @Nullable
    private static GenericStack[] readStacks(ListTag tags) {
        if (tags.isEmpty()) return null;
        var stacks = new GenericStack[tags.size()];
        for (int i = 0; i < tags.size(); i++) {
            var stack = GenericStack.readTag(tags.getCompound(i));
            if (stack == null || stack.amount() <= 0 || stack.amount() > Integer.MAX_VALUE ||
                    !(stack.what() instanceof AEItemKey || stack.what() instanceof AEFluidKey)) return null;
            stacks[i] = stack;
        }
        return stacks;
    }

    @Override
    public AEItemKey getDefinition() {
        return definition;
    }

    @Override
    public IInput[] getInputs() {
        return inputs;
    }

    int positionForInput(int input) {
        return inputs[input].position();
    }

    @Override
    public GenericStack[] getOutputs() {
        return outputs;
    }

    @Override
    public boolean supportsPushInputsToExternalInventory() {
        return false;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GeneratedAssemblyLinePattern pattern && definition.equals(pattern.definition);
    }

    @Override
    public int hashCode() {
        return definition.hashCode();
    }

    private record Input(int position, GenericStack[] options) implements IInput {
        @Override
        public GenericStack[] getPossibleInputs() {
            return options;
        }

        @Override
        public long getMultiplier() {
            // An Assembly Line position needs the entire quantity of one variant, even when several are in storage.
            return 1;
        }

        @Override
        public boolean isValid(AEKey input, Level level) {
            return Arrays.stream(options).anyMatch(input::matches);
        }

        @Override
        public AEKey getRemainingKey(AEKey template) {
            return null;
        }
    }
}
