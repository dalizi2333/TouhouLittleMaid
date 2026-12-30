package com.github.tartaricacid.touhoulittlemaid.client.renderer.tileentity;

import com.github.tartaricacid.simplebedrockmodel.client.bedrock.AbstractBedrockModel;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.BedrockPose;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidGeometry;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

interface MaidBlockRenderer<T extends BlockEntity> extends BlockEntityRenderer<T, MaidBlockRenderer.Scene> {
    @Override
    default Scene createRenderState() {
        return new Scene();
    }

    @Override
    default void extractRenderState(T entity, Scene scene, float partialTick, Vec3 cameraPosition,
                                    @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(entity, scene, partialTick, cameraPosition, breakProgress);
        scene.clear();
        extract(entity, partialTick, new PoseStack(), scene, scene.lightCoords, OverlayTexture.NO_OVERLAY);
    }

    void extract(T entity, float partialTick, PoseStack pose, Scene scene, int light, int overlay);

    @Override
    default void submit(Scene scene, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        scene.submit(pose, collector, camera, scene.lightCoords, OverlayTexture.NO_OVERLAY, 0);
    }

    /** 只记录当前摆放方式、姿态和已解析的物品状态，不把方块实体引用交给延迟执行的绘制回调。 */
    final class Scene extends BlockEntityRenderState {
        private final List<Draw> draws = new ArrayList<>();
        private final Map<AbstractBedrockModel, BedrockPose> staticPoses = new IdentityHashMap<>();

        private interface Draw {
            void submit(PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera, int light, int overlay, int outline);
        }

        void clear() {
            draws.clear();
            staticPoses.clear();
        }

        void model(AbstractBedrockModel model, PoseStack pose, Identifier texture, boolean translucent) {
            if (model == null) return;
            var snapshot = staticPoses.computeIfAbsent(model, key -> MaidGeometry.extract(key, () -> {}));
            add(snapshot, pose, texture, translucent);
        }

        void model(AbstractBedrockModel model, PoseStack pose, Identifier texture, Runnable configure) {
            if (model == null) return;
            add(MaidGeometry.extract(model, configure), pose, texture, false);
        }

        private void add(BedrockPose snapshot, PoseStack pose, Identifier texture, boolean translucent) {
            Matrix4f local = new Matrix4f(pose.last().pose());
            draws.add((stack, collector, camera, light, overlay, outline) -> {
                stack.mulPose(local);
                var type = translucent ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture);
                MaidGeometry.submit(snapshot, stack, collector, type, texture, light, overlay, 1, outline);
            });
        }

        void item(ItemStack item, ItemDisplayContext context, PoseStack pose) {
            if (item.isEmpty()) return;
            var mc = Minecraft.getInstance();
            var state = new ItemStackRenderState();
            mc.getItemModelResolver().updateForTopItem(state, item, context, mc.level, null, 0);
            Matrix4f local = new Matrix4f(pose.last().pose());
            draws.add((stack, collector, camera, light, overlay, outline) -> {
                stack.mulPose(local);
                state.submit(stack, collector, light, overlay, outline);
            });
        }

        void entity(Entity entity, PoseStack pose, double x, double y, double z) {
            var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
            var state = dispatcher.getRenderer(entity).createRenderState(entity, 0);
            state.shadowPieces.clear();
            state.nameTag = null;
            state.outlineColor = 0;
            Matrix4f local = new Matrix4f(pose.last().pose());
            draws.add((stack, collector, camera, light, overlay, outline) -> {
                stack.mulPose(local);
                state.lightCoords = light;
                dispatcher.submit(state, camera, x, y, z, stack, collector);
            });
        }

        void text(PoseStack pose, Component text, float x, float y, int color, boolean shadow) {
            Matrix4f local = new Matrix4f(pose.last().pose());
            var value = text.getVisualOrderText();
            draws.add((stack, collector, camera, light, overlay, outline) -> {
                stack.mulPose(local);
                collector.submitText(stack, x, y, value, shadow, Font.DisplayMode.POLYGON_OFFSET, light,
                        color | 0xFF000000, 0, outline);
            });
        }

        void submit(PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera, int light, int overlay, int outline) {
            for (Draw node : draws) {
                stack.pushPose();
                node.submit(stack, collector, camera, light, overlay, outline);
                stack.popPose();
            }
        }
    }
}
