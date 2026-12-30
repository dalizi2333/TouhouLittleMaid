package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.github.tartaricacid.touhoulittlemaid.client.resource.CustomPackLoader;
import com.github.tartaricacid.touhoulittlemaid.entity.item.EntityChair;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class EntityChairRenderer extends BedrockLivingRenderer<EntityChair> {
    private static final String DEFAULT_CHAIR_ID = "touhou_little_maid:cushion";
    public static boolean renderHitBox = true;

    public EntityChairRenderer(EntityRendererProvider.Context context) {
        super(context, 0);
    }

    @Override
    protected AABB getBoundingBoxForCulling(EntityChair entity) {
        var library = CustomPackLoader.CHAIR_MODELS;
        String id = entity.getModelId();
        float scale = library.getInfo(id).map(info -> info.getRenderEntityScale()).orElse(1.0F);
        return bounds(entity, library.getModel(id).orElse(null), scale, super.getBoundingBoxForCulling(entity));
    }

    @Override
    public void extractRenderState(EntityChair chair, State state, float partialTick) {
        super.extractRenderState(chair, state, partialTick);
        var library = CustomPackLoader.CHAIR_MODELS;
        String requested = chair.getModelId();
        String key = library.getModel(requested).isPresent() ? requested : DEFAULT_CHAIR_ID;
        var info = library.getInfo(key).orElse(null);
        if (info == null) return;
        state.texture = info.getTexture();
        state.modelScale = info.getRenderEntityScale();
        extractModel(chair, state, library.getModel(key).orElse(null), library.getAnimation(key).orElse(List.of()),
                info.isGeckoModel(), () -> {});
    }

    @Override
    protected void setupRotations(State state, PoseStack stack, float bodyRot, float entityScale) {
        stack.mulPose(Axis.YP.rotationDegrees(180 - bodyRot));
    }

    @Override
    protected boolean shouldShowName(EntityChair entity, double distance) {
        return entity.shouldShowName();
    }
}
