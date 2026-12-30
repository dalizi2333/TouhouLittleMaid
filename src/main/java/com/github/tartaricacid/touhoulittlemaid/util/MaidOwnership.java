package com.github.tartaricacid.touhoulittlemaid.util;

import net.minecraft.world.entity.OwnableEntity;

import java.util.UUID;
import javax.annotation.Nullable;

public final class MaidOwnership {
    private MaidOwnership() {
    }

    /** Ownership must survive unloads and offline players. Do not resolve the living entity here. */
    @Nullable
    public static UUID ownerId(OwnableEntity pet) {
        var owner = pet.getOwnerReference();
        return owner == null ? null : owner.getUUID();
    }
}
