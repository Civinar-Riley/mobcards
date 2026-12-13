package com.civinar.mobcards.client;

import com.civinar.mobcards.MobCards;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;

public final class MobCardClientSetup {

    private MobCardClientSetup() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(MobCardClientSetup::registerClientExtensions);
        NeoForge.EVENT_BUS.addListener(MobCardClientSetup::renderNameTag);
    }

    private static void renderNameTag(RenderNameTagEvent event) {
        if (MobCardItemRenderer.isRenderingPreview()) {
            event.setCanRender(TriState.FALSE);
        }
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
