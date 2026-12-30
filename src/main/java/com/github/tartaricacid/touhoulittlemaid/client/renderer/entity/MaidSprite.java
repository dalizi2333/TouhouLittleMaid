package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

final class MaidSprite {
    static final class State extends EntityRenderState {
        int column;
        int row;
        float size;
    }

    static void draw(PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera, RenderType type,
                     int light, int color, int column, int row, int columns, float radius, float minY, float maxY) {
        float u0 = (float) column / columns;
        float u1 = (float) (column + 1) / columns;
        float v0 = row * 0.25F;
        float v1 = (row + 1) * 0.25F;
        stack.pushPose();
        stack.translate(0, 0.1, 0);
        stack.mulPose(camera.orientation);
        collector.submitCustomGeometry(stack, type, (pose, vertices) -> {
            vertex(vertices, pose, -radius, maxY, u0, v0, color, light);
            vertex(vertices, pose, -radius, minY, u0, v1, color, light);
            vertex(vertices, pose, radius, minY, u1, v1, color, light);
            vertex(vertices, pose, radius, maxY, u1, v0, color, light);
        });
        stack.popPose();
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v, int color, int light) {
        out.addVertex(pose, x, y, 0).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, 0, 1, 0);
    }
}
