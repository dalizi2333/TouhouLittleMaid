package com.github.tartaricacid.touhoulittlemaid.mixin.client;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.FishingRodCast;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

@Mixin(FishingRodCast.class)
public class ItemPropertiesMixin {
    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private void tlmFishing(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed,
                            ItemDisplayContext context, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof EntityMaid maid && maid.getMainHandItem() == stack) {
            cir.setReturnValue(maid.hasFishingHook());
        }
    }
}
