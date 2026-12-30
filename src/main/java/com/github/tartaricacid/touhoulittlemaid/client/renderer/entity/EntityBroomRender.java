package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidGeometry;
import com.github.tartaricacid.touhoulittlemaid.client.resource.BedrockModelLoader;
import com.github.tartaricacid.touhoulittlemaid.entity.item.EntityBroom;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

import static com.github.tartaricacid.touhoulittlemaid.client.resource.BedrockModelLoader.BROOM;

public class EntityBroomRender extends BedrockLivingRenderer<EntityBroom> {
    public EntityBroomRender(EntityRendererProvider.Context context) {
        super(context, 0.5F);
    }

    @Override
    public void extractRenderState(EntityBroom entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        Identifier id = BedrockModelLoader.BROOM;
        state.texture = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/bedrock/entity/broom.png");
        var body = BedrockModelLoader.<EntityBroom>getModel(id);
        if (body != null) {
            state.body = MaidGeometry.extract(body, () -> body.setupAnim(entity, state.walkAnimationPos,
                    state.walkAnimationSpeed, state.ageInTicks, state.yRot, state.xRot));
        }
    }
}
