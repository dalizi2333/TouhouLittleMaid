package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.projectile.EntityDanmaku;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class EntityDanmakuRenderer extends EntityRenderer<EntityDanmaku, MaidSprite.State> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/entity/danmaku.png");

    public EntityDanmakuRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public MaidSprite.State createRenderState() {
        return new MaidSprite.State();
    }

    @Override
    public void extractRenderState(EntityDanmaku entity, MaidSprite.State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.column = entity.getColor().ordinal();
        state.row = entity.getDanmakuType().ordinal();
        state.size = (float) entity.getDanmakuType().getSize();
    }

    @Override
    public void submit(MaidSprite.State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        MaidSprite.draw(pose, collector, camera, RenderTypes.entityTranslucent(TEXTURE), state.lightCoords,
                -1, state.column, state.row, 13, state.size, -state.size, state.size);
        super.submit(state, pose, collector, camera);
    }
}
