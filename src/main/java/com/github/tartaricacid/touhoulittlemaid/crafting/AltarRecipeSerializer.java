package com.github.tartaricacid.touhoulittlemaid.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class AltarRecipeSerializer {
    public static final MapCodec<AltarRecipe> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    Codec.STRING.optionalFieldOf("group", StringUtils.EMPTY).forGetter(AltarRecipe::getGroup),
                    CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(AltarRecipe::getCategory),
                    Ingredient.CODEC.listOf(1, 6).fieldOf("ingredients").forGetter(AltarRecipe::getIngredients),
                    Codec.FLOAT.fieldOf("power").forGetter(AltarRecipe::getPower),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(AltarRecipe::resultTemplate),
                    Identifier.CODEC.fieldOf("entity").forGetter(AltarRecipe::getEntityType),
                    Codec.STRING.optionalFieldOf("lang", StringUtils.EMPTY).forGetter(AltarRecipe::getLangKey)
            ).apply(instance, AltarRecipe::new)
    );

    @NotNull
    public static final RecipeSerializer<AltarRecipe> SERIALIZER = new RecipeSerializer<>(CODEC,
            StreamCodec.of(AltarRecipeSerializer::toNetwork, AltarRecipeSerializer::fromNetwork));

    private static AltarRecipe fromNetwork(RegistryFriendlyByteBuf byteBuf) {
        String group = byteBuf.readUtf();
        CraftingBookCategory category = byteBuf.readEnum(CraftingBookCategory.class);
        List<Ingredient> ingredients = Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(6)).decode(byteBuf);
        if (ingredients.isEmpty()) {
            throw new DecoderException("Empty altar recipe");
        }
        float power = byteBuf.readFloat();
        ItemStackTemplate result = ItemStackTemplate.STREAM_CODEC.decode(byteBuf);
        Identifier entityType = byteBuf.readIdentifier();
        String langKey = byteBuf.readUtf();
        return new AltarRecipe(group, category, ingredients, power, result, entityType, langKey);
    }

    private static void toNetwork(RegistryFriendlyByteBuf friendlyByteBuf, AltarRecipe altarRecipe) {
        friendlyByteBuf.writeUtf(altarRecipe.getGroup());
        friendlyByteBuf.writeEnum(altarRecipe.getCategory());
        friendlyByteBuf.writeVarInt(altarRecipe.getIngredients().size());
        for (Ingredient ingredient : altarRecipe.getIngredients()) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(friendlyByteBuf, ingredient);
        }
        friendlyByteBuf.writeFloat(altarRecipe.getPower());
        ItemStackTemplate.STREAM_CODEC.encode(friendlyByteBuf, altarRecipe.resultTemplate());
        friendlyByteBuf.writeIdentifier(altarRecipe.getEntityType());
        friendlyByteBuf.writeUtf(altarRecipe.getLangKey());
    }

}
