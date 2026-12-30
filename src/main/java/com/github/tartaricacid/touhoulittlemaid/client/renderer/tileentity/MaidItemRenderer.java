package com.github.tartaricacid.touhoulittlemaid.client.renderer.tileentity;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.api.client.render.MaidRenderState;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.tileentity.MaidBlockRenderer.Scene;
import com.github.tartaricacid.touhoulittlemaid.client.resource.BedrockModelLoader;
import com.github.tartaricacid.touhoulittlemaid.client.resource.CustomPackLoader;
import com.github.tartaricacid.touhoulittlemaid.entity.item.EntityChair;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import com.github.tartaricacid.touhoulittlemaid.init.InitItems;
import com.github.tartaricacid.touhoulittlemaid.item.ItemChair;
import com.github.tartaricacid.touhoulittlemaid.item.ItemGarageKit;
import com.github.tartaricacid.touhoulittlemaid.util.EntityCacheUtil;
import com.github.tartaricacid.touhoulittlemaid.util.MaidTagIO;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import static com.github.tartaricacid.touhoulittlemaid.init.InitDataComponent.ENTITY_ID_TAG_NAME;

@EventBusSubscriber(modid = TouhouLittleMaid.AIC_ID, value = Dist.CLIENT)
public final class MaidItemRenderer implements SpecialModelRenderer<MaidItemRenderer.Preview> {
    private static final Identifier BASE = texture("statue_base");
    private static final Identifier BASKET = texture("picnic_basket");
    private static final CameraRenderState CAMERA = new CameraRenderState();
    private static final ThreadLocal<Boolean> EXTRACTING = ThreadLocal.withInitial(() -> false);

    @SubscribeEvent
    public static void register(RegisterSpecialModelRendererEvent event) {
        event.register(Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "miniature"), Unbaked.CODEC);
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/bedrock/block/" + name + ".png");
    }

    // GUI 图集按物品和组件区分缓存。姿态和渲染对象仅在本次提取中使用。
    record Preview(Item item, DataComponentPatch components, Scene scene) {
        @Override
        public boolean equals(Object other) {
            return other instanceof Preview preview && item == preview.item && components.equals(preview.components);
        }

        @Override
        public int hashCode() {
            return 31 * item.hashCode() + components.hashCode();
        }
    }

    @Override
    public Preview extractArgument(ItemStack stack) {
        if (EXTRACTING.get()) return null;
        EXTRACTING.set(true);
        try {
            Scene scene = new Scene();
            PoseStack pose = new PoseStack();
            var level = Minecraft.getInstance().level;
            if (stack.is(InitItems.PICNIC_BASKET.get())) {
                pose.translate(0.5, 1.5, 0.5);
                pose.mulPose(Axis.ZN.rotationDegrees(180));
                scene.model(BedrockModelLoader.getModel(BedrockModelLoader.PICNIC_BASKET), pose, BASKET, false);
            } else if (stack.is(InitItems.GARAGE_KIT.get())) {
                pose.scale(0.5f, 0.5f, 0.5f);
                pose.pushPose();
                pose.translate(1, 1.5, 1);
                pose.mulPose(Axis.ZN.rotationDegrees(180));
                scene.model(BedrockModelLoader.getModel(BedrockModelLoader.STATUE_BASE), pose, BASE, false);
                pose.popPose();
                if (level != null) addFigurine(scene, pose, stack, level);
            } else if (level != null && stack.is(InitItems.CHAIR.get())) {
                String id = ItemChair.getData(stack).modelId();
                float scale = CustomPackLoader.CHAIR_MODELS.getModelRenderItemScale(id);
                EntityChair chair = (EntityChair) EntityCacheUtil.ENTITY_CACHE.get(EntityChair.TYPE, () -> new EntityChair(level));
                chair.setModelId(id);
                if (scale > 0 && Float.isFinite(scale)) {
                    pose.scale(scale, scale, scale);
                    scene.entity(chair, pose, 1 / scale - 0.125, 0.25, 0.75);
                }
            }
            return new Preview(stack.getItem(), stack.getComponentsPatch(), scene);
        } catch (ExecutionException e) {
            TouhouLittleMaid.LOGGER.error("Could not create item preview", e);
            return null;
        } finally {
            EXTRACTING.remove();
        }
    }

    private void addFigurine(Scene scene, PoseStack pose, ItemStack stack, Level level) throws ExecutionException {
        var data = ItemGarageKit.getMaidData(stack).copyTag();
        EntityType<?> type = EntityType.byString(data.getStringOr(ENTITY_ID_TAG_NAME, "")).orElse(null);
        if (type == null) return;
        Entity entity = type == InitEntities.MAID.get()
                ? EntityCacheUtil.GARAGE_KIT_CACHE.get(stack, () -> new EntityMaid(level))
                : EntityCacheUtil.ENTITY_CACHE.get(type, () -> type.create(level, EntitySpawnReason.LOAD));
        entity.load(MaidTagIO.input(level.registryAccess(), data));
        if (entity instanceof EntityMaid maid) {
            EntityCacheUtil.clearMaidDataResidue(maid, true);
            maid.renderState = MaidRenderState.GARAGE_KIT;
            float scale = CustomPackLoader.MAID_MODELS.getModelRenderItemScale(maid.getModelId());
            pose.scale(scale, scale, scale);
        }
        pose.translate(1, 0.21328125, 1);
        pose.mulPose(Axis.YP.rotationDegrees(180));
        scene.entity(entity, pose, 0, 0, 0);
    }

    @Override
    public void submit(Preview preview, PoseStack stack, SubmitNodeCollector collector, int light,
                       int overlay, boolean foil, int outline) {
        if (preview != null) preview.scene.submit(stack, collector, CAMERA, light, overlay, outline);
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        for (int i = 0; i < 8; i++) output.accept(new Vector3f(i & 1, (i >> 1) & 1, (i >> 2) & 1));
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<Preview> {
        static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public MaidItemRenderer bake(BakingContext context) {
            return new MaidItemRenderer();
        }

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }
    }
}
