package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.VanillaConfig;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ExperienceOrbRenderer;
import net.minecraft.client.renderer.entity.state.ExperienceOrbRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class ReplaceExperienceOrbRenderer extends ExperienceOrbRenderer {
    private static final Identifier POINT = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/entity/point_item.png");

    public ReplaceExperienceOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void submit(ExperienceOrbRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!VanillaConfig.REPLACE_XP_TEXTURE.get()) {
            super.submit(state, pose, collector, camera);
            return;
        }
        MaidSprite.draw(pose, collector, camera, RenderTypes.entityCutout(POINT), state.lightCoords,
                0x80FFFFFF, state.icon % 4, state.icon / 4, 4, 0.15F, -0.075F, 0.225F);
    }
}
