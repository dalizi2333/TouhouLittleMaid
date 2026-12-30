package com.github.tartaricacid.touhoulittlemaid.debug.target;

import com.github.tartaricacid.touhoulittlemaid.network.message.MaidTracePackage;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

public class DebugClientRenderEvent {
    public static void accept(MaidTracePackage trace) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.getEntity(trace.entity()) == null) return;
        try (var ignored = mc.levelRenderer.collectPerFrameGizmos()) {
            Vec3 previous = null;
            for (var node : trace.path()) {
                Vec3 next = Vec3.atBottomCenterOf(node).add(0, 0.15, 0);
                if (previous != null) {
                    Gizmos.line(previous, next, 0xFFFFBE34, 2).persistForMillis(250);
                }
                previous = next;
            }
            for (DebugTarget target : trace.targets()) {
                int ttl = Math.clamp(target.lifeTime(), 1, 5000);
                Gizmos.cuboid(target.pos(), GizmoStyle.fill(target.color())).persistForMillis(ttl);
                Gizmos.billboardTextOverBlock(target.text(), target.pos(), 0, -1, 0.32f).persistForMillis(ttl);
            }
        }
    }
}
