package com.walhay.gregifiedenergistics.assembly;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.KeyCounter;
import appeng.crafting.pattern.AEProcessingPattern;
import appeng.crafting.pattern.EncodedPatternItem;
import com.gregtechceu.gtceu.api.capability.IControllable;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.IDropSaveMachine;
import com.gregtechceu.gtceu.api.machine.feature.IMachineLife;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.multiblock.part.TieredPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.common.machine.multiblock.electric.AssemblyLineMachine;
import com.gregtechceu.gtceu.integration.ae2.gui.widget.slot.AEPatternViewSlotWidget;
import com.gregtechceu.gtceu.integration.ae2.machine.feature.IGridConnectedMachine;
import com.gregtechceu.gtceu.integration.ae2.machine.trait.GridNodeHolder;
import com.gregtechceu.gtceu.utils.ResearchManager;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.DraggableScrollableWidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import com.walhay.gregifiedenergistics.GregifiedEnergisticsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.gregtechceu.gtceu.api.GTValues.LuV;
import static com.gregtechceu.gtceu.common.data.GTRecipeTypes.ASSEMBLY_LINE_RECIPES;

public class AssemblyLineBus extends TieredPartMachine
        implements ICraftingProvider, IGridConnectedMachine, IDropSaveMachine, IControllable, IMachineLife {

    protected static final ManagedFieldHolder FIELDS =
            new ManagedFieldHolder(AssemblyLineBus.class, MANAGED_FIELD_HOLDER);
    protected static final int SOURCE_Y = 17;
    private static final String STATE = "GregifiedEnergistics";
    private static final int COLUMNS = 9;
    private static final int VISIBLE_ROWS = 3;
    private static final int REFRESH_INTERVAL = 40;

    @Persisted
    private final GridNodeHolder nodeHolder;

    @DescSynced
    private boolean online;
    @DescSynced
    private boolean enabled = true;
    @DescSynced
    private int blockingMode;

    @DescSynced
    private int sourceSlots;

    private final ItemStackHandler sources;
    @Persisted
    private final NotifiableItemStackHandler inputInventory;
    private final AssemblyLineInputQueue queue = new AssemblyLineInputQueue(this::onChanged);
    private CompoundTag legacyPreferences = new CompoundTag();
    private Map<ResourceLocation, GTRecipe> researchRecipes = Map.of();
    private List<IPatternDetails> patterns = List.of();
    private boolean patternsDirty = true;

    public AssemblyLineBus(IMachineBlockEntity holder) {
        this(holder, LuV, GregifiedEnergisticsConfig.patternSlots());
    }

    protected AssemblyLineBus(IMachineBlockEntity holder, int tier, int slots) {
        super(holder, tier);
        inputInventory = new NotifiableItemStackHandler(this, 1, IO.IN);
        sourceSlots = slots;
        sources = new ItemStackHandler(slots) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return ResearchManager.isStackDataItem(stack, false) || PatternDetailsHelper.isEncodedPattern(stack);
            }

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            protected void onContentsChanged(int slot) {
                patternsDirty = true;
                onChanged();
            }
        };
        nodeHolder = new GridNodeHolder(this);
        getMainNode().addService(ICraftingProvider.class, this);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return FIELDS;
    }

    @Override
    public IManagedGridNode getMainNode() {
        return nodeHolder.getMainNode();
    }

    @Override
    public boolean isOnline() {
        return online;
    }

    @Override
    public void setOnline(boolean online) {
        this.online = online;
    }

    @Override
    public void onRotated(Direction oldFacing, Direction newFacing) {
        super.onRotated(oldFacing, newFacing);
        getMainNode().setExposedOnSides(EnumSet.of(newFacing));
        patternsDirty = true;
    }

    @Override
    public boolean isWorkingEnabled() {
        return enabled;
    }

    @Override
    public void setWorkingEnabled(boolean enabled) {
        if (this.enabled == enabled) return;
        this.enabled = enabled;
        onChanged();
        refreshPatterns(true);
    }

    @Override
    public boolean canShared() {
        return false;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        subscribeServerTick(this::tick);
    }

    @Override
    public void onMachineRemoved() {
        clearInventory(inputInventory.storage);
    }

    @Override
    public void addedToController(IMultiController controller) {
        super.addedToController(controller);
        patternsDirty = true;
    }

    @Override
    public void removedFromController(IMultiController controller) {
        super.removedFromController(controller);
        refreshPatterns(true);
    }

    private void tick() {
        if (patternsDirty || getOffsetTimer() % REFRESH_INTERVAL == 0) refreshPatterns(patternsDirty);
        var controller = assemblyLine();
        if (enabled && controller != null && !queue.isEmpty()) {
            queue.deliver(itemBuses(controller), fluidHatches(controller));
        }
    }

    @Nullable
    private AssemblyLineMachine assemblyLine() {
        if (!isFormed() || getControllers().isEmpty()) return null;
        return getControllers().first() instanceof AssemblyLineMachine controller && controller.isFormed() ?
                controller : null;
    }

    protected Map<ResourceLocation, GTRecipe> collectResearchRecipes() {
        Map<ResourceLocation, GTRecipe> recipes = new LinkedHashMap<>();
        for (int slot = 0; slot < sources.getSlots(); slot++) {
            var stack = sources.getStackInSlot(slot);
            if (!ResearchManager.isStackDataItem(stack, false)) continue;
            var research = ResearchManager.readResearchId(stack);
            if (research == null || research.recipeType() != ASSEMBLY_LINE_RECIPES) continue;
            var entries = research.recipeType().getDataStickEntry(research.researchId());
            if (entries != null) {
                for (var recipe : entries) recipes.put(recipe.id, recipe);
            }
        }
        return recipes;
    }

    private void refreshPatterns(boolean dirty) {
        if (getLevel() == null || isRemote()) return;
        patternsDirty = false;
        var recipes = assemblyLine() == null ? Map.<ResourceLocation, GTRecipe>of() : collectResearchRecipes();
        if (!dirty && recipes.size() == researchRecipes.size() && recipes.entrySet().stream()
                .allMatch(entry -> researchRecipes.get(entry.getKey()) == entry.getValue())) return;
        researchRecipes = recipes;
        Set<IPatternDetails> available = new LinkedHashSet<>();
        if (enabled && assemblyLine() != null) {
            for (int slot = 0; slot < sources.getSlots(); slot++) {
                var stack = sources.getStackInSlot(slot);
                if (!stack.isEmpty() && PatternDetailsHelper.decodePattern(stack, getLevel())
                        instanceof AEProcessingPattern pattern) {
                    available.add(pattern);
                }
            }
            for (var recipe : recipes.values()) {
                var pattern = AssemblyLinePatterns.encode(recipe, getLevel(), this::legacyPreference);
                if (pattern != null) available.add(pattern);
            }
        }
        List<IPatternDetails> updated = List.copyOf(available);
        if (!updated.equals(patterns)) {
            patterns = updated;
            ICraftingProvider.requestUpdate(getMainNode());
        }
    }

    @Override
    public List<IPatternDetails> getAvailablePatterns() {
        return patterns;
    }

    @Override
    public boolean isBusy() {
        return isBusy(assemblyLine());
    }

    private boolean isBusy(@Nullable AssemblyLineMachine controller) {
        if (!enabled || controller == null || !queue.isEmpty() || !getMainNode().isActive()) return true;
        if (blockingMode == 2) {
            var logic = controller.getRecipeLogic();
            double progress = logic.getProgressPercent();
            if (logic.isWorking() && progress < 0.95) return true;
        }
        return blockingMode != 0 && controller.getCapabilitiesFlat(IO.IN, ItemRecipeCapability.CAP).stream()
                .filter(IRecipeHandler::shouldSearchContent)
                .anyMatch(handler -> handler.getTotalContentAmount() > 0);
    }

    @Override
    public boolean pushPattern(IPatternDetails details, KeyCounter[] supplied) {
        var controller = assemblyLine();
        if (isBusy(controller) || patternsDirty || !patterns.contains(details)) return false;

        var inputs = AssemblyLineInputs.read(details, supplied);
        if (inputs == null) return false;
        var buses = itemBuses(controller);
        var hatches = fluidHatches(controller);
        if (!queue.accept(inputs, buses, hatches)) return false;
        queue.deliver(buses, hatches);
        return true;
    }

    private static List<IItemHandler> itemBuses(AssemblyLineMachine controller) {
        return controller.getCapabilitiesFlat(IO.IN, ItemRecipeCapability.CAP).stream()
                .filter(IRecipeHandler::shouldSearchContent)
                .map(handler -> handler instanceof IItemHandler bus ? bus : null)
                .toList();
    }

    private static List<IFluidHandler> fluidHatches(AssemblyLineMachine controller) {
        return controller.getCapabilitiesFlat(IO.IN, FluidRecipeCapability.CAP).stream()
                .filter(IRecipeHandler::shouldSearchContent)
                .map(handler -> handler instanceof IFluidHandler hatch ? hatch : null)
                .toList();
    }

    @Override
    public boolean savePickClone() {
        return false;
    }

    @Override
    public void saveToItem(CompoundTag tag) {
        var state = writeState();
        if (!state.isEmpty()) tag.put(STATE, state);
    }

    @Override
    public boolean saveBreak() {
        return !writeState().isEmpty();
    }

    @Override
    public void loadFromItem(CompoundTag tag) {
        loadState(tag);
    }

    @Override
    public void saveCustomPersistedData(CompoundTag tag, boolean forDrop) {
        super.saveCustomPersistedData(tag, forDrop);
        tag.put(STATE, writeState());
    }

    @Override
    public void loadCustomPersistedData(CompoundTag tag) {
        super.loadCustomPersistedData(tag);
        loadState(tag);
    }

    private CompoundTag writeState() {
        var tag = new CompoundTag();
        var inventory = sources.serializeNBT();
        if (!inventory.getList("Items", Tag.TAG_COMPOUND).isEmpty()) tag.put("Sources", inventory);
        if (!legacyPreferences.isEmpty()) tag.put("Substitutions", legacyPreferences.copy());
        if (!enabled) tag.putBoolean("Enabled", false);
        if (blockingMode != 0) tag.putInt("Blocking", blockingMode);
        queue.save(tag);
        saveBusSettings(tag);
        return tag;
    }

    private void loadState(CompoundTag root) {
        if (!root.contains(STATE)) return;
        var tag = root.getCompound(STATE);
        if (tag.contains("Sources")) {
            var sourceTag = tag.getCompound("Sources").copy();
            // Preserve occupied slots when the configured capacity is reduced.
            int retainedSlots = sources.getSlots();
            var entries = sourceTag.getList("Items", Tag.TAG_COMPOUND);
            for (int index = 0; index < entries.size(); index++) {
                int slot = entries.getCompound(index).getInt("Slot");
                if (slot >= 0 && slot < GregifiedEnergisticsConfig.MAX_PATTERN_SLOTS) retainedSlots = Math.max(retainedSlots, slot + 1);
            }
            sourceTag.putInt("Size", retainedSlots);
            sources.deserializeNBT(sourceTag);
            sourceSlots = retainedSlots;
        }
        legacyPreferences = tag.getCompound("Substitutions").copy();
        enabled = !tag.contains("Enabled") || tag.getBoolean("Enabled");
        blockingMode = Math.max(0, Math.min(2, tag.getInt("Blocking")));
        queue.load(tag);
        loadBusSettings(tag);
        patternsDirty = true;
    }

    protected void saveBusSettings(CompoundTag tag) {}

    protected void loadBusSettings(CompoundTag tag) {}

    private ItemStack legacyPreference(ResourceLocation recipe, int slot) {
        return ItemStack.of(legacyPreferences.getCompound(recipe.toString()).getCompound(Integer.toString(slot)));
    }

    protected final void invalidatePatterns() {
        patternsDirty = true;
    }

    @Override
    public Widget createUIWidget() {
        var sourceView = createSourceWidget();
        int inputY = SOURCE_Y + sourceView.getSize().height + 5;
        int controlsY = inputY + 20;
        var ui = new WidgetGroup(0, 0, 186, controlsY + 17);
        ui.addWidget(new LabelWidget(8, 5, () -> online ? "gregifiedenergistics.me_online" :
                "gregifiedenergistics.me_offline").setTextColor(0xFF373737).setDropShadow(false));
        ui.addWidget(new LabelWidget(88, 5, () -> isFormed() ? "gregifiedenergistics.line_formed" :
                "gregifiedenergistics.line_unformed").setTextColor(0xFF373737).setDropShadow(false));
        ui.addWidget(sourceView);
        ui.addWidget(new SlotWidget(inputInventory.storage, 0, 8, inputY, true, true)
                .setBackground(GuiTextures.SLOT));
        ui.addWidget(new LabelWidget(31, inputY + 5, "gregifiedenergistics.first_item_input")
                .setTextColor(0xFF373737).setDropShadow(false));
        ui.addWidget(new ButtonWidget(8, controlsY, 59, 16,
                new GuiTextureGroup(GuiTextures.BUTTON,
                        new TextTexture(() -> enabled ? "gregifiedenergistics.enabled" :
                                "gregifiedenergistics.disabled").setColor(0xFF202020).setDropShadow(false)), click -> {
                    if (!click.isRemote) setWorkingEnabled(!enabled);
                }).setHoverTooltips("gregifiedenergistics.enabled_hint"));
        ui.addWidget(new ButtonWidget(71, controlsY, 107, 16,
                new GuiTextureGroup(GuiTextures.BUTTON,
                        new TextTexture(() -> "gregifiedenergistics.blocking." + blockingMode)
                                .setColor(0xFF202020).setDropShadow(false)), click -> {
                    if (click.isRemote) return;
                    blockingMode = (blockingMode + 1) % 3;
                    onChanged();
                }).setHoverTooltips("gregifiedenergistics.blocking_hint"));
        return ui;
    }

    protected Widget createSourceWidget() {
        if (isRemote() && sources.getSlots() != sourceSlots) sources.setSize(sourceSlots);
        int rows = (sources.getSlots() + COLUMNS - 1) / COLUMNS;
        int gridHeight = Math.min(rows, VISIBLE_ROWS) * 18;
        var section = new WidgetGroup(8, SOURCE_Y, 170, gridHeight + 11);
        section.addWidget(new LabelWidget(0, 0, "gregifiedenergistics.pattern_sources")
                .setTextColor(0xFF373737).setDropShadow(false)
                .setHoverTooltips("gregifiedenergistics.pattern_sources_hint"));
        var grid = new DraggableScrollableWidgetGroup(0, 11, 170, gridHeight).setDraggable(false)
                .setYScrollBarWidth(rows > VISIBLE_ROWS ? 7 : 0).setYBarStyle(GuiTextures.SLOT_DARK, GuiTextures.BUTTON);
        for (int slot = 0; slot < sources.getSlots(); slot++) {
            grid.addWidget(new AEPatternViewSlotWidget(sources, slot, slot % COLUMNS * 18, slot / COLUMNS * 18)
                    .setOccupiedTexture(GuiTextures.SLOT)
                    .setItemHook(stack -> {
                        if (stack.getItem() instanceof EncodedPatternItem pattern) {
                            var output = pattern.getOutput(stack);
                            if (!output.isEmpty()) return output;
                        }
                        return stack;
                    }).setBackground(GuiTextures.SLOT, GuiTextures.PATTERN_OVERLAY));
        }
        section.addWidget(grid);
        return section;
    }

}
