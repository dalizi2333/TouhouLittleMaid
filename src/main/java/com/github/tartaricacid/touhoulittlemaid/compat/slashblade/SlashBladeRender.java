package com.github.tartaricacid.touhoulittlemaid.compat.slashblade;

import com.github.tartaricacid.touhoulittlemaid.client.model.bedrock.BedrockModel;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.BedrockPose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess;
import mods.flammpfeil.slashblade.client.renderer.model.BladeModelManager;
import mods.flammpfeil.slashblade.client.renderer.util.BladeRenderState;
import mods.flammpfeil.slashblade.data.tag.SlashBladeEntityTypeTagProvider.EntityTypeTags;
import mods.flammpfeil.slashblade.init.DefaultResources;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import javax.annotation.Nullable;

/** 女仆主手在拔刀剑的通用渲染层排除表中。副手仍由该层提交。 */
public record SlashBladeRender(ItemStack stack, @Nullable Identifier model, Identifier texture,
                               String part, Matrix4f sheath, Matrix4f blade) {
    @Nullable
    public static SlashBladeRender extract(Mob maid, BedrockModel<Mob> body, boolean geo, float partialTick) {
        if (!maid.getType().builtInRegistryHolder().is(EntityTypeTags.RENDER_LAYER_BLACKLIST)) return null;
        var held = maid.getMainHandItem();
        var state = BladeStateAccess.of(held).orElse(null);
        if (state == null) return null;
        var pose = new PoseStack();
        var side = maid.getMainArm() == HumanoidArm.RIGHT ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
        var locator = body.getModelMap().get(side == HumanoidArm.LEFT ? "LeftWaistLocator" : "RightWaistLocator");
        if (locator != null) {
            pose.mulPose(BedrockPose.anchor(locator));
        } else if (body.hasWaistPositioningModel(side)) {
            body.translateToPositioningWaist(side, pose);
        } else {
            pose.translate(side == HumanoidArm.LEFT ? 0.25 : -0.25, geo ? 1.25 : 0.85, 0);
            pose.mulPose(Axis.XP.rotationDegrees(-20));
        }
        pose.translate(0, 0, geo ? -0.7 : -0.5);
        float scale = geo ? 0.01F : 0.007F;
        pose.scale(scale, scale, scale);
        pose.mulPose(Axis.YP.rotationDegrees(side == HumanoidArm.LEFT ? 90 : -90));
        Matrix4f sheath = new Matrix4f(pose.last().pose());
        long time = maid.level().getGameTime() - state.getLastActionTime();
        if (time >= 0 && time < 5) {
            pose.translate(0, 0, -0.5 / scale);
            pose.mulPose(Axis.YP.rotationDegrees(60 + (time + partialTick) * 48));
            pose.mulPose(Axis.XP.rotationDegrees(90));
        }
        return new SlashBladeRender(held.copy(), state.getModel().orElse(null),
                state.getTexture().orElse(DefaultResources.resourceDefaultTexture),
                state.isBroken() ? "blade_damaged" : "blade", sheath, new Matrix4f(pose.last().pose()));
    }

    public void submit(PoseStack pose, SubmitNodeCollector nodes, int light) {
        draw(pose, nodes, light, "sheath", sheath);
        draw(pose, nodes, light, part, blade);
    }

    private void draw(PoseStack pose, SubmitNodeCollector nodes, int light, String name, Matrix4f anchor) {
        var obj = BladeModelManager.getInstance().getModel(model);
        pose.pushPose();
        try {
            pose.mulPose(anchor);
            BladeRenderState.renderOverrided(stack, obj, name, texture, pose, nodes, light);
            BladeRenderState.renderOverridedLuminous(stack, obj, name + "_luminous", texture, pose, nodes, light);
        } finally {
            pose.popPose();
        }
    }
}
