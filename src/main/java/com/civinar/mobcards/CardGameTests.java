package com.civinar.mobcards;

import com.civinar.bottledmobs.BottledMobs;
import com.civinar.bottledmobs.MobInfo;
import com.civinar.bottledmobs.StoredMob;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(MobCards.MOD_ID)
@PrefixGameTestTemplate(false)
public class CardGameTests {

    @GameTest(template = "empty", timeoutTicks = 200)
    public void captureAndRelease(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MobCardItem item = MobCards.MOB_CARD.get();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 3));
        Vec3 spot = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));

        Pig pig = EntityType.PIG.create(level);
        pig.moveTo(spot);
        level.addFreshEntity(pig);

        helper.assertTrue(item.capture(player, pig, InteractionHand.MAIN_HAND), "capture should be handled");
        helper.assertTrue(pig.isRemoved(), "captured pig should leave the world");
        helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 2,
                "exactly one blank card should be consumed");
        ItemStack filled = takeFilledCard(player);
        helper.assertTrue(!filled.isEmpty(), "a filled card should be in the inventory");
        helper.assertTrue(filled.getMaxStackSize() == 1, "filled cards must not stack");

        // Keep the blank cards aside, then release the filled card from the main hand.
        player.getInventory().setItem(5, player.getItemInHand(InteractionHand.MAIN_HAND));
        player.setItemInHand(InteractionHand.MAIN_HAND, filled);
        InteractionResult result = item.releaseFromHand(player, InteractionHand.MAIN_HAND, level, spot);
        helper.assertTrue(result == InteractionResult.SUCCESS, "release should succeed");
        helper.assertTrue(!level.getEntitiesOfClass(Pig.class, new AABB(spot, spot).inflate(2.0)).isEmpty(),
                "the pig should be back in the world");
        helper.assertTrue(countCards(player) == 3, "the released card returns as one blank card");
        helper.assertFalse(hasFilledCard(player), "no filled card should remain");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public void captureGroup(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MobCardItem item = MobCards.MOB_CARD.get();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 1));
        Vec3 spot = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));

        Chicken chicken = EntityType.CHICKEN.create(level);
        chicken.moveTo(spot);
        level.addFreshEntity(chicken);
        Zombie rider = EntityType.ZOMBIE.create(level);
        rider.moveTo(spot);
        level.addFreshEntity(rider);
        rider.startRiding(chicken, true);

        helper.assertTrue(item.capture(player, chicken, InteractionHand.MAIN_HAND), "group capture should be handled");
        helper.assertTrue(chicken.isRemoved() && rider.isRemoved(), "both members should leave the world");
        ItemStack filled = takeFilledCard(player);
        helper.assertTrue(!filled.isEmpty(), "a filled card should be in the inventory");
        StoredMob mob = filled.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY);
        helper.assertTrue(MobInfo.groupSize(mob) == 2, "the card should hold both members");
        helper.succeed();
    }

    private static ItemStack takeFilledCard(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (isFilledCard(stack)) {
                player.getInventory().setItem(slot, ItemStack.EMPTY);
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean hasFilledCard(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (isFilledCard(player.getInventory().getItem(slot))) {
                return true;
            }
        }
        return false;
    }

    private static int countCards(Player player) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(MobCards.MOB_CARD.get())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static boolean isFilledCard(ItemStack stack) {
        return stack.is(MobCards.MOB_CARD.get())
                && !stack.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY).isEmpty();
    }
}
