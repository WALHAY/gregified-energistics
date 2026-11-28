package com.walhay.gregifiedenergistics.assembly;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.crafting.execution.CraftingCpuHelper;
import appeng.crafting.inv.ListCraftingInventory;
import appeng.crafting.pattern.AEProcessingPattern;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.pattern.util.RelativeDirection;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.common.blockentity.OpticalPipeBlockEntity;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.machine.multiblock.electric.AssemblyLineMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.electric.research.DataBankMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.part.DataAccessHatchMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.part.EnergyHatchPartMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.part.FluidHatchPartMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.part.MaintenanceHatchPartMachine;
import com.gregtechceu.gtceu.common.recipe.condition.ResearchCondition;
import com.gregtechceu.gtceu.config.ConfigHolder;
import com.gregtechceu.gtceu.utils.ResearchManager;
import com.walhay.gregifiedenergistics.GregifiedEnergisticsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;

import static com.gregtechceu.gtceu.common.data.GTBlocks.*;
import static com.gregtechceu.gtceu.common.data.GTMachines.*;
import static com.gregtechceu.gtceu.common.data.GTRecipeTypes.ASSEMBLY_LINE_RECIPES;
import static com.gregtechceu.gtceu.common.data.machines.GTMultiMachines.ASSEMBLY_LINE;
import static com.gregtechceu.gtceu.common.data.machines.GTResearchMachines.*;
import static com.walhay.gregifiedenergistics.GregifiedEnergisticsMachines.*;

