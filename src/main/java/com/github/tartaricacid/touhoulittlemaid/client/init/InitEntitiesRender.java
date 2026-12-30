package com.github.tartaricacid.touhoulittlemaid.client.init;

import com.github.tartaricacid.touhoulittlemaid.client.model.DebugFloorModel;
import com.github.tartaricacid.touhoulittlemaid.client.model.NewEntityFairyModel;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.*;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.tileentity.*;
import com.github.tartaricacid.touhoulittlemaid.entity.item.*;
import com.github.tartaricacid.touhoulittlemaid.entity.monster.EntityFairy;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.projectile.EntityDanmaku;
import com.github.tartaricacid.touhoulittlemaid.entity.projectile.EntityThrowPowerPoint;
import com.github.tartaricacid.touhoulittlemaid.entity.projectile.MaidFishingHook;
import com.github.tartaricacid.touhoulittlemaid.tileentity.*;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(value = Dist.CLIENT)
public final class InitEntitiesRender {
    @SubscribeEvent
    public static void onEntityRenderers(EntityRenderersEvent.RegisterRenderers evt) {

        evt.registerEntityRenderer(EntityMaid.TYPE, EntityMaidRenderer::new);

        evt.registerEntityRenderer(EntityChair.TYPE, EntityChairRenderer::new);

        evt.registerEntityRenderer(EntityFairy.TYPE, EntityFairyRenderer::new);

        evt.registerEntityRenderer(EntityDanmaku.TYPE, EntityDanmakuRenderer::new);

        evt.registerEntityRenderer(EntityPowerPoint.TYPE, EntityPowerPointRenderer::new);

        evt.registerEntityRenderer(EntityExtinguishingAgent.TYPE, EntityExtinguishingAgentRenderer::new);

        evt.registerEntityRenderer(EntityBox.TYPE, EntityBoxRender::new);

        evt.registerEntityRenderer(EntityThrowPowerPoint.TYPE, ThrownItemRenderer::new);

        evt.registerEntityRenderer(EntityTombstone.TYPE, EntityTombstoneRenderer::new);

        evt.registerEntityRenderer(EntitySit.TYPE, EntitySitRenderer::new);

        evt.registerEntityRenderer(EntityBroom.TYPE, EntityBroomRender::new);

        evt.registerEntityRenderer(MaidFishingHook.TYPE, MaidFishingHookRenderer::new);

        evt.registerEntityRenderer(EntityType.SLIME, EntityYukkuriSlimeRender::new);

        evt.registerEntityRenderer(EntityType.MAGMA_CUBE, EntityMarisaYukkuriSlimeRender::new);

        evt.registerEntityRenderer(EntityType.EXPERIENCE_ORB, ReplaceExperienceOrbRenderer::new);

        evt.registerBlockEntityRenderer(TileEntityAltar.TYPE, TileEntityAltarRenderer::new);
        evt.registerBlockEntityRenderer(TileEntityStatue.TYPE, TileEntityStatueRenderer::new);
        evt.registerBlockEntityRenderer(TileEntityGarageKit.TYPE, TileEntityGarageKitRenderer::new);
        evt.registerBlockEntityRenderer(TileEntityGomoku.TYPE, TileEntityGomokuRenderer::new);
        evt.registerBlockEntityRenderer(TileEntityCChess.TYPE, TileEntityCChessRenderer::new);
        evt.registerBlockEntityRenderer(TileEntityWChess.TYPE, TileEntityWChessRenderer::new);
        evt.registerBlockEntityRenderer(TileEntityKeyboard.TYPE, TileEntityKeyboardRenderer::new);
        evt.registerBlockEntityRenderer(TileEntityBookshelf.TYPE, TileEntityBookshelfRenderer::new);
        evt.registerBlockEntityRenderer(TileEntityComputer.TYPE, TileEntityComputerRenderer::new);
        evt.registerBlockEntityRenderer(TileEntityShrine.TYPE, TileEntityShrineRenderer::new);
        evt.registerBlockEntityRenderer(TileEntityShrine.TYPE, TileEntityShrineRenderer::new);
        evt.registerBlockEntityRenderer(TileEntityPicnicMat.TYPE, PicnicMatRender::new);
        evt.registerBlockEntityRenderer(TileEntityMaidBed.TYPE, TileEntityMaidBedRenderer::new);
        evt.registerBlockEntityRenderer(TileEntitySnackCabinet.TYPE, TileEntitySnackCabinetRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(DebugFloorModel.LAYER, DebugFloorModel::createBodyLayer);
        // 为了别的模组兼容，暂时保留
        event.registerLayerDefinition(NewEntityFairyModel.LAYER, NewEntityFairyModel::createBodyLayer);
    }
}
