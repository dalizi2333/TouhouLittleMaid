package com.github.tartaricacid.touhoulittlemaid.item;

import com.github.tartaricacid.touhoulittlemaid.entity.monster.EntityFairy;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

public class ItemFairySpawnEgg extends SpawnEggItem {
    public ItemFairySpawnEgg(Item.Properties properties) {
        super(properties.spawnEgg(EntityFairy.TYPE));
    }
}
