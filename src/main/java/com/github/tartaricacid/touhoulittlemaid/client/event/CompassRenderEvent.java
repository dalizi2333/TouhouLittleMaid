package com.github.tartaricacid.touhoulittlemaid.client.event;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitItems;
import com.github.tartaricacid.touhoulittlemaid.item.ItemKappaCompass;
import com.github.tartaricacid.touhoulittlemaid.util.RenderHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;

@EventBusSubscriber(modid = TouhouLittleMaid.AIC_ID, value = Dist.CLIENT)
public class CompassRenderEvent {
    @SubscribeEvent
    public static void onRender(ExtractLevelRenderStateEvent event) {
        try (var ignored = event.getLevelRenderer().collectPerFrameGizmos()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            ItemStack stack = mc.player.getMainHandItem();
            if (stack.getItem() != InitItems.KAPPA_COMPASS.get()) {
                stack = mc.player.getOffhandItem();
                if (stack.getItem() != InitItems.KAPPA_COMPASS.get()) {
                    return;
                }
            }
            if (!ItemKappaCompass.hasKappaCompassData(stack)) {
                return;
            }
            Identifier dimension = ItemKappaCompass.getDimension(stack);
            if (dimension != null && !mc.player.level.dimension().identifier().equals(dimension)) {
                return;
            }
            RenderHelper.schedule(ItemKappaCompass.getPoint(Activity.WORK, stack), ItemKappaCompass.getPoint(Activity.IDLE, stack),
                    ItemKappaCompass.getPoint(Activity.REST, stack));
        }
    }
}
