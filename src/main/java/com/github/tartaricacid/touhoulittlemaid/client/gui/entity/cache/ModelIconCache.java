package com.github.tartaricacid.touhoulittlemaid.client.gui.entity.cache;

import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidPreview;
import com.github.tartaricacid.touhoulittlemaid.client.resource.pojo.IModelInfo;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.MiscConfig;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.LinkedHashMap;

/** 仅在选择界面缓存本地模型的姿态，不读取整个屏幕，也不保存像素。 */
public final class ModelIconCache {
    private static final int CAPACITY = 48;
    private final LinkedHashMap<IModelInfo, LivingEntityRenderState> entries = new LinkedHashMap<>(CAPACITY, 0.75f, true);
    private int generation;

    public void draw(IModelInfo model, GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1,
                     int size, float offsetY, float mouseX, float mouseY, LivingEntity preview) {
        boolean cache = MiscConfig.MODEL_ICON_CACHE.get();
        if (!cache || generation != CacheIconManager.generation()) {
            entries.clear();
            generation = CacheIconManager.generation();
        }
        float yaw = (float) Math.atan(((x0 + x1) * 0.5F - mouseX) / 40) * 20;
        float pitch = (float) Math.atan(((y0 + y1) * 0.5F - mouseY) / 40) * 20;
        LivingEntityRenderState state = entries.get(model);
        if (state == null) {
            state = (LivingEntityRenderState) MaidPreview.extract(preview, 1);
            state.bodyRot = 180 + yaw;
            state.yRot = yaw;
            state.xRot = -pitch;
            state.boundingBoxHeight /= state.scale;
            state.boundingBoxWidth /= state.scale;
            state.scale = 1;
            if (cache) {
                entries.put(model, state);
                if (entries.size() > CAPACITY) {
                    entries.pollFirstEntry();
                }
            }
        }
        var angle = new Quaternionf().rotateX((float) Math.toRadians(pitch));
        var rotation = new Quaternionf().rotateZ((float) Math.PI).mul(angle);
        graphics.entity(state, size, new Vector3f(0, state.boundingBoxHeight / 2 + offsetY, 0),
                rotation, angle, x0, y0, x1, y1);
    }
}
