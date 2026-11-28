package com.walhay.gregifiedenergistics.assembly;

import com.gregtechceu.gtceu.api.capability.IDataAccessHatch;
import com.gregtechceu.gtceu.api.capability.IOpticalDataAccessHatch;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.pattern.util.RelativeDirection;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.common.blockentity.OpticalPipeBlockEntity;
import com.gregtechceu.gtceu.common.pipelike.optical.OpticalRoutePath;
import com.gregtechceu.gtceu.common.recipe.condition.ResearchCondition;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.gregtechceu.gtceu.api.GTValues.ZPM;
import static com.gregtechceu.gtceu.api.capability.forge.GTCapability.CAPABILITY_DATA_ACCESS;
import static com.gregtechceu.gtceu.common.data.GTRecipeTypes.ASSEMBLY_LINE_RECIPES;

public final class OpticalAssemblyLineBus extends AssemblyLineBus implements IOpticalDataAccessHatch {

    public static final EnumProperty<RelativeDirection> OPTICAL_PORT =
            EnumProperty.create("optical_port", RelativeDirection.class, side -> side != RelativeDirection.FRONT);

    private static final ManagedFieldHolder OPTICAL_FIELDS =
            new ManagedFieldHolder(OpticalAssemblyLineBus.class, FIELDS);

    @Nullable
    private Direction opticalSide;

    public OpticalAssemblyLineBus(IMachineBlockEntity holder) {
        super(holder, ZPM, 0);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return OPTICAL_FIELDS;
    }

    @Override
    public boolean isTransmitter() {
        return false;
    }

    private Direction opticalSide() {
        return opticalSide(getFrontFacing());
    }

    private Direction opticalSide(Direction frontFacing) {
        return opticalSide == null || opticalSide == frontFacing ? frontFacing.getOpposite() : opticalSide;
    }

    @Override
    protected Widget createSourceWidget() {
        var section = new WidgetGroup(8, SOURCE_Y, 170, 12);
        section.addWidget(new ComponentPanelWidget(0, 0, text -> text.add(opticalSideLabel(opticalSide())
                .withStyle(ChatFormatting.DARK_GRAY))).setMaxWidthLimit(170)
                .setHoverTooltips("gregifiedenergistics.optical_side_hint"));
        return section;
    }

    private static MutableComponent opticalSideLabel(Direction side) {
        return Component.translatable("gregifiedenergistics.optical_side",
                Component.translatable("gregifiedenergistics.direction." + side.getName()));
    }

    private void updateOpticalPortModel(Direction frontFacing) {
        var opticalFace = opticalSide(frontFacing);
        var state = getRenderState();
        // Both vertical blockstate variants turn the top of the model toward north.
        for (var side : OPTICAL_PORT.getPossibleValues()) {
            if (side.getRelative(frontFacing, Direction.NORTH, false) == opticalFace) {
                if (state.getValue(OPTICAL_PORT) != side) setRenderState(state.setValue(OPTICAL_PORT, side));
                return;
            }
        }
    }

    @Nullable
    private OpticalPipeBlockEntity pipe() {
        var level = getLevel();
        if (level == null) return null;
        var pos = getPos().relative(opticalSide());
        if (!level.isLoaded(pos)) return null;
        return level.getBlockEntity(pos) instanceof OpticalPipeBlockEntity pipe &&
                pipe.isConnected(opticalSide().getOpposite()) ? pipe : null;
    }

    @Override
    protected Map<ResourceLocation, GTRecipe> collectResearchRecipes() {
        var pipe = pipe();
        if (pipe == null) return Map.of();
        var net = pipe.getOpticalPipeNet();
        if (net == null) return Map.of();
        OpticalRoutePath route = net.getNetData(pipe.getBlockPos(), opticalSide().getOpposite());
        if (route == null || !getLevel().isLoaded(route.getTargetPipePos().relative(route.getTargetFacing()))) {
            return Map.of();
        }
        var transmitter = route.getDataHatch();
        if (transmitter == null || !transmitter.isTransmitter()) return Map.of();

        Map<ResourceLocation, GTRecipe> recipes = new LinkedHashMap<>();
        getLevel().getRecipeManager().getAllRecipesFor(ASSEMBLY_LINE_RECIPES).stream()
                .filter(OpticalAssemblyLineBus::requiresResearch)
                .sorted(Comparator.comparing(GTRecipe::getId))
                .filter(recipe -> transmitter.isRecipeAvailable(recipe, new ArrayList<>(List.of(this))))
                .forEach(recipe -> recipes.put(recipe.id, recipe));
        return recipes;
    }

    @Override
    public boolean isRecipeAvailable(GTRecipe recipe, Collection<IDataAccessHatch> seen) {
        if (!requiresResearch(recipe)) return true;
        if (!seen.contains(this)) seen.add(this);
        var pipe = pipe();
        if (pipe == null) return false;
        LazyOptional<IDataAccessHatch> handler = pipe.getCapability(CAPABILITY_DATA_ACCESS,
                opticalSide().getOpposite());
        var access = handler.orElse(null);
        return access != null && access.isRecipeAvailable(recipe, seen);
    }

    private static boolean requiresResearch(GTRecipe recipe) {
        return recipe.conditions.stream().anyMatch(ResearchCondition.class::isInstance);
    }

    @Override
    public boolean isCreative() {
        return false;
    }

    @Override
    public GTRecipe modifyRecipe(GTRecipe recipe) {
        // The line's native data hatch authorizes recipes. This connection supplies patterns to ME.
        return recipe;
    }

    @Override
    public void onRotated(Direction oldFacing, Direction newFacing) {
        super.onRotated(oldFacing, newFacing);
        if (opticalSide == newFacing) {
            opticalSide = null;
            onChanged();
        }
        updateOpticalPortModel(newFacing);
    }

    @Override
    protected InteractionResult onScrewdriverClick(Player player, InteractionHand hand, Direction gridSide,
                                                  BlockHitResult hit) {
        if (gridSide == getFrontFacing()) return InteractionResult.PASS;
        if (!isRemote()) {
            opticalSide = gridSide;
            updateOpticalPortModel(getFrontFacing());
            onChanged();
            invalidatePatterns();
            player.displayClientMessage(opticalSideLabel(gridSide), true);
        }
        return InteractionResult.sidedSuccess(isRemote());
    }

    @Override
    protected void saveBusSettings(CompoundTag tag) {
        if (opticalSide != null) tag.putString("OpticalSide", opticalSide.getName());
    }

    @Override
    protected void loadBusSettings(CompoundTag tag) {
        opticalSide = Direction.byName(tag.getString("OpticalSide"));
        updateOpticalPortModel(getFrontFacing());
    }
}
