package com.github.tartaricacid.touhoulittlemaid.datagen.builder;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.crafting.AltarRecipe;
import com.github.tartaricacid.touhoulittlemaid.init.InitDataComponent;
import com.github.tartaricacid.touhoulittlemaid.init.InitItems;

import net.minecraft.advancements.Criterion;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

import javax.annotation.Nullable;

public class AltarRecipeBuilder implements RecipeBuilder {
    private final HolderGetter<Item> items;
    private static final String NAME = "altar_recipe";
    private final RecipeCategory category;
    private final Item result;
    private final NonNullList<Ingredient> ingredients;
    private final ItemStackTemplate resultStack;
    private float power;
    private Identifier entityType;
    private String langKey;

    public AltarRecipeBuilder(HolderGetter<Item> items, RecipeCategory recipeCategory, ItemLike resultStack, int count) {
        this(items, recipeCategory, new ItemStackTemplate(resultStack.asItem(), count));
    }

    public AltarRecipeBuilder(HolderGetter<Item> items, RecipeCategory recipeCategory, ItemStackTemplate result) {
        this.category = recipeCategory;
        this.power = 0;
        this.items = items;
        this.result = result.item().value();
        this.resultStack = result;
        this.entityType = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.ITEM);
        this.ingredients = NonNullList.create();
        this.langKey = "jei.touhou_little_maid.altar_craft.item_craft.result";
    }

    public static ItemStackTemplate icon(String recipeId) {
        var patch = DataComponentPatch.builder().set(InitDataComponent.RECIPES_ID_TAG.get(), recipeId).build();
        return new ItemStackTemplate(InitItems.ENTITY_PLACEHOLDER.get(), patch);
    }

    public static AltarRecipeBuilder shapeless(HolderGetter<Item> items, RecipeCategory category, ItemStackTemplate result) {
        return new AltarRecipeBuilder(items, category, result);
    }

    public static AltarRecipeBuilder shapeless(HolderGetter<Item> items, RecipeCategory category, ItemLike result) {
        return shapeless(items, category, result, 1);
    }

    public static AltarRecipeBuilder shapeless(HolderGetter<Item> items, RecipeCategory category, ItemLike result, int count) {
        return new AltarRecipeBuilder(items, category, result, count);
    }

    public AltarRecipeBuilder requires(TagKey<Item> tag) {
        return this.requires(Ingredient.of(items.getOrThrow(tag)));
    }

    public AltarRecipeBuilder requires(int count, TagKey<Item> tag) {
        return this.requires(Ingredient.of(items.getOrThrow(tag)), count);
    }

    public AltarRecipeBuilder requires(ItemLike item) {
        return this.requires(1, item);
    }

    public AltarRecipeBuilder requires(int quantity, ItemLike item) {
        for (int i = 0; i < quantity; ++i) {
            this.requires(Ingredient.of(item));
        }
        return this;
    }

    public AltarRecipeBuilder requires(Ingredient ingredient) {
        return this.requires(ingredient, 1);
    }

    public AltarRecipeBuilder requires(Ingredient ingredient, int quantity) {
        for (int i = 0; i < quantity; ++i) {
            this.ingredients.add(ingredient);
        }
        return this;
    }

    public AltarRecipeBuilder power(float power) {
        this.power = power;
        return this;
    }

    public AltarRecipeBuilder entity(Identifier entityType) {
        this.entityType = entityType;
        return this;
    }

    public AltarRecipeBuilder langKey(String langKey) {
        this.langKey = langKey;
        return this;
    }

    @Override
    public AltarRecipeBuilder unlockedBy(String name, Criterion<?> criterion) {
        return this;
    }

    @Override
    public AltarRecipeBuilder group(@Nullable String groupName) {
        return this;
    }

    public Item getResult() {
        return this.result;
    }

    @Override
    public ResourceKey<Recipe<?>> defaultId() {
        return RecipeBuilder.getDefaultRecipeId(this.resultStack);
    }

    @Override
    public void save(RecipeOutput output) {
        String path = defaultId().identifier().getPath();
        Identifier filePath = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, NAME + "/" + path);
        this.save(output, ResourceKey.create(Registries.RECIPE, filePath));
    }

    @Override
    public void save(RecipeOutput output, String recipeId) {
        Identifier filePath = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, NAME + "/" + recipeId);
        this.save(output, ResourceKey.create(Registries.RECIPE, filePath));
    }

    @Override
    public void save(RecipeOutput recipeOutput, ResourceKey<Recipe<?>> id) {
        CraftingBookCategory bookCategory = RecipeBuilder.determineCraftingBookCategory(this.category);
        AltarRecipe altarRecipe = new AltarRecipe(NAME, bookCategory, this.ingredients, this.power, this.resultStack, this.entityType, this.langKey);
        recipeOutput.accept(id, altarRecipe, null);
    }
}
