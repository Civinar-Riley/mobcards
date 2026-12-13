package com.civinar.mobcards.client;

import com.civinar.bottledmobs.BottledMobs;
import com.civinar.bottledmobs.MobNbt;
import com.civinar.bottledmobs.StoredMob;
import com.civinar.bottledmobs.client.JarEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Draws the flat card and, for a filled card, a still preview of the stored
 * creature. The card is drawn as a textured quad in item space instead of going
 * back through the item renderer, which would re-enter this renderer for an item
 * that has a custom one.
 */
public class MobCardItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static final ResourceLocation CARD_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("mobcards", "textures/item/mob_card.png");
    private static final int CACHE_LIMIT = 64;
    private static final float PREVIEW_SCALE = 0.26F;

    private final EntityRenderDispatcher entityDispatcher;
    private final Map<StoredMob, Entity> cache = new IdentityHashMap<>();

    public MobCardItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        this.entityDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack pose,
                             MultiBufferSource buffer, int light, int overlay) {
        this.renderCard(pose, buffer, light, overlay);

        StoredMob mob = stack.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY);
        Entity entity = this.displayEntity(mob);
        if (entity == null) {
            return;
        }

        pose.pushPose();
        try {
            pose.translate(0.5F, 0.16F, 0.62F);
            pose.scale(PREVIEW_SCALE, PREVIEW_SCALE, PREVIEW_SCALE);
            JarEntityRenderer.render(entity, this.entityDispatcher, pose, buffer, light, 0.0F);
        } finally {
            pose.popPose();
        }
    }

    /**
     * The item model quad sits in item space where x and y span 0..1 and the
     * visible face points along +Z.
     */
    private void renderCard(PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        Matrix4f matrix = pose.last().pose();
        VertexConsumer vertices = buffer.getBuffer(RenderType.entityTranslucent(CARD_TEXTURE));
        vertices.addVertex(matrix, 0.0F, 0.0F, 0.53F)
                .setColor(255, 255, 255, 255).setUv(0.0F, 1.0F)
                .setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
        vertices.addVertex(matrix, 1.0F, 0.0F, 0.53F)
                .setColor(255, 255, 255, 255).setUv(1.0F, 1.0F)
                .setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
        vertices.addVertex(matrix, 1.0F, 1.0F, 0.53F)
                .setColor(255, 255, 255, 255).setUv(1.0F, 0.0F)
                .setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
        vertices.addVertex(matrix, 0.0F, 1.0F, 0.53F)
                .setColor(255, 255, 255, 255).setUv(0.0F, 0.0F)
                .setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
    }

    @Nullable
    private Entity displayEntity(StoredMob mob) {
        if (mob.isEmpty()) {
            return null;
        }
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return null;
        }
        if (this.cache.size() >= CACHE_LIMIT) {
            this.cache.clear();
        }
        Entity cached = this.cache.get(mob);
        if (cached != null) {
            return cached;
        }
        Entity entity = MobNbt.create(mob.entityData(), level);
        if (entity == null) {
            return null;
        }
        JarEntityRenderer.prepare(entity, false);
        this.cache.put(mob, entity);
        return entity;
    }
}
