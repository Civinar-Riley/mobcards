package com.civinar.mobcards;

import net.minecraft.server.level.ServerPlayer;

/**
 * Fires the three card milestones. Only card actions call these; jar operations
 * from Bottled Mobs do not.
 */
public final class MobCardAdvancements {

    private MobCardAdvancements() {
    }

    public static void onCapture(ServerPlayer player, boolean group) {
        fire(player, "capture");
        if (group) {
            fire(player, "group_capture");
        }
    }

    public static void onRelease(ServerPlayer player) {
        fire(player, "release");
    }

    private static void fire(ServerPlayer player, String action) {
        MobCardTrigger.INSTANCE.trigger(player, action);
    }
}
