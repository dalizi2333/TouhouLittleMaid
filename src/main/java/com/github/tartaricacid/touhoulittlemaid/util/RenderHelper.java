package com.github.tartaricacid.touhoulittlemaid.util;

import com.github.tartaricacid.touhoulittlemaid.config.subconfig.MaidConfig;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RenderHelper {
    public static void schedule(BlockPos work, BlockPos idle, BlockPos sleep) {
        if (work != null) zone(work, "work_area", MaidConfig.MAID_WORK_RANGE.get() + 0.1, 0xFFFF1111, 0);
        if (idle != null) zone(idle, "idle_area", MaidConfig.MAID_IDLE_RANGE.get(), 0xFF11FF11, idle.equals(work) ? 1 : 0);
        if (sleep != null) zone(sleep, "sleep_area", MaidConfig.MAID_SLEEP_RANGE.get() - 0.1, 0xFF1111FF,
                sleep.equals(work) || sleep.equals(idle) ? 2 : 0);
        if (work != null && idle != null) link(work, idle);
        if (idle != null && sleep != null) link(idle, sleep);
        if (sleep != null && work != null) link(sleep, work);
    }

    private static void link(BlockPos start, BlockPos end) {
        if (!start.equals(end)) {
            Gizmos.line(Vec3.atCenterOf(start.above()), Vec3.atCenterOf(end.above()), 0xFFFFFFFF);
        }
    }

    private static void zone(BlockPos pos, String label, double range, int color, int row) {
        Gizmos.circle(Vec3.atCenterOf(pos.above()), (float) range, GizmoStyle.stroke(color));
        String message = I18n.get("message.touhou_little_maid.kappa_compass." + label);
        Gizmos.billboardTextOverBlock(message, pos.above(row + 1), 1, color, 0.4F);
        Gizmos.billboardTextOverBlock("▼", pos.above(row + 1), 0, color, 0.4F);
    }

    public static AABB getAABB(BlockPos pStart, BlockPos pEnd) {
        return new AABB(pStart.getX(), pStart.getY(), pStart.getZ(), pEnd.getX(), pEnd.getY(), pEnd.getZ());
    }
}
