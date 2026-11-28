package com.walhay.gregifiedenergistics.assembly;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

final class SubstitutionWidget extends WidgetGroup {

    private final AssemblyLineBus bus;
    private int index;

    SubstitutionWidget(AssemblyLineBus bus, int y) {
        super(5, y, 173, 48);
        this.bus = bus;
        addWidget(new ComponentPanelWidget(0, 2, text -> text.add(description())).setMaxWidthLimit(173));
        addWidget(new ButtonWidget(0, 28, 21, 16, texture("<"), click -> {
            if (!click.isRemote) move(-1);
        }).setHoverTooltips("gregifiedenergistics.substitutions.previous"));
        addWidget(new ButtonWidget(24, 28, 21, 16, texture(">"), click -> {
            if (!click.isRemote) move(1);
        }).setHoverTooltips("gregifiedenergistics.substitutions.next"));
        addWidget(new ButtonWidget(48, 28, 125, 16, texture("gregifiedenergistics.substitutions.cycle"), click -> {
            if (click.isRemote) return;
            var entries = bus.getSubstitutions();
            if (!entries.isEmpty()) bus.changeSubstitution(entries.get(Math.floorMod(index, entries.size())), 1);
        }));
    }

    private void move(int direction) {
        int size = bus.getSubstitutions().size();
        index = size == 0 ? 0 : Math.floorMod(index + direction, size);
    }

    private Component description() {
        var entries = bus.getSubstitutions();
        if (entries.isEmpty()) return Component.translatable("gregifiedenergistics.substitutions.empty");
        int current = Math.floorMod(index, entries.size());
        var entry = entries.get(current);
        return Component.translatable("gregifiedenergistics.substitutions.current", current + 1, entries.size(),
                entry.slot() + 1, bus.selectedSubstitution(entry).getHoverName())
                .withStyle(style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        Component.literal(entry.recipe().toString()))));
    }

    private static GuiTextureGroup texture(String text) {
        return new GuiTextureGroup(GuiTextures.VANILLA_BUTTON, new TextTexture(text));
    }
}
