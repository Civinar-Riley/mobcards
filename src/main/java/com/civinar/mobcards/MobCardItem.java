package com.civinar.mobcards;

import com.civinar.bottledmobs.BottledMobs;
import com.civinar.bottledmobs.BottledMobBlockEntity;
import com.civinar.bottledmobs.MobInfo;
import com.civinar.bottledmobs.MobNbt;
import com.civinar.bottledmobs.StoredMob;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

import javax.annotation.Nullable;
import java.util.List;

public class MobCardItem extends Item {

    public MobCardItem(Properties properties) {
        super(properties.stacksTo(64)
                .component(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY));
    }

    /**
     * Captures {@code target} into one card taken from the hand. Returns true when
     * the interaction belongs to the card, even if the capture was refused, so the
     * vanilla attack or entity interaction never runs on a card.
     */
    boolean capture(Player player, Entity target, InteractionHand hand) {
        while (target instanceof PartEntity<?> part) {
            target = part.getParent();
        }
        if (target instanceof Player || player.isSpectator()) {
            return false;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(this)) {
            return false;
        }
        StoredMob current = stack.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY);
        if (!current.isEmpty()) {
            return false;
        }

        // The server owns the capture decision; the client only consumes the interaction.
        if (target.level().isClientSide) {
            return true;
        }

        Level level = target.level();
        if (target.getVehicle() != null) {
            message(player, "message.mobcards.cannot_capture_riding");
            return true;
        }
        for (Entity member : target.getSelfAndPassengers().toList()) {
            if (member instanceof Player) {
                message(player, "message.mobcards.cannot_capture_riding");
                return true;
            }
        }
        boolean group = !target.getPassengers().isEmpty();
        if (group && !MobCardsConfig.allowGroupCapture()) {
            message(player, "message.mobcards.cannot_capture_riding");
            return true;
        }
        if (MobInfo.hasTag(target, BottledMobs.UNCAPTURABLE)) {
            message(player, "message.mobcards.uncapturable");
            return true;
        }

        CompoundTag data = MobNbt.save(target);
        if (data == null) {
            message(player, "message.mobcards.capture_failed");
            return true;
        }
        EntityType<?> capturedType = target.getType();
        String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(capturedType).toString();
        String customName = target.hasCustomName() && target.getCustomName() != null
                ? target.getCustomName().getString()
                : "";
        String fallbackName = target.getDisplayName().getString();

        ItemStack card = player.getAbilities().instabuild ? new ItemStack(this) : stack.split(1);
        card.set(BottledMobs.STORED_MOB.get(), new StoredMob(data, entityId, customName, fallbackName));
        card.set(DataComponents.MAX_STACK_SIZE, 1);
        if (!player.getInventory().add(card)) {
            player.drop(card, false);
        }

