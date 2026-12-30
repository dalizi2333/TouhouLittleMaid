package com.github.tartaricacid.touhoulittlemaid.datagen;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.datagen.tag.*;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = TouhouLittleMaid.AIC_ID, value = Dist.CLIENT)
public class DataGenerator {
    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        var generator = event.getGenerator();
        var vanillaPack = generator.getVanillaPack(true);

        var pack = generator.getPackOutput();
        var datapackProvider = new RegistryDataGenerator(pack, event.getLookupProvider());
        var registries = datapackProvider.getRegistryProvider();

        // Advancements
        generator.addProvider(true, new AdvancementDataGen(pack, registries));

        // Loot Tables
        generator.addProvider(true, new LootTableProvider(pack, Set.of(),
                List.of(
                        new LootTableProvider.SubProviderEntry(LootTableGenerator.ChestLootTables::new, LootContextParamSets.CHEST),
                        new LootTableProvider.SubProviderEntry(LootTableGenerator.AdvancementLootTables::new, LootContextParamSets.ADVANCEMENT_REWARD),
                        new LootTableProvider.SubProviderEntry(LootTableGenerator.EntityLootTables::new, LootContextParamSets.ENTITY),
                        new LootTableProvider.SubProviderEntry(LootTableGenerator.BlockLootTables::new, LootContextParamSets.BLOCK)
                ),
                registries));

        // Global Loot Modifier
        vanillaPack.addProvider(packOutput -> new GlobalLootModifier(packOutput, registries, TouhouLittleMaid.MOD_ID));

        // Recipe
        vanillaPack.addProvider(
                packOutput -> new RecipeGenerator.Runner(packOutput, registries));

        // Tags
        vanillaPack
                .addProvider(packOutput -> new TagBlock(packOutput, registries, TouhouLittleMaid.MOD_ID));
        vanillaPack.addProvider(
                packOutput -> new TagItem(packOutput, registries, TouhouLittleMaid.MOD_ID));
        generator.addProvider(true, new TagDamage(pack, registries));
        generator.addProvider(true, new TagEntity(pack, event.getLookupProvider()));
        generator.addProvider(true, new TagRecipeSerializer(pack, event.getLookupProvider()));
        generator.addProvider(true, new TagPaintingVariant(pack, registries));

        // Registry Based Stuff
        generator.addProvider(true, datapackProvider);

        generator.addProvider(true, new ItemModelGenerator(pack));
        generator.addProvider(true, new DataMapGenerator(pack, registries));
    }
}
