package com.github.tartaricacid.touhoulittlemaid.debug.target;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.network.NetworkHandler;
import com.github.tartaricacid.touhoulittlemaid.network.message.MaidTracePackage;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.VisibleForDebug;
import net.minecraft.world.level.pathfinder.Path;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

@VisibleForDebug
@EventBusSubscriber(modid = TouhouLittleMaid.AIC_ID)
public class SendMaidDebugDataEvent {
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!TouhouLittleMaid.DEBUG) {
            return;
        }
        if (event.getEntity().level.isClientSide() || !(event.getEntity() instanceof ServerPlayer serverPlayer)) {
            return;
        }
        // 每 4 tick 发送一次数据
        if (serverPlayer.tickCount % 4 == 0) {
            List<EntityMaid> debuggingMaid = DebugMaidManager.getDebuggingMaid(serverPlayer);
            for (EntityMaid maid : debuggingMaid) {
                renderForMaid(maid, serverPlayer);
            }
        }
    }

    private static void renderForMaid(@Nullable EntityMaid maid, ServerPlayer player) {
        if (maid == null) {
            return;
        }

        List<BlockPos> nodes = new ArrayList<>();
        Path path = maid.getNavigation().getPath();
        if (path != null && !path.isDone()) {
            int end = Math.min(path.getNodeCount(), path.getNextNodeIndex() + MaidTracePackage.MAX_PATH);
            for (int i = path.getNextNodeIndex(); i < end; ++i) {
                nodes.add(path.getNodePos(i));
            }
        }
        var targets = DebugMaidManager.getDebugTargets(maid).stream()
                .limit(MaidTracePackage.MAX_TARGETS)
                .map(target -> new DebugTarget(target.pos(), target.color(),
                        target.text().substring(0, Math.min(target.text().length(), MaidTracePackage.MAX_LABEL)), target.lifeTime()))
                .toList();
        if (!nodes.isEmpty() || !targets.isEmpty()) {
            NetworkHandler.sendToClientPlayer(new MaidTracePackage(maid.getId(), nodes, targets), player);
        }
    }
}
