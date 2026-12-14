package com.civinar.mobcards.client;

import com.civinar.bottledmobs.BottledMobs;
import com.civinar.bottledmobs.MobInfo;
import com.civinar.bottledmobs.MobNbt;
import com.civinar.bottledmobs.StoredMob;
import com.civinar.bottledmobs.client.JarEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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
 * Draws the flat card and, for a filled card, a portrait of the stored creature
 * inside the printed window. The model uses {@code builtin/entity}, so this
 * renderer owns the whole item: the card quad, both faces, and the preview.
 */
public class MobCardItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static final ResourceLocation EMPTY_CARD =
            ResourceLocation.fromNamespaceAndPath("mobcards", "textures/item/mob_card.png");
    private static final ResourceLocation FILLED_CARD =
            ResourceLocation.fromNamespaceAndPath("mobcards", "textures/item/mob_card_filled.png");

    private static final int CACHE_LIMIT = 64;

    /** The centred item cube spans -0.5..0.5; the card faces sit on z = 0. */
    private static final float CARD_FRONT = 0.001F;
    private static final float CARD_BACK = -0.001F;

    /** The cream window inside the card frame, in item space. */
    private static final float WINDOW_BOTTOM = -0.25F;
    private static final float WINDOW_HEIGHT = 0.44F;
    private static final float WINDOW_HALF_WIDTH = 0.30F;

    private static final float PREVIEW_GAP = 0.02F;

    private static boolean renderingPreview;

    private final EntityRenderDispatcher entityDispatcher;
    private final Map<StoredMob, Entity> cache = new IdentityHashMap<>();

    public MobCardItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        this.entityDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
    }

    /** True while a card preview is being drawn, so name tags can be suppressed. */
    static boolean isRenderingPreview() {
        return renderingPreview;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack pose,
                             MultiBufferSource buffer, int light, int overlay) {
        // ItemRenderer shifts the pose by -0.5 before handing it to a custom
        // renderer, so geometry is expected in the 0..1 item volume. The card is
        // modelled around its centre, so move it into that volume first.
        pose.translate(0.5F, 0.5F, 0.5F);

        StoredMob mob = stack.getOrDefault(BottledMobs.STORED_MOB.get(), StoredMob.EMPTY);
        boolean filled = !mob.isEmpty();
        this.renderCard(pose, buffer, light, overlay, filled ? FILLED_CARD : EMPTY_CARD);
        if (!filled) {
            return;
        }

        Entity entity = this.displayEntity(mob);
        if (entity == null) {
            return;
        }

        float width = Math.max(entity.getBbWidth(), 0.01F);
        float height = Math.max(entity.getBbHeight(), 0.01F);
        float scale = Math.min(WINDOW_HEIGHT / height, WINDOW_HALF_WIDTH * 2.0F / width);
        // The card is flat, and which face is visible depends on the display
        // context, so a copy is drawn on each side and the card hides the far one.
        pose.pushPose();
        renderingPreview = true;
        try {
            this.renderPreview(pose, buffer, light, entity, width, scale, true);
            this.renderPreview(pose, buffer, light, entity, width, scale, false);
        } finally {
            renderingPreview = false;
            pose.popPose();
        }
    }

    private void renderPreview(PoseStack pose, MultiBufferSource buffer, int light, Entity entity,
                               float width, float scale, boolean front) {
        // Push the whole model in front of its side of the card plane.
        float depth = width * scale * 0.5F + PREVIEW_GAP;
        pose.pushPose();
        try {
            pose.translate(0.0F, WINDOW_BOTTOM, front ? depth : -depth);
            if (!front) {
                pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            }
            pose.scale(scale, scale, scale);
            JarEntityRenderer.render(entity, this.entityDispatcher, pose, buffer, light, 0.0F);
        } finally {
            pose.popPose();
        }
    }

    private void renderCard(PoseStack pose, MultiBufferSource buffer, int light, int overlay,
                            ResourceLocation texture) {
        Matrix4f matrix = pose.last().pose();
        VertexConsumer vertices = buffer.getBuffer(RenderType.entityCutout(texture));

        vertices.addVertex(matrix, -0.5F, -0.5F, CARD_FRONT)
                .setColor(255, 255, 255, 255).setUv(0.0F, 1.0F)
                .setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
        vertices.addVertex(matrix, 0.5F, -0.5F, CARD_FRONT)
                .setColor(255, 255, 255, 255).setUv(1.0F, 1.0F)
                .setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
        vertices.addVertex(matrix, 0.5F, 0.5F, CARD_FRONT)
                .setColor(255, 255, 255, 255).setUv(1.0F, 0.0F)
                .setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
        vertices.addVertex(matrix, -0.5F, 0.5F, CARD_FRONT)
                .setColor(255, 255, 255, 255).setUv(0.0F, 0.0F)
                .setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);

        // The back face is wound the other way so the texture stays readable.
        vertices.addVertex(matrix, -0.5F, -0.5F, CARD_BACK)
                .setColor(255, 255, 255, 255).setUv(1.0F, 1.0F)
                .setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, -1.0F);
        vertices.addVertex(matrix, -0.5F, 0.5F, CARD_BACK)
                .setColor(255, 255, 255, 255).setUv(1.0F, 0.0F)
                .setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, -1.0F);
        vertices.addVertex(matrix, 0.5F, 0.5F, CARD_BACK)
                .setColor(255, 255, 255, 255).setUv(0.0F, 0.0F)
                .setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, -1.0F);
        vertices.addVertex(matrix, 0.5F, -0.5F, CARD_BACK)
                .setColor(255, 255, 255, 255).setUv(0.0F, 1.0F)
                .setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, -1.0F);
    }

    @Nullable
    private Entity displayEntity(StoredMob mob) {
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
        JarEntityRenderer.prepare(entity, MobInfo.isAquatic(mob));
        this.cache.put(mob, entity);
        return entity;
    }
}
