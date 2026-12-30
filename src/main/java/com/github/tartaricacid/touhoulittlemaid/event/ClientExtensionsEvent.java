package com.github.tartaricacid.touhoulittlemaid.event;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.block.BlockAltar;
import com.github.tartaricacid.touhoulittlemaid.block.BlockGarageKit;
import com.github.tartaricacid.touhoulittlemaid.block.BlockStatue;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitBlocks;
import com.github.tartaricacid.touhoulittlemaid.init.InitRecipes;
import com.github.tartaricacid.touhoulittlemaid.item.ItemEntityPlaceholder;

import com.google.common.reflect.TypeToken;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

import java.util.List;

@EventBusSubscriber(modid = TouhouLittleMaid.AIC_ID, value = Dist.CLIENT)
public class ClientExtensionsEvent {
    public static final ContextKey<Boolean> CARRYING_MAID = new ContextKey<>(Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "carrying_maid"));

    @SubscribeEvent
    public static void renderState(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {},
                (entity, state) -> state.setRenderData(CARRYING_MAID,
                        entity instanceof Player && entity.getFirstPassenger() instanceof EntityMaid));
    }

    @SubscribeEvent
    public static void RegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerBlock(new BlockAltar.Client(), InitBlocks.ALTAR.get());
        event.registerBlock(new BlockGarageKit.Client(), InitBlocks.GARAGE_KIT.get());
        event.registerBlock(new BlockStatue.Client(), InitBlocks.STATUE.get());
    }

    @SubscribeEvent
    public static void recipesReceived(RecipesReceivedEvent event) {
        if (event.getRecipeTypes().contains(InitRecipes.ALTAR_CRAFTING.get())) {
            ItemEntityPlaceholder.setCreativeRecipes(event.getRecipeMap().byType(InitRecipes.ALTAR_CRAFTING.get()).stream()
                    .filter(holder -> !holder.value().isItemCraft()).map(holder -> holder.value().getRecipeString()).toList());
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        ItemEntityPlaceholder.setCreativeRecipes(List.of());
    }
}
