package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidGeometry;
import com.github.tartaricacid.touhoulittlemaid.client.resource.BedrockModelLoader;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.MiscConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.monster.EntityFairy;

import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

public class EntityFairyRenderer extends BedrockLivingRenderer<EntityFairy> {
    public EntityFairyRenderer(EntityRendererProvider.Context context) {
        super(context, 0.5F);
    }

    @Override
    public void extractRenderState(EntityFairy entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        boolean modern = MiscConfig.USE_NEW_MAID_FAIRY_MODEL.get();
        Identifier id = modern ? (entity.isBaby() ? BedrockModelLoader.BABY_MAID_FAIRY : BedrockModelLoader.NEW_MAID_FAIRY)
                : BedrockModelLoader.MAID_FAIRY;
        String folder = modern ? (entity.isBaby() ? "baby_maid_fairy" : "new_maid_fairy") : "maid_fairy";
        int variant = entity.getFairyTypeOrdinal();
        String suffix = modern && EntityFairy.RICK.equalsIgnoreCase(entity.getName().getString())
                ? "rick" : Integer.toString(variant >= 0 && variant <= 17 ? variant : 0);
        state.texture = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID,
                "textures/bedrock/entity/" + folder + "/maid_fairy_" + suffix + ".png");
        if (!entity.onGround()) state.extraRotation.rotate(Axis.XN.rotationDegrees(8));
        var body = BedrockModelLoader.<EntityFairy>getModel(id);
        if (body != null) {
            state.body = MaidGeometry.extract(body, () -> body.setupAnim(entity, state.walkAnimationPos,
                    state.walkAnimationSpeed, state.ageInTicks, state.yRot, state.xRot));
        }
    }
}
