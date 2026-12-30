package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.projectile.MaidFishingHook;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.entity.state.FishingHookRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class MaidFishingHookRenderer extends EntityRenderer<MaidFishingHook, FishingHookRenderState> {
    private final FishingHookRenderer vanilla;

    public MaidFishingHookRenderer(EntityRendererProvider.Context context) {
        super(context);
        vanilla = new FishingHookRenderer(context);
    }

    @Override
    public FishingHookRenderState createRenderState() {
        return new FishingHookRenderState();
    }

    @Override
    public void extractRenderState(MaidFishingHook fishingHook, FishingHookRenderState state, float partialTicks) {
        super.extractRenderState(fishingHook, state, partialTicks);
        EntityMaid maid = fishingHook.getMaidOwner();
        if (maid == null) {
            state.lineOriginOffset = Vec3.ZERO;
            return;
        }
        float lerpBodyRot;
        if (maid.getVehicle() instanceof LivingEntity vehicle) {
            lerpBodyRot = Mth.lerp(partialTicks, vehicle.yBodyRotO, vehicle.yBodyRot) * ((float) Math.PI / 180F);
        } else {
            lerpBodyRot = Mth.lerp(partialTicks, maid.yBodyRotO, maid.yBodyRot) * ((float) Math.PI / 180F);
        }
        double sin = Mth.sin(lerpBodyRot);
        double cos = Mth.cos(lerpBodyRot);

        double x1 = Mth.lerp(partialTicks, maid.xo, maid.getX()) - cos * 0.35D - sin * 0.8D;
        double y1 = maid.yo + maid.getEyeHeight() + (maid.getY() - maid.yo) * partialTicks - 0.45D;
        double z1 = Mth.lerp(partialTicks, maid.zo, maid.getZ()) - sin * 0.35D + cos * 0.8D;

        double x2 = Mth.lerp(partialTicks, fishingHook.xo, fishingHook.getX());
        double y2 = Mth.lerp(partialTicks, fishingHook.yo, fishingHook.getY()) + 0.25D;
        double z2 = Mth.lerp(partialTicks, fishingHook.zo, fishingHook.getZ());
        state.lineOriginOffset = new Vec3(x1 - x2, y1 - y2, z1 - z2);
    }

    @Override
    public void submit(FishingHookRenderState state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.lineOriginOffset != Vec3.ZERO) vanilla.submit(state, stack, collector, camera);
    }
}
