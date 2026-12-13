package com.civinar.mobcards.client;

import com.civinar.mobcards.MobCards;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

public final class MobCardClientSetup {

    private MobCardClientSetup() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(MobCardClientSetup::registerClientExtensions);
    }

    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private final MobCardItemRenderer renderer = new MobCardItemRenderer();

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return this.renderer;
            }
        }, MobCards.MOB_CARD.get());
    }
}
