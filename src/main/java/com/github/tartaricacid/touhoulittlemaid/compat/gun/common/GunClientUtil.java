package com.github.tartaricacid.touhoulittlemaid.compat.gun.common;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.renderer.item.GunItemRendererWrapper;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Mob;

import com.github.tartaricacid.touhoulittlemaid.api.entity.IMaid;
import com.github.tartaricacid.touhoulittlemaid.client.animation.script.ModelRendererWrapper;
import com.github.tartaricacid.touhoulittlemaid.compat.gun.tacz.TacCompat;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

public final class GunClientUtil {
    /** 女仆有独立的装备层，不会经过 TaCZ 针对原版 ItemInHandLayer 的主手判定。 */
    public static void submitMainHand(ItemStackRenderState item, PoseStack pose, SubmitNodeCollector nodes,
                                      int light, int outline) {
        boolean previous = GunItemRendererWrapper.IS_MAIN_HAND_SUBMIT;
        try {
            GunItemRendererWrapper.IS_MAIN_HAND_SUBMIT = true;
            item.submit(pose, nodes, light, OverlayTexture.NO_OVERLAY, outline);
        } finally {
            GunItemRendererWrapper.IS_MAIN_HAND_SUBMIT = previous;
        }
    }

    public static boolean onHoldGun(IMaid maid, @Nullable ModelRendererWrapper armLeft, @Nullable ModelRendererWrapper armRight) {
        Mob mob = maid.asEntity();
        if (mob == null) {
            return false;
        }
        ItemStack handItem = mob.getMainHandItem();
        var gunId = TacCompat.getGunId(handItem);
        if (gunId == null) {
            return false;
        }
        if (gunId.equals(TacCompat.MINIGUN_ID)) {
            if (armLeft != null) {
                armLeft.setRotateAngleX(-1.45f);
                armLeft.setRotateAngleY(1f);
            }
            if (armRight != null) {
                armRight.setRotateAngleX(0.75f);
                armRight.setRotateAngleY(0);
            }
            return true;
        }

        if (armLeft != null) {
            armLeft.setRotateAngleX(-1.75f);
            armLeft.setRotateAngleY(0.5f);
        }
        if (armRight != null) {
            armRight.setRotateAngleX(-1.65f);
            armRight.setRotateAngleY(-0.174f);
        }
        return true;
    }
}
