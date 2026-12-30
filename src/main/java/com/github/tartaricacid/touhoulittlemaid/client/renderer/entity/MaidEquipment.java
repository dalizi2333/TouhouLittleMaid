package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.github.tartaricacid.simplebedrockmodel.client.bedrock.model.BedrockPart;
import com.github.tartaricacid.touhoulittlemaid.api.entity.IMaid;
import com.github.tartaricacid.touhoulittlemaid.client.model.bedrock.BedrockModel;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.BedrockPose;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidGeometry;
import com.github.tartaricacid.touhoulittlemaid.client.resource.BedrockModelLoader;
import com.github.tartaricacid.touhoulittlemaid.client.resource.pojo.MaidModelInfo;
import com.github.tartaricacid.touhoulittlemaid.compat.gun.common.GunClientUtil;
import com.github.tartaricacid.touhoulittlemaid.compat.gun.tacz.TacCompat;
import com.github.tartaricacid.touhoulittlemaid.compat.slashblade.SlashBladeCompat;
import com.github.tartaricacid.touhoulittlemaid.compat.slashblade.SlashBladeRender;
import com.github.tartaricacid.touhoulittlemaid.compat.ysm.YsmMaidClient;
import com.github.tartaricacid.touhoulittlemaid.entity.backpack.BackpackManager;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** 装备提取与动画在同一时刻完成。提交时不再访问实体和共享的可变骨骼。 */
final class MaidEquipment {
    private record Item(Matrix4f transform, ItemStackRenderState model, ItemDisplayContext context, boolean firearm) {
        void place(PoseStack pose, YsmMaidClient.Actor actor) {
            if (actor != null && (context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                    || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)) {
                Matrix4f hand = new Matrix4f();
                if (actor.hand(context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND, hand)) {
                    pose.mulPose(hand);
                    pose.mulPose(Axis.XP.rotationDegrees(-90));
                    pose.mulPose(Axis.YP.rotationDegrees(180));
                    pose.translate(0, 0.125, -0.0625);
                    return;
                }
            }
            pose.mulPose(transform);
        }
    }

    private final List<Item> items = new ArrayList<>(4);
    private SlashBladeRender blade;
    private BedrockPose backpack;
    private Matrix4f backpackTransform;
    private Identifier backpackTexture;

    void clear() {
        items.clear();
        blade = null;
        backpack = null;
        backpackTransform = null;
        backpackTexture = null;
    }

    void extract(ItemModelResolver resolver, IMaid maid, BedrockModel<Mob> model, MaidModelInfo info, float partialTick) {
        Mob mob = maid.asEntity();
        boolean left = mob.getMainArm() == HumanoidArm.LEFT;
        if (SlashBladeCompat.isSlashBladeItem(mob.getMainHandItem())) {
            blade = SlashBladeRender.extract(mob, model, info.isGeckoModel(), partialTick);
        } else {
            hand(resolver, mob, model, mob.getMainHandItem(), left);
        }
        if (!TacCompat.isGun(mob.getMainHandItem()) && !TacCompat.isGun(mob.getOffhandItem())) {
            hand(resolver, mob, model, mob.getOffhandItem(), !left);
        }
        if (info.isShowCustomHead()) {
            BedrockPart head = model.hasHead() ? model.getHead() : model.getModelMap().get("Head");
            var item = mob.getItemBySlot(EquipmentSlot.HEAD);
            if (head != null && !item.isEmpty()) {
                var stack = new PoseStack();
                stack.mulPose(BedrockPose.anchor(head));
                CustomHeadLayer.translateToHead(stack, CustomHeadLayer.Transforms.DEFAULT);
                item(resolver, mob, item, ItemDisplayContext.HEAD, stack);
            }
        }

        if (!info.isShowBackpack() || mob.isSleeping() || mob.isInvisible()) return;
        var entity = maid.asStrictMaid();
        var type = entity != null && entity.getConfigManager().isShowBackpack()
                ? maid.getMaidBackpackType() : BackpackManager.getEmptyBackpack();
        var view = type.appearance();
        var mesh = view.model() == null ? null : BedrockModelLoader.getModel(view.model());
        if (mesh != null && view.texture() != null) {
            var stack = new PoseStack();
            stack.scale(1.01f, 1.01f, 1.01f);
            var anchor = model.hasBackpackPositioningModel() ? model.getBackpackPositioningModel() : model.getModelMap().get("BackpackLocator");
            if (anchor != null) {
                stack.mulPose(BedrockPose.anchor(anchor));
                stack.translate(0, -15.0 / 16, 0.25);
            } else {
                stack.translate(0, -0.5, 0.25);
            }
            backpackTransform = new Matrix4f(stack.last().pose());
            backpack = MaidGeometry.extract(mesh, () -> {});
            backpackTexture = view.texture();
        }
        ItemStack displayed = maid.getBackpackShowItem();
        if (!displayed.isEmpty() && (entity == null || entity.getConfigManager().isShowBackItem())) {
            PoseStack stack = new PoseStack();
            stack.mulPose(Axis.ZP.rotationDegrees(180));
            stack.mulPose(Axis.XP.rotationDegrees(180));
            stack.translate(0, 0.5, -0.25);
            if (view.pitch() != 0) stack.mulPose(Axis.XP.rotationDegrees(view.pitch()));
            stack.translate(0, view.y(), view.z());
            item(resolver, mob, displayed, ItemDisplayContext.FIXED, stack);
        }
    }

