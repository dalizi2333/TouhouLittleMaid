package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.api.ILittleMaid;
import com.github.tartaricacid.touhoulittlemaid.api.client.render.MaidRenderState;
import com.github.tartaricacid.touhoulittlemaid.api.entity.IMaid;
import com.github.tartaricacid.touhoulittlemaid.api.event.client.RenderMaidEvent;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.chatbubble.ChatBubbleRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.chatbubble.EntityGraphics;
import com.github.tartaricacid.touhoulittlemaid.client.resource.CustomPackLoader;
import com.github.tartaricacid.touhoulittlemaid.client.resource.models.MaidModels;
import com.github.tartaricacid.touhoulittlemaid.compat.ysm.YsmCompat;
import com.github.tartaricacid.touhoulittlemaid.compat.ysm.YsmMaidClient;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.MaidConfig;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

import java.util.List;

public class EntityMaidRenderer extends BedrockLivingRenderer<Mob> {
    public static final String DEFAULT_MODEL_ID = "touhou_little_maid:hakurei_reimu";

    private final ChatBubbleRenderer chat = new ChatBubbleRenderer(this);

    public EntityMaidRenderer(EntityRendererProvider.Context context) {
        super(context, 0.5f);
        for (var extension : TouhouLittleMaid.EXTENSIONS) {
            if (extension instanceof ILittleMaid.Client client) client.addAdditionMaidLayer(this, context);
        }
    }

    @Override
    protected AABB getBoundingBoxForCulling(Mob mob) {
        var box = super.getBoundingBoxForCulling(mob);
        IMaid maid = IMaid.convert(mob);
        if (maid == null) return box;
        var library = CustomPackLoader.MAID_MODELS;
        String id = maid.getModelId();
        float scale = library.getInfo(id).map(info -> info.getRenderEntityScale()).orElse(1.0F);
        return bounds(mob, library.getModel(id).orElse(null), scale, box);
    }

    @Override
    public void extractRenderState(Mob mob, State state, float partialTick) {
        super.extractRenderState(mob, state, partialTick);
        IMaid maid = IMaid.convert(mob);
        if (maid == null) return;
        var library = CustomPackLoader.MAID_MODELS;
        var entity = maid.asStrictMaid();
        if (entity != null && MaidConfig.GLOBAL_MAID_SHOW_CHAT_BUBBLE.get() && entity.getConfigManager().isChatBubbleShow()) {
            var anchor = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getViewYRot(partialTick));
            var messages = entity.getChatBubbleManager().getChatBubbleDataCollection();
            if (anchor != null && messages != null && !messages.isEmpty()) {
                state.bubbleOffset = anchor.add(0, entity.isMaidInSittingPose() ? 0.25 : 0.5, 0);
                EntityGraphics graphics = new EntityGraphics(new PoseStack(), entity, state.lightCoords, partialTick);
                chat.render(graphics);
                state.bubbles = graphics.finish();
            }
        }
        String requested = maid.getModelId();
        String key = library.getModel(requested).isPresent() ? requested : DEFAULT_MODEL_ID;
        var data = new MaidModels.ModelData(library.getModel(key).orElse(null), library.getInfo(key).orElse(null),
                library.getAnimation(key).orElse(List.of()));
        NeoForge.EVENT_BUS.post(new RenderMaidEvent(maid, data));
        var model = data.getModel();
        var info = data.getInfo();
        if (model == null || info == null) return;
        state.modelScale = info.getRenderEntityScale();
        state.texture = info.getTexture();
        extractModel(mob, state, model, data.getAnimations(), info.isGeckoModel(),
                () -> {
                    if (entity != null && YsmCompat.isInstalled() && entity.isYsmModel() && entity.renderState == MaidRenderState.ENTITY) {
                        state.actor = YsmMaidClient.extract(entity, model);
                    }
                    state.equipment.extract(itemModelResolver, maid, model, info, state.partialTick);
                });
        if (mob.getVehicle() instanceof Player && !info.isGeckoModel()) {
            var lift = new Matrix4f().translation(-0.375F, 0.8325F, 0.375F)
                    .rotate(Axis.ZN.rotationDegrees(65)).rotate(Axis.YN.rotationDegrees(-80));
            lift.mul(state.extraRotation, state.extraRotation);
        }
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, stack, collector, camera);
        if (state.bubbleOffset != null && !state.bubbles.isEmpty()) {
            stack.pushPose();
            stack.translate(state.bubbleOffset);
            stack.mulPose(camera.orientation);
            stack.mulPose(Axis.YP.rotationDegrees(180));
            stack.scale(-0.025F, -0.025F, 0.025F);
            for (var draw : state.bubbles) draw.submit(stack, collector);
            stack.popPose();
        }
    }

    public EntityRenderDispatcher getDispatcher() {
        return this.entityRenderDispatcher;
    }
}
