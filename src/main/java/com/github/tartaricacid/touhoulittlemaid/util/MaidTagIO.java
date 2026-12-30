package com.github.tartaricacid.touhoulittlemaid.util;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Consumer;

/** Shared fields for entity persistence, film, altar and inventory components. */
public final class MaidTagIO {
    private static final MapCodec<CompoundTag> FIELDS = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    private MaidTagIO() {
    }

    public static CompoundTag fields(ValueInput input) {
        return input.read(FIELDS).orElseGet(CompoundTag::new);
    }

    public static ValueInput input(HolderLookup.Provider registries, CompoundTag tag) {
        return TagValueInput.create(ProblemReporter.DISCARDING, registries, tag);
    }

    public static CompoundTag save(HolderLookup.Provider registries, Consumer<ValueOutput> writer) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        writer.accept(output);
        return output.buildResult();
    }
    public static String toJson(Component name, HolderLookup.Provider registries) {
        return ComponentSerialization.CODEC.encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), name)
                .getOrThrow().toString();
    }

    public static MutableComponent fromJson(String json, HolderLookup.Provider registries) {
        if (json == null || json.isBlank()) {
            return Component.empty();
        }
        try {
            return ComponentSerialization.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(json))
                    .result().map(Component::copy).orElseGet(Component::empty);
        } catch (JsonParseException malformed) {
            return Component.empty();
        }
    }

    public static void loadInventory(HolderLookup.Provider registry, CompoundTag tag, SimpleContainer inventory) {
        ValueInput input = input(registry, tag);
        var items = tag.getListOrEmpty("Items");
        if (!items.isEmpty() && !items.getCompoundOrEmpty(0).contains("Slot")) {
            inventory.fromItemList(input.listOrEmpty("Items", ItemStack.CODEC));
        } else {
            ContainerHelper.loadAllItems(input, inventory.getItems());
        }
    }

    public static void saveInventory(HolderLookup.Provider registry, CompoundTag tag, SimpleContainer inventory) {
        tag.merge(save(registry, output -> ContainerHelper.saveAllItems(output, inventory.getItems())));
    }
}
