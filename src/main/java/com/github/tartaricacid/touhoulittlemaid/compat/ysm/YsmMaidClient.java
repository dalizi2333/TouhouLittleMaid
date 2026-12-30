package com.github.tartaricacid.touhoulittlemaid.compat.ysm;

import com.github.tartaricacid.simplebedrockmodel.client.bedrock.model.BedrockPart;
import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.client.model.bedrock.BedrockModel;
import com.github.tartaricacid.touhoulittlemaid.compat.ysm.event.OpenYsmMaidScreenEvent;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.network.message.YsmMaidModelPackage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.UUID;

@EventBusSubscriber(modid = TouhouLittleMaid.AIC_ID, value = Dist.CLIENT)
public final class YsmMaidClient {
    @SubscribeEvent
    public static void open(OpenYsmMaidScreenEvent event) {
        if (!YsmCompat.isInstalled()) return;
        var maid = event.getMaid();
        int id = maid.getId();
        String folder = maid.isYsmModel() ? maid.getYsmModelId() : "";
        int texture = YsmCompat.index(maid.getYsmModelTexture());
        // setScreen 只会调用 removed。切进非容器选择器前需结束双端菜单会话。
        if (Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> inventory) inventory.onClose();
        Bridge.select(id, maid.getUUID(), folder, texture);
    }

    // 仅加载 ysm_aic 时才解析外部类型。选择结果没有玩家皮肤的会话句柄或模型数据。
    private static class Bridge {
        // Older 3.0.1 development jars expose the same version without the collector overload.
        private static final boolean PACK_PASS = hasPackPass();

        private static boolean hasPackPass() {
            try {
                com.elfmcys.ysm.client.render.gpu.PlayerModels.class.getMethod("submitLocalActor",
                        int.class, UUID.class, String.class, int.class, LivingEntityRenderState.class, Matrix4fc.class,
                        boolean.class, Vector3fc.class, Vector3fc.class, int.class, int.class, SubmitNodeCollector.class);
                return true;
            } catch (NoSuchMethodException missing) {
                return false;
            }
        }

        static void select(int id, UUID identity, String folder, int texture) {
            com.elfmcys.ysm.client.render.gpu.PlayerModels.openActorSelector(
                    Component.translatable("gui.touhou_little_maid.local_actor"), folder, texture, (model, index) ->
                            ClientPacketDistributor.sendToServer(new YsmMaidModelPackage(id, identity, model, index)));
        }

        static boolean draw(Actor actor, LivingEntityRenderState state, Matrix4fc pose, int light, int overlay, SubmitNodeCollector collector) {
            if (!PACK_PASS) {
                return com.elfmcys.ysm.client.render.gpu.PlayerModels.submitLocalActor(actor.id, actor.uuid, actor.folder,
                        actor.texture, state, pose, actor.seated, actor.left, actor.right, light, overlay);
            }
            return com.elfmcys.ysm.client.render.gpu.PlayerModels.submitLocalActor(actor.id, actor.uuid, actor.folder,
                    actor.texture, state, pose, actor.seated, actor.left, actor.right, light, overlay, collector);
        }

        static boolean hand(UUID id, boolean left, Matrix4f target) {
            return com.elfmcys.ysm.client.render.gpu.PlayerModels.copyLocalActorHand(id, left, target);
        }
    }

    private static Vector3fc rotation(BedrockPart arm) {
        return arm == null ? null : new Vector3f(arm.xRot, arm.yRot, arm.zRot);
    }

    public static Actor extract(EntityMaid maid, BedrockModel<Mob> model) {
        var left = model.getLeftArm();
        var right = model.getRightArm();
        return new Actor(maid.getId(), maid.getUUID(), maid.getYsmModelId(), YsmCompat.index(maid.getYsmModelTexture()),
                maid.isMaidInSittingPose(), rotation(left != null ? left : model.getModelMap().get("LeftArm")),
                rotation(right != null ? right : model.getModelMap().get("RightArm")));
    }

    public record Actor(int id, UUID uuid, String folder, int texture, boolean seated, Vector3fc left, Vector3fc right) {
        public boolean hand(boolean leftHand, Matrix4f target) {
            return Bridge.hand(uuid, leftHand, target);
        }

        public boolean submit(LivingEntityRenderState state, Matrix4fc pose, int light, int overlay, SubmitNodeCollector collector) {
            return Bridge.draw(this, state, pose, light, overlay, collector);
        }
    }
}