@GameTestHolder(GregifiedEnergisticsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AssemblyLineGameTests {

    @GameTest(template = "arena", timeoutTicks = 120)
    public static void dispatchesOrderedCpuInputs(GameTestHelper helper) {
        var line = placeLine(helper, ME_ASSEMBLY_LINE_BUS);
        helper.assertTrue(((NotifiableItemStackHandler) line.items().get(0)).getMachine() == line.bus(),
                "GTCEu must consume the first ingredient from the ME bus");
        var coal = new GenericStack(AEItemKey.of(Items.COAL), 2);
        var iron = new GenericStack(AEItemKey.of(Items.IRON_INGOT), 3);
        var water = new GenericStack(AEFluidKey.of(Fluids.WATER), 400);
        var lava = new GenericStack(AEFluidKey.of(Fluids.LAVA), 300);
        var output = new GenericStack(AEItemKey.of(Items.DIAMOND), 1);
        var encoded = PatternDetailsHelper.encodeProcessingPattern(
                new GenericStack[]{coal, water, iron, coal, lava}, new GenericStack[]{output});
        installSources(line.bus(), encoded);

        helper.succeedWhen(() -> {
            helper.assertTrue(line.bus().getMainNode().isActive(), "The Assembly Line Bus has no ME channel");
            var available = line.bus().getMainNode().getGrid().getCraftingService().getCraftingFor(output.what());
            helper.assertTrue(available.size() == 1, "Encoded pattern was not advertised to the ME grid");
            var pattern = (AEProcessingPattern) available.iterator().next();
            var supplied = requestInputs(pattern);

            line.fluids().get(1).tank.setFluidInTank(0, new FluidStack(Fluids.WATER, 100));
            helper.assertFalse(line.bus().pushPattern(pattern, supplied), "Accepted a craft with a blocked hatch");
            helper.assertTrue(line.items().get(0).getStackInSlot(0).isEmpty(),
                    "A rejected craft inserted its items");
            line.fluids().get(1).tank.setFluidInTank(0, FluidStack.EMPTY);
            helper.assertTrue(line.bus().pushPattern(pattern, supplied), "The provider refused a complete CPU request");
            assertItem(helper, line.items().get(0), Items.COAL.getDefaultInstance(), 2);
            assertItem(helper, line.items().get(1), Items.IRON_INGOT.getDefaultInstance(), 3);
            assertItem(helper, line.items().get(2), Items.COAL.getDefaultInstance(), 2);
            helper.assertTrue(line.fluids().get(0).tank.getFluidInTank(0).isFluidEqual(new FluidStack(Fluids.WATER, 1))
                    && line.fluids().get(0).tank.getFluidInTank(0).getAmount() == 400, "Water was routed incorrectly");
            helper.assertTrue(line.fluids().get(1).tank.getFluidInTank(0).isFluidEqual(new FluidStack(Fluids.LAVA, 1))
                    && line.fluids().get(1).tank.getFluidInTank(0).getAmount() == 300, "Lava was routed incorrectly");

            var recipe = ASSEMBLY_LINE_RECIPES.recipeBuilder(GregifiedEnergisticsMod.id("test_ordered_inputs"))
                    .inputItems(Items.COAL, 2).inputItems(Items.IRON_INGOT, 3).inputItems(Items.COAL, 2)
                    .inputFluids(new FluidStack(Fluids.WATER, 400), new FluidStack(Fluids.LAVA, 300))
                    .outputItems(Items.DIAMOND).duration(20).buildRawRecipe();
            line.controller().getRecipeLogic().setupRecipe(recipe);
            helper.assertTrue(line.controller().getRecipeLogic().isWorking(),
                    "The Assembly Line could not consume its ordered recipe inputs");
            helper.assertTrue(line.items().get(0).getStackInSlot(0).isEmpty(),
                    "The Assembly Line did not consume the first ingredient from the ME bus");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 120)
    public static void advertisesAndRestoresDataStickPattern(GameTestHelper helper) {
        var line = placeLine(helper, ME_ASSEMBLY_LINE_BUS);
        if (!ConfigHolder.INSTANCE.machines.enableResearch) {
            helper.succeed();
            return;
        }
        var dataStick = researchDataStick(helper);
        installSources(line.bus(), dataStick);
        var recipe = researchedRecipe(helper);
        var dataHatch = machine(helper, new BlockPos(3, 3, 0), DataAccessHatchMachine.class);
        helper.assertTrue(dataHatch.modifyRecipe(recipe) == null, "An empty native data hatch authorized research");
        dataHatch.importItems.setStackInSlot(0, dataStick.copy());
        helper.assertTrue(dataHatch.modifyRecipe(recipe) != null, "The native data hatch did not authorize research");

        helper.succeedWhen(() -> {
            var patterns = line.bus().getAvailablePatterns();
            helper.assertTrue(patterns.size() == 1, "Data Stick did not provide its recipe");
            var pattern = patterns.get(0);
            var key = AEItemKey.fromTag(pattern.getDefinition().toTag());
            var restored = PatternDetailsHelper.decodePattern(key, helper.getLevel());
            helper.assertTrue(pattern.equals(restored), "AE2 cannot restore the saved processing pattern");
            var fluids = AssemblyLineInputs.read(pattern, requestInputs(pattern)).fluids();
            helper.assertTrue(fluids.size() == 2 && fluids.get(0).amount() == 1152 && fluids.get(1).amount() == 1152,
                    "The recipe's fluid quantities did not survive encoding");
            var saved = new CompoundTag();
            line.bus().saveToItem(saved);
            var inventory = new ItemStackHandler();
            inventory.deserializeNBT(saved.getCompound("GregifiedEnergistics").getCompound("Sources"));
            helper.assertTrue(ItemStack.isSameItemSameTags(dataStick, inventory.getStackInSlot(0)),
                    "Dismantling did not retain the researched Data Stick");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 120)
    public static void selectsStoredAlternativesForOrderedInputs(GameTestHelper helper) {
        if (!ConfigHolder.INSTANCE.machines.enableResearch) {
            helper.succeed();
            return;
        }
        var line = placeLine(helper, ME_ASSEMBLY_LINE_BUS);
        var id = GregifiedEnergisticsMod.id("test_stored_alternatives");
        var recipe = ASSEMBLY_LINE_RECIPES.recipeBuilder(id)
                .inputItems(Ingredient.of(Items.CHARCOAL, Items.COAL), 2)
                .inputItems(Items.COAL, 2).outputItems(Items.DIAMOND).duration(20).buildRawRecipe();
        ASSEMBLY_LINE_RECIPES.addDataStickEntry(id.toString(), recipe);
        var stick = GTItems.TOOL_DATA_STICK.asStack();
        ResearchManager.writeResearchToNBT(stick.getOrCreateTag(), id.toString(), ASSEMBLY_LINE_RECIPES);
        installSources(line.bus(), stick);

        var choices = new CompoundTag();
        var slots = new CompoundTag();
        slots.put("0", Items.COAL.getDefaultInstance().save(new CompoundTag()));
        choices.put(recipe.id.toString(), slots);
        var state = new CompoundTag();
        state.put("Substitutions", choices);
        var saved = new CompoundTag();
        saved.put("GregifiedEnergistics", state);
        line.bus().loadFromItem(saved);

        var coal = AEItemKey.of(Items.COAL);
        var charcoal = AEItemKey.of(Items.CHARCOAL);
        var diamond = AEItemKey.of(Items.DIAMOND);
        var drivePos = new BlockPos(1, 0, 1);
        helper.setBlock(drivePos, AEBlocks.DRIVE.block());
        var drive = (DriveBlockEntity) helper.getBlockEntity(drivePos);
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        helper.setBlock(new BlockPos(3, 0, 1), AEBlocks.CRAFTING_STORAGE_1K.block());
        var source = IActionSource.ofMachine(line.bus());
        var future = new AtomicReference<Future<ICraftingPlan>>();

        helper.startSequence().thenWaitUntil(() -> {
            helper.assertTrue(line.bus().getMainNode().isActive(), "Assembly Line Bus has no ME channel");
            var grid = line.bus().getMainNode().getGrid();
            helper.assertTrue(drive.getMainNode().isActive() && drive.getMainNode().getGrid() == grid,
                    "ME Drive did not join the grid");
            helper.assertFalse(grid.getCraftingService().getCpus().isEmpty(), "Crafting CPU did not join the grid");
            helper.assertFalse(grid.getCraftingService().getCraftingFor(diamond).isEmpty(), "Research pattern is missing");
        }).thenExecute(() -> {
            var grid = line.bus().getMainNode().getGrid();
            var crafting = grid.getCraftingService();
            var available = crafting.getCraftingFor(diamond);
            helper.assertTrue(available.size() == 1, "Research should expose a single pattern for the recipe");
            var pattern = available.iterator().next();
            helper.assertTrue(pattern instanceof GeneratedAssemblyLinePattern, "Research did not expose alternatives");
            var flexible = Arrays.stream(pattern.getInputs()).filter(input -> input.getPossibleInputs().length > 1)
                    .findFirst().orElseThrow();
            helper.assertTrue(coal.equals(flexible.getPossibleInputs()[0].what()), "Legacy preference lost its priority");

            var storage = new ListCraftingInventory(key -> {});
            storage.list.add(coal, 3);
            storage.list.add(charcoal, 1);
            var supplied = CraftingCpuHelper.extractPatternInputs(pattern, storage, helper.getLevel(),
                    new KeyCounter(), new KeyCounter());
            helper.assertTrue(supplied == null, "AE2 split a position between different item types");

            var inventory = grid.getStorageService().getInventory();
            helper.assertTrue(inventory.insert(coal, 2, Actionable.MODULATE, source) == 2, "Could not stock coal");
            helper.assertTrue(inventory.insert(charcoal, 2, Actionable.MODULATE, source) == 2, "Could not stock charcoal");
            future.set(crafting.beginCraftingCalculation(helper.getLevel(), () -> source, diamond, 1,
                    CalculationStrategy.REPORT_MISSING_ITEMS));
        }).thenWaitUntil(() -> helper.assertTrue(future.get().isDone(), "AE2 calculation is pending"))
                .thenExecute(() -> {
                    var plan = completedPlan(future.get());
                    helper.assertFalse(plan.simulation(), "AE2 did not plan a craft using the stored alternative");
                    helper.assertTrue(plan.usedItems().get(coal) == 2 && plan.usedItems().get(charcoal) == 2,
                            "AE2 chose the wrong ingredients");
                    var result = line.bus().getMainNode().getGrid().getCraftingService()
                            .submitJob(plan, null, null, false, source);
                    helper.assertTrue(result.successful(), "AE2 refused the crafting job: " + result.errorCode());
                }).thenWaitUntil(() -> {
            assertItem(helper, line.items().get(0), Items.CHARCOAL.getDefaultInstance(), 2);
            assertItem(helper, line.items().get(1), Items.COAL.getDefaultInstance(), 2);
        }).thenExecute(() -> ASSEMBLY_LINE_RECIPES.removeDataStickEntry(id.toString(), recipe)).thenSucceed();
    }

    private static ICraftingPlan completedPlan(Future<ICraftingPlan> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("AE2 planning interrupted", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("AE2 planning failed", e.getCause());
        }
    }

    @GameTest(template = "arena", timeoutTicks = 160)
    public static void followsNativeOpticalDataBank(GameTestHelper helper) {
        var line = placeLine(helper, ME_ASSEMBLY_LINE_OPTICAL_BUS);
        if (!ConfigHolder.INSTANCE.machines.enableResearch || !ConfigHolder.INSTANCE.machines.enableMaintenance) {
            helper.succeed();
            return;
        }

        var tag = new CompoundTag();
        var settings = new CompoundTag();
        settings.putString("OpticalSide", "west");
        tag.put("GregifiedEnergistics", settings);
        line.bus().loadFromItem(tag);
        var bank = placeBank(helper, researchDataStick(helper));

        var pipeRun = List.of(
                new BlockPos(2, 1, 1),
                new BlockPos(1, 1, 1), new BlockPos(1, 1, 0), new BlockPos(1, 1, -1),
                new BlockPos(2, 1, -1), new BlockPos(3, 1, -1), new BlockPos(3, 2, -1),
                new BlockPos(3, 3, -1), new BlockPos(3, 4, -1), new BlockPos(3, 4, -2),
                new BlockPos(3, 4, -3));
        connectOpticalPipes(helper, pipeRun);

        var output = AEItemKey.of(ME_ASSEMBLY_LINE_BUS.getItem());
        helper.startSequence().thenWaitUntil(() -> {
            helper.assertTrue(bank.getRecipeLogic().isWorking(), "The Data Bank is not powered");
            helper.assertTrue(line.bus().getMainNode().isActive(), "The optical bus has no ME channel");
            var patterns = line.bus().getMainNode().getGrid().getCraftingService().getCraftingFor(output);
            helper.assertTrue(patterns.size() == 1, "The optical Data Bank recipe is missing from ME");
        }).thenExecute(() -> helper.setBlock(new BlockPos(3, 4, -1), Blocks.AIR)).thenWaitUntil(() -> {
            var patterns = line.bus().getMainNode().getGrid().getCraftingService().getCraftingFor(output);
            helper.assertTrue(patterns.isEmpty(), "The grid kept a recipe after the optical connection was broken");
        }).thenSucceed();
    }

    @GameTest(template = "arena")
    public static void opticalOverlayFollowsTheConfiguredFace(GameTestHelper helper) {
        var position = new BlockPos(1, 1, 1);
        helper.setBlock(position, ME_ASSEMBLY_LINE_OPTICAL_BUS.getBlock());
        var bus = machine(helper, position, OpticalAssemblyLineBus.class);
        bus.setFrontFacing(Direction.NORTH);
        var property = OpticalAssemblyLineBus.OPTICAL_PORT;
        helper.assertTrue(bus.getRenderState().getValue(property) == RelativeDirection.BACK,
                "The optical overlay should start opposite the ME face");

        var player = helper.makeMockPlayer();
        var hit = new BlockHitResult(Vec3.atCenterOf(bus.getPos()), Direction.EAST, bus.getPos(), false);
        bus.onScrewdriverClick(player, InteractionHand.MAIN_HAND, Direction.EAST, hit);
        helper.assertTrue(bus.getRenderState().getValue(property) == RelativeDirection.RIGHT,
                "The overlay should follow the screwdriver selection");

        bus.setFrontFacing(Direction.UP);
        helper.assertTrue(bus.getRenderState().getValue(property) == RelativeDirection.LEFT,
                "The overlay should stay on the east face when the ME face points up");
        var saved = new CompoundTag();
        bus.saveToItem(saved);
        bus.setFrontFacing(Direction.EAST);
        helper.assertTrue(bus.getRenderState().getValue(property) == RelativeDirection.BACK,
                "The optical port should move to the back when the ME face takes its side");

        bus.setFrontFacing(Direction.UP);
        bus.loadFromItem(saved);
        helper.assertTrue(bus.getRenderState().getValue(property) == RelativeDirection.LEFT,
                "The overlay should follow the optical side saved on the item");

        hit = new BlockHitResult(Vec3.atCenterOf(bus.getPos()), Direction.NORTH, bus.getPos(), false);
        bus.onScrewdriverClick(player, InteractionHand.MAIN_HAND, Direction.NORTH, hit);
        helper.assertTrue(bus.getRenderState().getValue(property) == RelativeDirection.UP,
                "The model's top should point north when the ME face points up");
        bus.setFrontFacing(Direction.DOWN);
        helper.assertTrue(bus.getRenderState().getValue(property) == RelativeDirection.UP,
                "The model's top should still point north when the ME face points down");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void retainsUndeliveredRemainders(GameTestHelper helper) {
        var queue = new AssemblyLineInputQueue(() -> {});
        var inventory = new ItemStackHandler();
        var tank = new FluidTank(4000);
        var inputs = new AssemblyLineInputs(List.of(new GenericStack(AEItemKey.of(Items.COAL), 40)),
                List.of(new GenericStack(AEFluidKey.of(Fluids.WATER), 3500)));
        helper.assertTrue(queue.accept(inputs, List.of(inventory), List.of(tank)), "Initial simulation failed");
        inventory.setStackInSlot(0, new ItemStack(Items.COAL, 54));
        tank.fill(new FluidStack(Fluids.WATER, 3000), IFluidHandler.FluidAction.EXECUTE);
        queue.deliver(List.of(inventory), List.of(tank));
        helper.assertFalse(queue.isEmpty(), "Partial transfer lost the remaining inputs");

        var saved = new CompoundTag();
        queue.save(saved);
        var restored = new AssemblyLineInputQueue(() -> {});
        restored.load(saved);
        restored.deliver(List.of(), List.of());
        helper.assertFalse(restored.isEmpty(), "Detachment lost queued inputs");
        var nextInventory = new ItemStackHandler();
        var nextTank = new FluidTank(4000);
        restored.deliver(List.of(nextInventory), List.of(nextTank));
        helper.assertTrue(nextInventory.getStackInSlot(0).getCount() == 30, "Wrong item remainder after restart");
        helper.assertTrue(nextTank.getFluidAmount() == 2500, "Wrong fluid remainder after restart");
        helper.assertTrue(restored.isEmpty(), "The restored queue did not drain");
        helper.succeed();
    }

    private static ItemStack researchDataStick(GameTestHelper helper) {
        var research = researchedRecipe(helper).conditions.stream().filter(ResearchCondition.class::isInstance)
                .map(ResearchCondition.class::cast).findFirst().orElseThrow().getData().iterator().next();
        var dataStick = GTItems.TOOL_DATA_STICK.asStack();
        ResearchManager.writeResearchToNBT(dataStick.getOrCreateTag(), research.getResearchId(), ASSEMBLY_LINE_RECIPES);
        return dataStick;
    }

    private static GTRecipe researchedRecipe(GameTestHelper helper) {
        var id = GregifiedEnergisticsMod.id("assembly_line/me_assembly_line_bus");
        return helper.getLevel().getRecipeManager().getAllRecipesFor(ASSEMBLY_LINE_RECIPES).stream()
                .filter(candidate -> candidate.id.equals(id)).findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing registered Assembly Line Bus recipe"));
    }

    private static DataBankMachine placeBank(GameTestHelper helper, ItemStack dataStick) {
        for (int z = -5; z <= -3; z++) {
            for (int y = 3; y <= 5; y++) {
                for (int x = 2; x <= 6; x++) {
                    var block = x == 2 || x == 6 ? COMPUTER_HEAT_VENT.get() :
                            z == -5 ? HIGH_POWER_CASING.get() : COMPUTER_CASING.get();
                    helper.setBlock(new BlockPos(x, y, z), block);
                }
            }
        }
        var bankPos = new BlockPos(4, 4, -5);
        helper.setBlock(bankPos, DATA_BANK.getBlock());
        var bank = machine(helper, bankPos, DataBankMachine.class);
        bank.setFrontFacing(Direction.NORTH);
        var transmitter = new BlockPos(3, 4, -3);
        helper.setBlock(transmitter, DATA_HATCH_TRANSMITTER.getBlock());
        machine(helper, transmitter, MetaMachine.class).setFrontFacing(Direction.SOUTH);
        var access = new BlockPos(4, 4, -3);
        helper.setBlock(access, ADVANCED_DATA_ACCESS_HATCH.getBlock());
        var energy = new BlockPos(3, 4, -5);
        helper.setBlock(energy, ENERGY_INPUT_HATCH[GTValues.EV].getBlock());
        var maintenance = new BlockPos(5, 4, -5);
        helper.setBlock(maintenance, MAINTENANCE_HATCH.getBlock());
        machine(helper, maintenance, MaintenanceHatchPartMachine.class).setMaintenanceProblems((byte) 0);
        helper.assertTrue(bank.getPattern().checkPatternAt(bank.getMultiblockState(), false),
                "Could not form the test Data Bank");
        bank.onStructureFormed();
        machine(helper, access, DataAccessHatchMachine.class).importItems.setStackInSlot(0, dataStick);
        var container = machine(helper, energy, EnergyHatchPartMachine.class).energyContainer;
        helper.onEachTick(() -> container.addEnergy(container.getEnergyCapacity()));
        return bank;
    }

    private static void connectOpticalPipes(GameTestHelper helper, List<BlockPos> positions) {
        for (var pos : positions.subList(1, positions.size() - 1)) helper.setBlock(pos, OPTICAL_PIPES[0].get());
        for (int index = 1; index < positions.size() - 1; index++) {
            var pos = positions.get(index);
            var pipe = (OpticalPipeBlockEntity) helper.getBlockEntity(pos);
            for (var adjacent : List.of(positions.get(index - 1), positions.get(index + 1))) {
                var offset = adjacent.subtract(pos);
                var direction = Direction.getNearest(offset.getX(), offset.getY(), offset.getZ());
                if (!pipe.isConnected(direction)) pipe.setConnection(direction, true, false);
            }
        }
    }

    private static KeyCounter[] requestInputs(IPatternDetails pattern) {
        return Arrays.stream(pattern.getInputs()).map(input -> {
            var counter = new KeyCounter();
            var primary = input.getPossibleInputs()[0];
            counter.add(primary.what(), input.getMultiplier() * primary.amount());
            return counter;
        }).toArray(KeyCounter[]::new);
    }

    private static void installSources(AssemblyLineBus bus, ItemStack stack) {
        var sources = new ItemStackHandler(1);
        sources.setStackInSlot(0, stack);
        var tag = new CompoundTag();
        var state = new CompoundTag();
        state.put("Sources", sources.serializeNBT());
        tag.put("GregifiedEnergistics", state);
        bus.loadFromItem(tag);
    }

    private static void assertItem(GameTestHelper helper, IItemHandler bus, ItemStack expected, int count) {
        var actual = bus.getStackInSlot(0);
        helper.assertTrue(ItemStack.isSameItemSameTags(expected, actual) && actual.getCount() == count,
                "Wrong item or amount in an ordered bus: " + actual);
    }

    private static Line placeLine(GameTestHelper helper, MachineDefinition bus) {
        for (int x = 2; x < 7; x++) {
            helper.setBlock(new BlockPos(x, 1, 0), CASING_STEEL_SOLID.get());
            helper.setBlock(new BlockPos(x, 1, 1),
                    x == 6 ? ITEM_EXPORT_BUS[0].getBlock() : ITEM_IMPORT_BUS[0].getBlock());
            helper.setBlock(new BlockPos(x, 1, 2), CASING_STEEL_SOLID.get());
            helper.setBlock(new BlockPos(x, 2, 0), CASING_LAMINATED_GLASS.get());
            helper.setBlock(new BlockPos(x, 2, 1), CASING_ASSEMBLY_LINE.get());
            helper.setBlock(new BlockPos(x, 2, 2), CASING_LAMINATED_GLASS.get());
            helper.setBlock(new BlockPos(x, 3, 0), CASING_GRATE.get());
            helper.setBlock(new BlockPos(x, 3, 1), CASING_ASSEMBLY_CONTROL.get());
            helper.setBlock(new BlockPos(x, 3, 2), CASING_GRATE.get());
            helper.setBlock(new BlockPos(x, 4, 1), CASING_STEEL_SOLID.get());
        }
        var start = new BlockPos(2, 3, 0);
        helper.setBlock(start, ASSEMBLY_LINE.getBlock());
        var controller = machine(helper, start, AssemblyLineMachine.class);
        controller.setFrontFacing(Direction.NORTH);
        var dataSlot = new BlockPos(3, 3, 0);
        var dataBlock = ConfigHolder.INSTANCE.machines.enableResearch ? DATA_ACCESS_HATCH.getBlock() : CASING_GRATE.get();
        helper.setBlock(dataSlot, dataBlock);
        helper.setBlock(new BlockPos(2, 4, 1), ENERGY_INPUT_HATCH[GTValues.EV].getBlock());
        helper.setBlock(new BlockPos(2, 1, 0), FLUID_IMPORT_HATCH[GTValues.EV].getBlock());
        helper.setBlock(new BlockPos(3, 1, 0), FLUID_IMPORT_HATCH[GTValues.EV].getBlock());
        helper.assertTrue(controller.getPattern().checkPatternAt(controller.getMultiblockState(), false),
                "The original GregTech Assembly Line layout must still form");
        var provider = new BlockPos(2, 1, 1);
        helper.setBlock(provider, bus.getBlock());
        var part = machine(helper, provider, AssemblyLineBus.class);
        part.setFrontFacing(Direction.DOWN);
        helper.setBlock(provider.below(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        helper.setBlock(dataSlot, bus.getBlock());
        helper.assertFalse(controller.getPattern().checkPatternAt(controller.getMultiblockState(), false),
                "The addon bus must not fit the data hatch slot");
        helper.setBlock(dataSlot, dataBlock);
        var secondInput = provider.east();
        helper.setBlock(secondInput, bus.getBlock());
        helper.assertFalse(controller.getPattern().checkPatternAt(controller.getMultiblockState(), false),
                "The addon bus must not fit a later item input slot");
        helper.setBlock(secondInput, ITEM_IMPORT_BUS[0].getBlock());
        helper.assertTrue(controller.getPattern().checkPatternAt(controller.getMultiblockState(), false),
                "The Assembly Line did not accept the addon in its first input slot");
        controller.onStructureFormed();
        var items = controller.getCapabilitiesFlat(IO.IN, ItemRecipeCapability.CAP).stream()
                .filter(IRecipeHandler::shouldSearchContent)
                .map(IItemHandler.class::cast).toList();
        return new Line(controller, part, items, List.of(
                machine(helper, new BlockPos(2, 1, 0), FluidHatchPartMachine.class),
                machine(helper, new BlockPos(3, 1, 0), FluidHatchPartMachine.class)));
    }

    private static <T extends MetaMachine> T machine(GameTestHelper helper, BlockPos pos, Class<T> type) {
        return type.cast(MetaMachine.getMachine(helper.getLevel(), helper.absolutePos(pos)));
    }

    private record Line(AssemblyLineMachine controller, AssemblyLineBus bus, List<IItemHandler> items,
                        List<FluidHatchPartMachine> fluids) {}
}