        level.playSound(null, target.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9F, 1.3F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.POOF,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    8, 0.25, 0.5, 0.25, 0.01);
        }
        // Remove the riders first, then the root, so nothing is left behind or duplicated.
        List<Entity> members = target.getSelfAndPassengers().toList();
        for (int index = members.size() - 1; index >= 0; index--) {
            members.get(index).discard();
        }

        if (player instanceof ServerPlayer serverPlayer) {
            MobCardAdvancements.onCapture(serverPlayer, group);
        }
        return true;
    }

    /**
     * Releases the stored creature at {@code preferred}. The card is cleared only
     * after every member has entered the world; on any failure the data stays.
     */
    InteractionResult releaseFromHand(Player player, InteractionHand hand, Level level, Vec3 preferred) {
        ItemStack stack = player.getItemInHand(hand);
        StoredMob mob = stack.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY);
        if (mob.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        Entity entity = MobNbt.create(mob.entityData(), serverLevel);
        if (entity == null) {
            message(player, "message.mobcards.release_failed");
            return InteractionResult.SUCCESS;
        }
        if (!MobNbt.findFreeSpot(serverLevel, entity, preferred, player.getYRot())) {
            message(player, "message.mobcards.no_space");
            return InteractionResult.SUCCESS;
        }
        if (!MobNbt.addToLevel(serverLevel, entity)) {
            message(player, "message.mobcards.release_failed");
            return InteractionResult.SUCCESS;
        }

        serverLevel.playSound(null, preferred.x, preferred.y, preferred.z,
                SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.9F, 1.1F);
        serverLevel.sendParticles(ParticleTypes.POOF,
                preferred.x, preferred.y + 0.5, preferred.z,
                8, 0.25, 0.5, 0.25, 0.01);

        replaceWithEmptyCard(player, stack);
        if (player instanceof ServerPlayer serverPlayer) {
            MobCardAdvancements.onRelease(serverPlayer);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getHand() != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        // Blocks that consume the click keep their behaviour; this only runs otherwise.
        StoredMob mob = context.getItemInHand().getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY);
        if (mob.isEmpty()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (level.getBlockState(pos).is(BottledMobs.EMPTY_JAR.get())) {
            return this.transferToJar(player, context.getHand(), level, pos);
        }
        return this.releaseFromHand(player, context.getHand(), level, context.getClickLocation());
    }

    /**
     * Moves the stored creature from the hand into an empty jar. The empty jar
     * block becomes a bottled-mob block, and the filled card returns as a blank.
     */
    private InteractionResult transferToJar(Player player, InteractionHand hand, Level level, BlockPos pos) {
        ItemStack stack = player.getItemInHand(hand);
        StoredMob mob = stack.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY);
        if (mob.isEmpty()) {
            return InteractionResult.PASS;
        }
        // The server owns the jar data; the client only consumes the interaction.
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSpectator() || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (!fillJar(serverLevel, pos, mob, player.getDirection())) {
            message(player, "message.mobcards.jar_transfer_failed");
            return InteractionResult.SUCCESS;
        }

        serverLevel.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.2F);
        serverLevel.sendParticles(ParticleTypes.POOF,
                pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                8, 0.25, 0.5, 0.25, 0.01);
        replaceWithEmptyCard(player, stack);
        return InteractionResult.SUCCESS;
    }

    /**
     * Replaces the empty jar at {@code pos} with a bottled-mob jar holding
     * {@code mob}. Returns false and restores the empty jar when the block entity
     * cannot be created, so the caller can keep the card untouched.
     */
    static boolean fillJar(ServerLevel level, BlockPos pos, StoredMob mob, Direction facing) {
        if (mob.isEmpty() || !level.getBlockState(pos).is(BottledMobs.EMPTY_JAR.get())) {
            return false;
        }
        BlockState emptyState = level.getBlockState(pos);
        level.setBlock(pos, BottledMobs.BOTTLED_MOB.get().defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(pos) instanceof BottledMobBlockEntity jar)) {
            level.setBlock(pos, emptyState, Block.UPDATE_ALL);
            return false;
        }
        jar.insertMob(mob);
        jar.resetDisplay(facing);
        return true;
    }

    private static void replaceWithEmptyCard(Player player, ItemStack stack) {
        stack.shrink(1);
        ItemStack empty = new ItemStack(MobCards.MOB_CARD.get());
        if (!player.getInventory().add(empty)) {
            player.drop(empty, false);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        StoredMob mob = stack.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY);
        if (mob.isEmpty()) {
            if (!level.isClientSide) {
                message(player, "message.mobcards.aim_at_mob");
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        Vec3 preferred = player.getEyePosition().add(player.getViewVector(1.0F).scale(4.0));
        InteractionResult result = this.releaseFromHand(player, hand, level, preferred);
        return new InteractionResultHolder<>(result, player.getItemInHand(hand));
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        StoredMob mob = stack.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY);
        if (mob.isEmpty()) {
            this.capture(player, entity, InteractionHand.MAIN_HAND);
        }
        // A card in hand never deals a normal attack, whether empty or filled.
        return true;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return !stack.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY).isEmpty();
    }

    @Override
    public Component getName(ItemStack stack) {
        StoredMob mob = stack.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY);
        if (mob.isEmpty()) {
            return Component.translatable("item.mobcards.mob_card");
        }
        return Component.translatable("item.mobcards.mob_card.filled", mob.displayName());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        StoredMob mob = stack.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY);
        if (mob.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.mobcards.empty").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.mobcards.contains", mob.displayName())
                    .withStyle(ChatFormatting.AQUA));
            if (MobInfo.isGroup(mob)) {
                tooltip.add(Component.translatable("tooltip.mobcards.group", MobInfo.groupSize(mob))
                        .withStyle(ChatFormatting.GRAY));
            }
            if (!mob.customName().isEmpty()) {
                tooltip.add(Component.translatable("tooltip.mobcards.species", MobInfo.speciesName(mob))
                        .withStyle(ChatFormatting.GRAY));
            }
            MobInfo.variantName(mob).ifPresent(variant ->
                    tooltip.add(Component.translatable("tooltip.mobcards.variant", variant)
                            .withStyle(ChatFormatting.GRAY)));
            if (MobInfo.isBaby(mob)) {
                tooltip.add(Component.translatable("tooltip.mobcards.baby").withStyle(ChatFormatting.GRAY));
            }
        }

        if (Screen.hasShiftDown()) {
            for (int line = 1; line <= 4; line++) {
                tooltip.add(Component.translatable("tooltip.mobcards.usage." + line)
                        .withStyle(ChatFormatting.GRAY));
            }
        } else {
            tooltip.add(Component.translatable("tooltip.mobcards.usage_hint").withStyle(ChatFormatting.GOLD));
        }
    }

    static void message(Player player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    /**
     * A filled card for the creative menu. The bare entity id is enough for the
     * game to recreate the creature with its default state.
     */
    public static ItemStack sampleCard(String entityId) {
        CompoundTag data = new CompoundTag();
        data.putString("id", entityId);
        ItemStack stack = new ItemStack(MobCards.MOB_CARD.get());
        stack.set(BottledMobs.STORED_MOB.get(), new StoredMob(data, entityId, "", ""));
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        return stack;
    }
}
