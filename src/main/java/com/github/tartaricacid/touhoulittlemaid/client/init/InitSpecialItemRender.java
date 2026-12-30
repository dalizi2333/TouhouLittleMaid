package com.github.tartaricacid.touhoulittlemaid.client.init;

import net.minecraft.client.renderer.item.ItemModel;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.VanillaConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.Map;
import java.util.function.Supplier;

@EventBusSubscriber(value = Dist.CLIENT)
public final class InitSpecialItemRender {
    @SubscribeEvent
    public static void onBakedModel(ModelEvent.ModifyBakingResult event) {
        var models = event.getBakingResult().itemStackModels();
        replace(models, Items.TOTEM_OF_UNDYING, "life_point", () -> VanillaConfig.REPLACE_TOTEM_TEXTURE.get());
        replace(models, Items.EXPERIENCE_BOTTLE, "point_item", () -> VanillaConfig.REPLACE_XP_BOTTLE_TEXTURE.get());
    }

    private static void replace(Map<Identifier, ItemModel> models, Item item, String id, Supplier<Boolean> enabled) {
        ItemModel replacement = models.get(Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, id));
        if (replacement != null) {
            models.computeIfPresent(BuiltInRegistries.ITEM.getKey(item), (key, base) ->
                    (out, stack, resolver, context, level, owner, seed) -> (enabled.get() ? replacement : base)
                            .update(out, stack, resolver, context, level, owner, seed));
        }
    }
}
