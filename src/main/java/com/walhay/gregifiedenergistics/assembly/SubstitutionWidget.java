package com.walhay.gregifiedenergistics.assembly;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

final class SubstitutionWidget extends WidgetGroup {

    private static final int UPDATE_SELECTION = 3;

    private final AssemblyLineBus bus;
    private final Widget previous;
    private final Widget next;
    private final Widget change;
    private final LabelWidget details;
    private final ImageWidget preview;
    private int index;
    @Nullable
    private Selection lastSelection;

    SubstitutionWidget(AssemblyLineBus bus) {
        super(0, 0, 170, 48);
        this.bus = bus;
        previous = arrow(134, GuiTextures.BUTTON_LEFT, -1, "gregifiedenergistics.substitutions.previous");
        next = arrow(154, GuiTextures.BUTTON_RIGHT, 1, "gregifiedenergistics.substitutions.next");
        preview = new ImageWidget(0, 23, 18, 18, GuiTextures.SLOT);
        details = new LabelWidget(0, 4, "gregifiedenergistics.substitutions.empty")
                .setTextColor(0xFF373737).setDropShadow(false);
        details.setClientSideWidget();
        change = new ButtonWidget(23, 24, 117, 16,
                new GuiTextureGroup(GuiTextures.BUTTON, new TextTexture("gregifiedenergistics.substitutions.cycle")
                        .setColor(0xFF202020).setDropShadow(false)), click -> {
            if (click.isRemote) return;
            var entries = bus.getSubstitutions();
            if (!entries.isEmpty()) bus.changeSubstitution(entries.get(Math.floorMod(index, entries.size())), 1);
        }).setHoverTooltips("gregifiedenergistics.substitutions.cycle_hint");
        addWidget(previous);
        addWidget(next);
        addWidget(details);
        addWidget(preview);
        addWidget(change);
        if (bus.isRemote()) showControls(0);
    }

    private Widget arrow(int x, IGuiTexture icon, int direction, String tooltip) {
        return new ButtonWidget(x, 0, 16, 16, new GuiTextureGroup(GuiTextures.BUTTON, icon), click -> {
            if (click.isRemote) return;
            int size = bus.getSubstitutions().size();
            index = size == 0 ? 0 : Math.floorMod(index + direction, size);
        }).setHoverTooltips(tooltip);
    }

    @Nullable
    private Selection selection() {
        var entries = bus.getSubstitutions();
        if (entries.isEmpty()) return null;
        int current = Math.floorMod(index, entries.size());
        var entry = entries.get(current);
        return new Selection(entries.size(), current + 1, entry.slot() + 1, entry.recipe(),
                bus.selectedSubstitution(entry));
    }

    @Override
    public void writeInitialData(FriendlyByteBuf buffer) {
        super.writeInitialData(buffer);
        lastSelection = selection();
        writeSelection(buffer, lastSelection);
    }

    @Override
    public void readInitialData(FriendlyByteBuf buffer) {
        super.readInitialData(buffer);
        readSelection(buffer);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        var selection = selection();
        if (selection == null ? lastSelection == null : selection.matches(lastSelection)) return;
        lastSelection = selection;
        writeUpdateInfo(UPDATE_SELECTION, buffer -> writeSelection(buffer, selection));
    }

    @Override
    public void readUpdateInfo(int id, FriendlyByteBuf buffer) {
        if (id == UPDATE_SELECTION) readSelection(buffer);
        else super.readUpdateInfo(id, buffer);
    }

    private static void writeSelection(FriendlyByteBuf buffer, @Nullable Selection selection) {
        buffer.writeVarInt(selection == null ? 0 : selection.total());
        if (selection == null) return;
        buffer.writeVarInt(selection.number());
        buffer.writeVarInt(selection.input());
        buffer.writeResourceLocation(selection.recipe());
        buffer.writeItem(selection.ingredient());
    }

    private void readSelection(FriendlyByteBuf buffer) {
        int total = buffer.readVarInt();
        showControls(total);
        if (total == 0) {
            details.setComponent(Component.translatable("gregifiedenergistics.substitutions.empty"));
            details.setHoverTooltips(List.of());
            return;
        }
        int number = buffer.readVarInt();
        int input = buffer.readVarInt();
        var recipe = Component.literal(buffer.readResourceLocation().toString());
        var ingredient = buffer.readItem();
        details.setComponent(Component.translatable("gregifiedenergistics.substitutions.current", number, total, input));
        details.setHoverTooltips(recipe);
        preview.setImage(new GuiTextureGroup(GuiTextures.SLOT,
                new ItemStackTexture(ingredient).scale(16f / 18)));
        preview.setHoverTooltips(ingredient.getHoverName(), recipe);
    }

    private void showControls(int total) {
        previous.setVisible(total > 1).setActive(total > 1);
        next.setVisible(total > 1).setActive(total > 1);
        preview.setVisible(total > 0);
        change.setVisible(total > 0).setActive(total > 0);
    }

    private record Selection(int total, int number, int input, ResourceLocation recipe, ItemStack ingredient) {
        boolean matches(@Nullable Selection other) {
            return other != null && total == other.total && number == other.number && input == other.input
                    && recipe.equals(other.recipe) && ItemStack.matches(ingredient, other.ingredient);
        }
    }
}