    private void hand(ItemModelResolver resolver, Mob mob, BedrockModel<Mob> model, ItemStack held, boolean left) {
        if (held.isEmpty()) return;
        var side = left ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
        var arm = left ? model.getLeftArm() : model.getRightArm();
        var locator = model.getArmPositioningModel(side);
        String prefix = left ? "Left" : "Right";
        if (locator == null) locator = model.getModelMap().get(prefix + "HandLocator");
        if (arm == null) arm = model.getModelMap().get(prefix + "Arm");
        if (locator == null && arm == null) return;
        PoseStack pose = new PoseStack();
        if (locator != null) {
            if (locator.getParent() == null && arm != null) pose.mulPose(BedrockPose.anchor(arm));
            pose.mulPose(BedrockPose.anchor(locator));
        } else {
            pose.mulPose(BedrockPose.anchor(arm));
        }
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        if (locator != null) {
            pose.translate(0, 0.125, -0.0625);
        } else {
            pose.translate((left ? -1 : 1) / 16.0, 0.125, -0.525);
        }
        item(resolver, mob, held, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, pose);
    }

    private void item(ItemModelResolver resolver, Mob mob, ItemStack stack, ItemDisplayContext context, PoseStack pose) {
        ItemStackRenderState rendered = new ItemStackRenderState();
        resolver.updateForLiving(rendered, stack, context, mob);
        if (!rendered.isEmpty()) {
            var main = mob.getMainArm() == HumanoidArm.LEFT ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                    : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            items.add(new Item(new Matrix4f(pose.last().pose()), rendered, context, context == main && TacCompat.isGun(stack)));
        }
    }

    void submit(PoseStack pose, SubmitNodeCollector collector, int light, int outline, YsmMaidClient.Actor actor) {
        if (blade != null) blade.submit(pose, collector, light);
        for (Item item : items) {
            pose.pushPose();
            try {
                item.place(pose, actor);
                if (item.firearm) {
                    GunClientUtil.submitMainHand(item.model, pose, collector, light, outline);
                } else {
                    item.model.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, outline);
                }
            } finally {
                pose.popPose();
            }
        }
        if (backpack != null) {
            pose.pushPose();
            pose.mulPose(backpackTransform);
            MaidGeometry.submit(backpack, pose, collector, RenderTypes.entityCutout(backpackTexture),
                    backpackTexture, light, OverlayTexture.NO_OVERLAY, 1, outline);
            pose.popPose();
        }
    }
}
