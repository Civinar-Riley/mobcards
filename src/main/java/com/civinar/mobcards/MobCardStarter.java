package com.civinar.mobcards;

import com.mojang.serialization.Codec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Gives each player their starting cards exactly once. The flag is stored on the
 * player and copied on death, so respawning or rejoining never hands out more.
 */
public final class MobCardStarter {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MobCards.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> GRANTED =
            ATTACHMENTS.register("starter_granted", () ->
                    AttachmentType.<Boolean>builder(() -> false)
                            .serialize(Codec.BOOL)
                            .copyOnDeath()
                            .build());

    private MobCardStarter() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isCreative() || player.isSpectator() || player.getData(GRANTED.get())) {
            return;
        }
        int count = MobCardsConfig.starterCards();
        if (count > 0) {
            ItemStack cards = new ItemStack(MobCards.MOB_CARD.get(), count);
            if (!player.getInventory().add(cards)) {
                player.drop(cards, false);
            }
        }
        player.setData(GRANTED.get(), true);
    }
}
