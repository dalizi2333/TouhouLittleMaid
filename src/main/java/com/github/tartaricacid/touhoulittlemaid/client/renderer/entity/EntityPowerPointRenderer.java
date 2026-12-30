package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.item.EntityPowerPoint;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class EntityPowerPointRenderer extends EntityRenderer<EntityPowerPoint, MaidSprite.State> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/entity/power_point.png");

    public EntityPowerPointRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public MaidSprite.State createRenderState() {
        return new MaidSprite.State();
    }

    @Override
    public void extractRenderState(EntityPowerPoint entity, MaidSprite.State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.column = entity.getIcon() % 4;
        state.row = entity.getIcon() / 4;
    }

    @Override
    public void submit(MaidSprite.State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        MaidSprite.draw(pose, collector, camera, RenderTypes.entityTranslucent(TEXTURE), state.lightCoords,
                0x80FFFFFF, state.column, state.row, 4, 0.3F, -0.075F, 0.525F);
        super.submit(state, pose, collector, camera);
    }
}
