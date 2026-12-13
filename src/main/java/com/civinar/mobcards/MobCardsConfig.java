package com.civinar.mobcards;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class MobCardsConfig {

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ALLOW_GROUP_CAPTURE;
    public static final ModConfigSpec.IntValue STARTER_CARDS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("capture");
        ALLOW_GROUP_CAPTURE = builder
                .translation("mobcards.configuration.allowGroupCapture")
                .comment("Capture a creature together with everything riding it, as a single card.")
                .define("allowGroupCapture", true);
        builder.pop();

        builder.push("starter");
        STARTER_CARDS = builder
                .translation("mobcards.configuration.starterCards")
                .comment("Empty cards given to each player the first time they join. Set to 0 to disable.")
                .defineInRange("starterCards", 2, 0, 64);
        builder.pop();
        SPEC = builder.build();
    }

    public static boolean allowGroupCapture() {
        return ALLOW_GROUP_CAPTURE.get();
    }

    public static int starterCards() {
        return STARTER_CARDS.get();
    }

    private MobCardsConfig() {
    }
}
