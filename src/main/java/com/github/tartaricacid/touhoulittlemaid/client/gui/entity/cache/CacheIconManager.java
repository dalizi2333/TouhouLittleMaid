package com.github.tartaricacid.touhoulittlemaid.client.gui.entity.cache;

import com.github.tartaricacid.touhoulittlemaid.client.gui.block.ModelSwitcherGui;
import com.github.tartaricacid.touhoulittlemaid.client.gui.block.ModelSwitcherModelGui;
import com.github.tartaricacid.touhoulittlemaid.client.gui.entity.model.ChairModelGui;
import com.github.tartaricacid.touhoulittlemaid.client.gui.entity.model.MaidModelGui;
import com.github.tartaricacid.touhoulittlemaid.entity.item.EntityChair;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.tileentity.TileEntityModelSwitcher;

import net.minecraft.client.Minecraft;

public final class CacheIconManager {
    private static int generation;

    public static void clearCache() {
        generation++;
    }

    public static int generation() {
        return generation;
    }

    public static void openMaidModelGui(EntityMaid maid) {
        Minecraft.getInstance().setScreen(new MaidModelGui(maid));
    }

    public static void openChairModelGui(EntityChair chair) {
        Minecraft.getInstance().setScreen(new ChairModelGui(chair));
    }

    public static void openModelSwitcherModelGui(EntityMaid maid, TileEntityModelSwitcher.ModeInfo info, ModelSwitcherGui modelSwitcherGui) {
        Minecraft.getInstance().setScreen(new ModelSwitcherModelGui(maid, info, modelSwitcherGui));
    }
}
