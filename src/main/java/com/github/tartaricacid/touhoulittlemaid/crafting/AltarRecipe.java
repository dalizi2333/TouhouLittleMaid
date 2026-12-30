package com.github.tartaricacid.touhoulittlemaid.crafting;

import com.github.tartaricacid.touhoulittlemaid.entity.item.EntityBox;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitDataComponent;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import com.github.tartaricacid.touhoulittlemaid.init.InitRecipes;
import com.github.tartaricacid.touhoulittlemaid.item.ItemFilm;
import com.github.tartaricacid.touhoulittlemaid.util.MaidTagIO;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import javax.annotation.Nullable;

public class AltarRecipe implements Recipe<CraftingInput> {
    private final List<Ingredient> ingredients;
    private final ShapelessRecipe shapeless;
    private final String group;
    private final CraftingBookCategory category;
    private final float power;
    private final ItemStackTemplate result;
    private final Identifier entityType;
    private final String langKey;

    public AltarRecipe(String group, CraftingBookCategory category, List<Ingredient> ingredients, float power, ItemStackTemplate result, Identifier entityType, String langKey) {
        this.ingredients = List.copyOf(ingredients);
        this.shapeless = new ShapelessRecipe(new CommonInfo(false), new CraftingRecipe.CraftingBookInfo(category, group),
                result, this.ingredients);
        this.group = group;
        this.category = category;
        this.power = power;
        this.result = result;
        this.entityType = entityType;
        this.langKey = langKey;
    }

    public Identifier getId() {
        return InitRecipes.ALTAR_CRAFTING.getId();
    }

    public String getRecipeString() {
        String recipeId = this.result.get(InitDataComponent.RECIPES_ID_TAG);
        return Objects.requireNonNullElse(recipeId, "spawn_box");
    }

    public boolean isItemCraft() {
        return entityType.equals(BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.ITEM));
    }

    public void spawnOutputEntity(ServerLevel world, BlockPos pos, @Nullable List<ItemStack> list) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(entityType);

        if (type == EntityType.ITEM) {
            this.spawnItem(world, pos);
            return;
        }

        if (type == InitEntities.BOX.get()) {
            this.spawnBoxMaid(world, pos);
            return;
        }

        if (type == InitEntities.MAID.get()) {
            this.rebornMaid(world, pos, list);
            return;
        }

        // 生成类型为 EVENT 也许更合适
        type.spawn(world, pos, EntitySpawnReason.EVENT);
    }

    private void rebornMaid(ServerLevel world, BlockPos pos, @Nullable List<ItemStack> list) {
        ItemStack itemFilm = ItemStack.EMPTY;
        if (list != null) {
            itemFilm = list.stream().filter(stack -> stack.getItem() instanceof ItemFilm).findFirst().orElse(ItemStack.EMPTY);
        }
        EntityMaid maid = new EntityMaid(world);
        CustomData compoundData = itemFilm.get(InitDataComponent.MAID_INFO);
        if (compoundData != null) {
            CompoundTag maidCompound = compoundData.copyTag();
            maid.readAdditionalSaveData(MaidTagIO.input(maid.registryAccess(), maidCompound));
        } else {
            maid.finalizeSpawn(world, world.getCurrentDifficultyAt(pos), EntitySpawnReason.SPAWN_ITEM_USE, null);
        }
        maid.setPos(pos.getX(), pos.getY(), pos.getZ());
        world.addFreshEntity(maid);
    }

    private void spawnBoxMaid(ServerLevel world, BlockPos pos) {
        EntityBox box = new EntityBox(world);
        box.setPos(pos.getX(), pos.getY(), pos.getZ());

        EntityMaid maid = new EntityMaid(world);
        maid.setPos(pos.getX(), pos.getY(), pos.getZ());
        maid.finalizeSpawn(world, world.getCurrentDifficultyAt(pos), EntitySpawnReason.SPAWN_ITEM_USE, null);
        maid.startRiding(box, true, true);

        world.tryAddFreshEntityWithPassengers(box);
    }

    private void spawnItem(ServerLevel world, BlockPos pos) {
        ItemEntity itemEntity = new ItemEntity(world, pos.getX(), pos.getY(), pos.getZ(), this.result.create());
        world.addFreshEntity(itemEntity);
    }

    @Override
    public @NotNull RecipeType<AltarRecipe> getType() {
        return InitRecipes.ALTAR_CRAFTING.get();
    }

    @Override
    public RecipeSerializer<AltarRecipe> getSerializer() {
        return InitRecipes.ALTAR_RECIPE_SERIALIZER.get();
    }

    public float getPower() {
        return power;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return shapeless.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return result.create();
    }

    @Override
    public PlacementInfo placementInfo() {
        return shapeless.placementInfo();
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return shapeless.recipeBookCategory();
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return group;
    }

    public List<Ingredient> getIngredients() {
        return ingredients;
    }

    public String getGroup() {
        return group;
    }

    public CraftingBookCategory getCategory() {
        return category;
    }

    public ItemStack getResult() {
        return result.create();
    }

    public ItemStackTemplate resultTemplate() {
        return result;
    }

    public Identifier getEntityType() {
        return entityType;
    }

    public String getLangKey() {
        return langKey;
    }
}
