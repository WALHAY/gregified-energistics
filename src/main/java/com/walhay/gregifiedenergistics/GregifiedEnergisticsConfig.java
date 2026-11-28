package com.walhay.gregifiedenergistics;

import net.minecraftforge.common.ForgeConfigSpec;

public final class GregifiedEnergisticsConfig {

    public static final int DEFAULT_PATTERN_SLOTS = 36;
    public static final int MAX_PATTERN_SLOTS = 4096;

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.IntValue PATTERN_SLOTS = BUILDER
            .comment("Number of slots in the ME Assembly Line Bus.")
            .worldRestart()
            .defineInRange("assemblyLinePatternSlots", DEFAULT_PATTERN_SLOTS, 1, MAX_PATTERN_SLOTS);
    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private GregifiedEnergisticsConfig() {}

    public static int patternSlots() {
        return SPEC.isLoaded() ? PATTERN_SLOTS.get() : DEFAULT_PATTERN_SLOTS;
    }
}
