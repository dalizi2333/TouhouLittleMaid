package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.BedrockPose;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidGeometry;
import com.github.tartaricacid.touhoulittlemaid.client.resource.BedrockModelLoader;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.VanillaConfig;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MagmaCubeRenderer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.monster.MagmaCube;

public class EntityMarisaYukkuriSlimeRender extends MagmaCubeRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/bedrock/entity/marisa_yukkuri.png");
    private static final ContextKey<BedrockPose> BODY = new ContextKey<>(TEXTURE);

    public EntityMarisaYukkuriSlimeRender(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void extractRenderState(MagmaCube slime, SlimeRenderState state, float partialTick) {
        super.extractRenderState(slime, state, partialTick);
        if (!VanillaConfig.REPLACE_SLIME_MODEL.get()) return;
        var model = BedrockModelLoader.<MagmaCube>getModel(BedrockModelLoader.MARISA_YUKKURI);
        if (model != null) {
            state.setRenderData(BODY, MaidGeometry.extract(model, () -> model.setupAnim(slime, state.walkAnimationPos,
                    state.walkAnimationSpeed, state.ageInTicks, state.yRot, state.xRot)));
        }
    }

    @Override
    public void submit(SlimeRenderState state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        BedrockPose body = state.getRenderData(BODY);
        if (body == null || state.isInvisible || state.appearsGlowing()) {
            super.submit(state, stack, collector, camera);
            return;
        }
        stack.pushPose();
        stack.scale(state.scale, state.scale, state.scale);
        setupRotations(state, stack, state.bodyRot, state.scale);
        stack.scale(-1, -1, 1);
        scale(state, stack);
        stack.translate(0, -1.501, 0);
        MaidGeometry.submit(body, stack, collector, RenderTypes.entityCutout(TEXTURE), TEXTURE, state.lightCoords,
                getOverlayCoords(state, 0), 1, state.outlineColor);
        stack.popPose();
        submitNameDisplay(state, stack, collector, camera);
    }
}
