package com.github.tartaricacid.touhoulittlemaid.datagen;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.datagen.tag.TagPaintingVariant;
import com.github.tartaricacid.touhoulittlemaid.init.InitDamage;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class RegistryDataGenerator extends DatapackBuiltinEntriesProvider {
    public static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
            .add(Registries.DAMAGE_TYPE, context -> {
                context.register(InitDamage.DANMAKU, new DamageType("touhou_little_maid.danmaku", 0.1F));
                context.register(InitDamage.DANMAKU_ENDER_KILLER, new DamageType("touhou_little_maid.danmaku", 0.1F));
            })
            .add(Registries.PAINTING_VARIANT, context -> context.register(TagPaintingVariant.WINE_FOX,
                    new PaintingVariant(2, 3, TagPaintingVariant.WINE_FOX.identifier(), Optional.empty(), Optional.empty())))
            .add(Registries.ENCHANTMENT, EnchantmentKeys::bootstrap);

    public RegistryDataGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> provider) {
        super(output, provider, BUILDER, Set.of("minecraft", TouhouLittleMaid.MOD_ID));
    }
}
