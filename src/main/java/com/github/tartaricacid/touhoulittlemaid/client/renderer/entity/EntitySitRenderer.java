package com.github.tartaricacid.touhoulittlemaid.client.renderer.entity;

import net.minecraft.client.renderer.entity.NoopRenderer;

import com.github.tartaricacid.touhoulittlemaid.entity.item.EntitySit;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class EntitySitRenderer extends NoopRenderer<EntitySit> {
    public EntitySitRenderer(EntityRendererProvider.Context context) {
        super(context);
    }
}
