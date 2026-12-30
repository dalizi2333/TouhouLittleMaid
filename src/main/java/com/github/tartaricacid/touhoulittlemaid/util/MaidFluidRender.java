package com.github.tartaricacid.touhoulittlemaid.util;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * From JEI: <a href="https://github.com/mezz/JustEnoughItems/blob/1.20/Forge/src/main/java/mezz/jei/forge/platform/FluidHelper.java">...</a>
 */

public final class MaidFluidRender {
    private static final int TEXTURE_SIZE = 16;

    public static Component getFluidName(String fluidId, int amount) {
        Fluid fluid = BuiltInRegistries.FLUID.getValue(Identifier.parse(fluidId));
        if (amount <= 0 || fluid == null || fluid.isSame(Fluids.EMPTY)) {
            return Component.translatable("tooltips.touhou_little_maid.tank_backpack.empty_fluid");
        }
        return fluid.getFluidType().getDescription();
    }

    public static void drawFluid(GuiGraphicsExtractor graphics, int x, int y, int width, int height, String fluidId, int amount, int capacity) {
        Fluid fluid = BuiltInRegistries.FLUID.getValue(Identifier.parse(fluidId));
        if (amount <= 0 || fluid == null || fluid.isSame(Fluids.EMPTY)) {
            return;
        }
        FluidStack stack = new FluidStack(fluid, amount);
        if (capacity <= 0 || height <= 0 || width <= 0) return;
        var model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState());
        var sprite = model.stillMaterial().sprite();
        var tint = model.fluidTintSource();
        int color = tint == null ? -1 : tint.colorAsStack(stack);
        int filled = (int) Math.clamp((long) amount * height / capacity, 1, height);
        graphics.enableScissor(x, y + height - filled, x + width, y + height);
        for (int tileY = height - TEXTURE_SIZE; tileY > height - filled - TEXTURE_SIZE; tileY -= TEXTURE_SIZE) {
            for (int tileX = 0; tileX < width; tileX += TEXTURE_SIZE) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x + tileX, y + tileY, TEXTURE_SIZE, TEXTURE_SIZE, color);
            }
        }
        graphics.disableScissor();
    }
}
