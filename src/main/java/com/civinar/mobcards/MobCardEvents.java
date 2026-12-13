package com.civinar.mobcards;

import com.civinar.bottledmobs.BottledMobs;
import com.civinar.bottledmobs.StoredMob;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

import java.util.List;

/**
 * Player-facing interactions: right-clicking a creature with an empty card captures
 * it, right-clicking anything with a filled card releases it, and the cartographer
 * sells replacement cards.
 */
public final class MobCardEvents {

    private static final int APPRENTICE_LEVEL = 2;

    private MobCardEvents() {
    }

    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (handle(event.getEntity(), event.getTarget(), event.getHand(), event.getLevel())) {
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }

    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (handle(event.getEntity(), event.getTarget(), event.getHand(), event.getLevel())) {
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }

    private static boolean handle(Player player, Entity target, InteractionHand hand, Level level) {
        if (hand != InteractionHand.MAIN_HAND) {
            return false;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof MobCardItem card)) {
            return false;
        }
        StoredMob mob = stack.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY);
        if (mob.isEmpty()) {
            return card.capture(player, target, hand);
        }
        while (target instanceof PartEntity<?> part) {
            target = part.getParent();
        }
        card.releaseFromHand(player, hand, level, target.position());
        return true;
    }

    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != VillagerProfession.CARTOGRAPHER) {
            return;
        }
        List<VillagerTrades.ItemListing> offers = event.getTrades().get(APPRENTICE_LEVEL);
        if (offers == null) {
            return;
        }
        offers.add((trader, random) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 4),
                new ItemStack(MobCards.MOB_CARD.get(), 2),
                2, 5, 0.05F));
    }
}
