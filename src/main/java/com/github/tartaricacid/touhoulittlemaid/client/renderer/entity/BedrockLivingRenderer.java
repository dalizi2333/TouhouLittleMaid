package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.github.tartaricacid.touhoulittlemaid.client.animation.HardcodedAnimationManger;
import com.github.tartaricacid.touhoulittlemaid.client.animation.script.GlWrapper;
import com.github.tartaricacid.touhoulittlemaid.client.model.bedrock.BedrockModel;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.BedrockPose;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidGeometry;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidPreview;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.chatbubble.EntityGraphics;
import com.github.tartaricacid.touhoulittlemaid.compat.ysm.YsmMaidClient;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Map;

/** 保留原版实体事件、阴影、旋转与名字标签，仅把主体绘制交给一个渲染层。 */
public abstract class BedrockLivingRenderer<T extends LivingEntity>
        extends LivingEntityRenderer<T, BedrockLivingRenderer.State, EntityModel<BedrockLivingRenderer.State>> {
    public static class State extends LivingEntityRenderState {
        public BedrockPose body;
        public Identifier texture;
        Identifier skinTarget;
        public float modelScale = 1;
        final Matrix4f local = new Matrix4f();
        final Matrix4f extraRotation = new Matrix4f();
        final MaidEquipment equipment = new MaidEquipment();
        List<EntityGraphics.Draw> bubbles = List.of();
        Vec3 bubbleOffset;
        YsmMaidClient.Actor actor;
    }

    protected BedrockLivingRenderer(EntityRendererProvider.Context context, float shadow) {
        super(context, new EntityModel<State>(new ModelPart(List.of(), Map.of())) {}, shadow);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void submit(PoseStack stack, SubmitNodeCollector collector, int light, State state, float yaw, float pitch) {
                submitBody(stack, collector, light, state);
            }
        });
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    protected static AABB bounds(LivingEntity entity, BedrockModel<?> model, float scale, AABB base) {
        if (model == null || model.getRenderBoundingBox() == null) return base;
        AABB box = model.getRenderBoundingBox();
        return base.minmax(new AABB(box.minX * scale, box.minY * scale, box.minZ * scale,
                box.maxX * scale, box.maxY * scale, box.maxZ * scale).move(entity.position()));
    }

    @Override
    public void extractRenderState(T entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.local.identity();
        state.extraRotation.identity();
        state.body = null;
        state.skinTarget = entity instanceof EntityMaid
                ? MaidGeometry.skinTarget(entity.getUUID()) : null;
        state.actor = null;
        state.texture = null;
        state.modelScale = 1;
        state.equipment.clear();
        state.bubbles = List.of();
        state.bubbleOffset = null;
    }

    protected void extractModel(T entity, State state, BedrockModel<T> model, List<Object> animations,
                                boolean geo, Runnable afterAnimation) {
        if (model == null || state.texture == null) return;
        state.body = MaidGeometry.extract(model, state.skinTarget, () -> {
            model.riding = entity.isPassenger();
            model.young = entity.isBaby();
            model.attackTime = entity.getAttackAnim(state.partialTick);
            model.setAnimations(animations);
            PoseStack stack = new PoseStack();
            GlWrapper.setPoseStack(stack);
            try {
                model.setupAnim(entity, state.walkAnimationPos, state.walkAnimationSpeed, state.ageInTicks, state.yRot, state.xRot);
                state.local.set(stack.last().pose());
                afterAnimation.run();
            } finally {
                GlWrapper.clearPoseStack();
                model.setAnimations(null);
            }
        });
        if (entity instanceof Mob mob) {
            PoseStack stack = new PoseStack();
            HardcodedAnimationManger.setupRotations(mob, stack, state.ageInTicks, state.bodyRot, state.partialTick, geo);
            state.extraRotation.set(stack.last().pose());
        }
    }

    @Override
    protected void setupRotations(State state, PoseStack poseStack, float bodyRot, float entityScale) {
        super.setupRotations(state, poseStack, bodyRot, entityScale);
        poseStack.mulPose(state.extraRotation);
    }

    @Override
    protected void scale(State state, PoseStack stack) {
        stack.scale(state.modelScale, state.modelScale, state.modelScale);
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return state.texture;
    }

    @Override
    protected RenderType getRenderType(State state, boolean visible, boolean translucent, boolean glowing) {
        return null;
    }

    protected void submitBody(PoseStack stack, SubmitNodeCollector collector, int light, State state) {
        var skin = MaidGeometry.skin(state.body);
        if (skin == null && state.actor != null && state.actor.submit(state, stack.last().pose(), light, getOverlayCoords(state, 0), collector)) {
            state.equipment.submit(stack, collector, light, state.outlineColor, state.actor);
            return;
        }
        if (state.body == null || state.texture == null) return;
        stack.pushPose();
        stack.mulPose(state.local);
        if (!state.isInvisible || !state.isInvisibleToPlayer || state.appearsGlowing()) {
            boolean faded = state.isInvisible && !state.isInvisibleToPlayer;
            var texture = skin == null ? state.texture : skin.texture();
            RenderType type = faded ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture);
            int overlay = getOverlayCoords(state, 0);
            float alpha = faded ? 0.15f : 1;
            if (skin != null) {
                MaidGeometry.submitSkin(state.body, skin, stack, collector, type, light, overlay, alpha, state.outlineColor);
            } else {
                MaidGeometry.submit(state.body, stack, collector, type, texture, light, overlay, alpha, state.outlineColor);
            }
        }
        state.equipment.submit(stack, collector, light, state.outlineColor, null);
        stack.popPose();
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, stack, collector, camera);
        MaidPreview.submit(state, stack, collector, camera);
    }
}
