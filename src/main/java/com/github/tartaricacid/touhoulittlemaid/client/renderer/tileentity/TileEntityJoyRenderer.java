package com.github.tartaricacid.touhoulittlemaid.client.renderer.tileentity;

import com.github.tartaricacid.touhoulittlemaid.tileentity.TileEntityJoy;
import com.github.tartaricacid.touhoulittlemaid.util.RenderHelper;
import net.minecraft.world.phys.AABB;

public abstract class TileEntityJoyRenderer<T extends TileEntityJoy> implements MaidBlockRenderer<T> {
    @Override

    public AABB getRenderBoundingBox(T te) {
        return RenderHelper.getAABB(te.getWorldPosition().offset(-2, 0, -2), te.getWorldPosition().offset(2, 1, 2));
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
