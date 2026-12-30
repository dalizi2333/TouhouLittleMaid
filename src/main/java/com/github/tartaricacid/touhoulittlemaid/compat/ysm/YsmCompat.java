package com.github.tartaricacid.touhoulittlemaid.compat.ysm;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.inventory.tooltip.YsmMaidInfo;

import net.minecraft.nbt.CompoundTag;
import net.neoforged.fml.ModList;

public final class YsmCompat {
    private static boolean installed;

    public static void init() {
        installed = ModList.get().isLoaded("ysm_aic");
    }

    public static boolean isInstalled() {
        return installed;
    }

    public static boolean validFolder(String name) {
        return name.length() <= 255 && name.equals(name.strip()) && !name.equals(".") && !name.equals("..")
                && (!name.startsWith("@") || name.equals("@example")) && !name.contains(":")
                && !name.contains("/") && !name.contains("\\") && !name.contains("§")
                && name.chars().noneMatch(Character::isISOControl);
    }

    public static int index(String texture) {
        if (texture.isEmpty()) return 0;
        int value = 0;
        for (int i = 0; i < texture.length(); i++) {
            int digit = texture.charAt(i) - '0';
            if (digit < 0 || digit > 9 || value > (Integer.MAX_VALUE - digit) / 10) return -1;
            value = value * 10 + digit;
        }
        return value;
    }

    public static YsmMaidInfo getYsmMaidInfo(CompoundTag maidData) {
        if (isInstalled()) {
            boolean isYsmModel = maidData.getBooleanOr(EntityMaid.IS_YSM_MODEL_TAG, false);
            String ysmModelId = maidData.getStringOr(EntityMaid.YSM_MODEL_ID_TAG, "");
            String ysmTextureId = maidData.getStringOr(EntityMaid.YSM_MODEL_TEXTURE_TAG, "");
            String ysmName = maidData.getStringOr(EntityMaid.YSM_MODEL_NAME_TAG, "");
            return new YsmMaidInfo(isYsmModel, ysmModelId, ysmTextureId, ysmName);
        }
        return YsmMaidInfo.EMPTY;
    }
}
