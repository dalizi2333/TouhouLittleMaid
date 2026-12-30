package com.github.tartaricacid.touhoulittlemaid.datagen;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitItems;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/** Generate client item definitions separately from baked model geometry. */
public final class ItemModelGenerator implements DataProvider {
    private static final Set<String> IN_HAND = Set.of("hakurei_gohei", "sanae_gohei", "extinguisher",
            "camera", "maid_beacon", "snack_cabinet");
    private static final Set<String> BASIC = Set.of("owner_conversion_tool", "gomoku_board_state",
            "cchess_board_state", "wchess_board_state");
    private static final Map<String, String> ICONS = Map.of("chair", "chair_show", "garage_kit", "change_maid_model",
            "picnic_basket", "picnic_basket", "entity_placeholder", "entity_placeholder");
    private static final String MODEL = TouhouLittleMaid.MOD_ID + ":item/";
    private final Path root;

    public ItemModelGenerator(PackOutput output) {
        this.root = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(TouhouLittleMaid.MOD_ID);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> futures = new ArrayList<>();
        for (var entry : InitItems.ITEMS.getEntries()) {
            String name = entry.getId().getPath();
            String base = ICONS.containsKey(name) ? name + "_icon" : name;
            if (BASIC.contains(name) || IN_HAND.contains(name) || ICONS.containsKey(name)) {
                JsonObject flat = new JsonObject();
                flat.addProperty("parent", "minecraft:item/generated");
                JsonObject textures = new JsonObject();
                textures.addProperty("layer0", MODEL + ICONS.getOrDefault(name, name));
                flat.add("textures", textures);
                futures.add(DataProvider.saveStable(cache, flat, root.resolve("models/item/" + base + ".json")));
            }
            JsonObject definition = new JsonObject();
            definition.add("model", switch (name) {
                case "chair", "garage_kit" -> miniature(name);
                case "picnic_basket" -> byContext(model(base), miniature(name));
                case "entity_placeholder" -> altarResult(base);
                default -> IN_HAND.contains(name) ? byContext(model(name), model(name + "_in_hand")) : model(base);
            });
            futures.add(DataProvider.saveStable(cache, definition, root.resolve("items/" + name + ".json")));
        }
        for (String name : List.of("life_point", "point_item")) {
            JsonObject definition = new JsonObject();
            definition.add("model", model(name));
            futures.add(DataProvider.saveStable(cache, definition, root.resolve("items/" + name + ".json")));
        }
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    private static JsonObject model(String name) {
        JsonObject result = new JsonObject();
        result.addProperty("type", "minecraft:model");
        result.addProperty("model", MODEL + name);
        return result;
    }

    private static JsonObject miniature(String name) {
        JsonObject result = new JsonObject();
        result.addProperty("type", "minecraft:special");
        result.addProperty("base", MODEL + name);
        JsonObject renderer = new JsonObject();
        renderer.addProperty("type", TouhouLittleMaid.MOD_ID + ":miniature");
        result.add("model", renderer);
        return result;
    }

    private static JsonObject altarResult(String fallback) {
        JsonObject select = new JsonObject();
        select.addProperty("type", "minecraft:select");
        select.addProperty("property", "minecraft:component");
        select.addProperty("component", TouhouLittleMaid.MOD_ID + ":recipe_id");
        JsonArray cases = new JsonArray();
        for (String name : List.of("spawn_box", "spawn_lightning_bolt", "reborn_maid")) {
            JsonObject choice = new JsonObject();
            choice.addProperty("when", name);
            choice.add("model", model(name));
            cases.add(choice);
        }
        select.add("cases", cases);
        select.add("fallback", model(fallback));
        return select;
    }

    private static JsonObject byContext(JsonObject icon, JsonObject inHand) {
        JsonObject select = new JsonObject();
        select.addProperty("type", "minecraft:select");
        select.addProperty("property", "minecraft:display_context");
        JsonObject flat = new JsonObject();
        JsonArray when = new JsonArray();
        when.add("gui");
        when.add("fixed");
        flat.add("when", when);
        flat.add("model", icon);
        JsonArray cases = new JsonArray();
        cases.add(flat);
        select.add("cases", cases);
        select.add("fallback", inHand);
        return select;
    }

    @Override
    public String getName() {
        return "Touhou Little Maid item definitions";
    }
}
