package com.github.tartaricacid.touhoulittlemaid.client.renderer;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.client.model.DebugFloorModel;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/** 模型详情页中的地板和骑乘组合，共用同一次画中画提交与深度缓冲。 */
public record MaidPreview(@Nullable DebugFloorModel floor, @Nullable EntityRenderState companion, double mountedOffset) {
    private static final Identifier FLOOR = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/entity/debug_floor.png");
    public static final ContextKey<MaidPreview> KEY = new ContextKey<>(Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "preview"));

    public static EntityRenderState extract(LivingEntity entity, float partialTick) {
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderState state = dispatcher.getRenderer(entity).createRenderState(entity, partialTick);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        state.lightCoords = 0xF000F0;
        state.nameTag = null;
        return state;
    }

    public static void submit(EntityRenderState state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        MaidPreview preview = state.getRenderData(KEY);
        if (preview == null) {
            return;
        }
        if (preview.floor != null) {
            collector.submitCustomGeometry(stack, RenderTypes.entityCutout(FLOOR), (pose, buffer) -> {
                PoseStack local = new PoseStack();
                local.last().set(pose);
                local.translate(0, 0.5, 0);
                preview.floor.renderToBuffer(local, buffer, 0xF000F0, OverlayTexture.NO_OVERLAY);
            });
        }
        if (preview.companion != null) {
            Minecraft.getInstance().getEntityRenderDispatcher().submit(preview.companion, camera,
                    0, preview.mountedOffset, 0, stack, collector);
        }
    }
}
