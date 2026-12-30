package com.github.tartaricacid.touhoulittlemaid.client.event;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.SchedulePos;
import com.github.tartaricacid.touhoulittlemaid.util.RenderHelper;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;

import java.util.concurrent.TimeUnit;

@EventBusSubscriber(modid = TouhouLittleMaid.AIC_ID, value = Dist.CLIENT)
public class MaidAreaRenderEvent {
    private static final Cache<Integer, SchedulePos> CACHE = CacheBuilder.newBuilder().expireAfterWrite(30, TimeUnit.SECONDS).build();

    @SubscribeEvent
    public static void onRender(ExtractLevelRenderStateEvent event) {
        try (var ignored = event.getLevelRenderer().collectPerFrameGizmos()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) {
                return;
            }
            for (int id : CACHE.asMap().keySet()) {
                SchedulePos pos = CACHE.getIfPresent(id);
                if (pos == null) {
                    continue;
                }
                Entity entity = mc.level.getEntity(id);
                if (!(entity instanceof EntityMaid maid)) {
                    continue;
                }
                Identifier dimension = pos.getDimension();
                if (mc.player.level.dimension().identifier().equals(dimension)) {
                    Vec3 anchor = maid.isHomeModeEnable() ? Vec3.atCenterOf(maid.getHomePosition()) : mc.player.position();
                    Gizmos.line(anchor.add(0, 1, 0), maid.position().add(0, 1, 0), 0xFFFF3333);
                    Gizmos.cuboid(maid.getBoundingBox(), GizmoStyle.fill(0xBFCCCC33));
                    RenderHelper.schedule(pos.getWorkPos(), pos.getIdlePos(), pos.getSleepPos());
                }
            }
        }
    }

    public static void addSchedulePos(int id, SchedulePos pos) {
        CACHE.put(id, pos);
    }
}
