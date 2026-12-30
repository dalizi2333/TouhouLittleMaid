package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.client.model.bedrock.SimpleBedrockModel;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.BedrockPose;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidGeometry;
import com.github.tartaricacid.touhoulittlemaid.client.resource.BedrockModelLoader;
import com.github.tartaricacid.touhoulittlemaid.entity.item.EntityTombstone;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

import java.util.Objects;

import static com.github.tartaricacid.touhoulittlemaid.client.resource.BedrockModelLoader.TOMBSTONE;

public class EntityTombstoneRenderer extends EntityRenderer<EntityTombstone, EntityTombstoneRenderer.State> {
    private static final Identifier DEFAULT_TEXTURE = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/bedrock/entity/tombstone/tombstone_overworld.png");
    private static final Identifier THE_NETHER_TEXTURE = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/bedrock/entity/tombstone/tombstone_the_nether.png");
    private static final Identifier THE_END_TEXTURE = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/bedrock/entity/tombstone/tombstone_the_end.png");
    private static final Identifier TWILIGHT_FOREST_TEXTURE = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/bedrock/entity/tombstone/tombstone_twilight_forest.png");
    private static final Identifier AETHER_TEXTURE = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/bedrock/entity/tombstone/tombstone_aether.png");

    private static final Identifier TWILIGHT_FOREST_LEVEL_ID = Identifier.fromNamespaceAndPath("twilightforest", "twilight_forest");
    private final static Identifier AETHER_LEVEL_ID = Identifier.fromNamespaceAndPath("aether", "the_aether");

    private static final int NAME_SHOW_DISTANCE = 64;
    private final SimpleBedrockModel<EntityTombstone> tombstoneModel;

    public EntityTombstoneRenderer(EntityRendererProvider.Context manager) {
        super(manager);
        tombstoneModel = Objects.requireNonNull(BedrockModelLoader.getModel(TOMBSTONE));
    }

    public static final class State extends EntityRenderState {
        private BedrockPose body;
        private Identifier texture;
        private Component maid;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityTombstone entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.texture = getTextureLocation(entity);
        state.body = MaidGeometry.extract(tombstoneModel, () -> tombstoneModel.setupAnim(entity, 0, 0, -0.1f, 0, 0));
        state.maid = entity.getMaidName();
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        stack.pushPose();
        stack.scale(-1, -1, 1);
        stack.translate(0, -1.501, 0);
        MaidGeometry.submit(state.body, stack, collector, RenderTypes.entityCutout(state.texture), state.texture,
                state.lightCoords, OverlayTexture.NO_OVERLAY, 1, state.outlineColor);
        stack.popPose();
        if (!state.maid.getString().isEmpty() && state.distanceToCameraSq < NAME_SHOW_DISTANCE * NAME_SHOW_DISTANCE) {
            stack.pushPose();
            stack.translate(0, 1.6, 0);
            stack.mulPose(camera.orientation);
            stack.scale(0.025F, -0.025F, 0.025F);
            var display = Component.translatable("entity.touhou_little_maid.tombstone.display")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.UNDERLINE);
            label(stack, collector, display, 0, state.lightCoords);
            label(stack, collector, state.maid, -10, state.lightCoords);
            stack.popPose();
        }
        super.submit(state, stack, collector, camera);
    }

    private void label(PoseStack pose, SubmitNodeCollector collector, Component text, float y, int light) {
        collector.submitText(pose, -getFont().width(text) / 2.0F, y, text.getVisualOrderText(), false,
                Font.DisplayMode.NORMAL, light, -1, 0x40000000, 0);
    }

    private Identifier getTextureLocation(EntityTombstone entity) {
        Identifier dimension = entity.level.dimension().identifier();
        if (dimension.equals(Level.NETHER.identifier())) {
            return THE_NETHER_TEXTURE;
        }
        if (dimension.equals(Level.END.identifier())) {
            return THE_END_TEXTURE;
        }
        if (dimension.equals(TWILIGHT_FOREST_LEVEL_ID)) {
            return TWILIGHT_FOREST_TEXTURE;
        }
        if (dimension.equals(AETHER_LEVEL_ID)) {
            return AETHER_TEXTURE;
        }
        return DEFAULT_TEXTURE;
    }
}
