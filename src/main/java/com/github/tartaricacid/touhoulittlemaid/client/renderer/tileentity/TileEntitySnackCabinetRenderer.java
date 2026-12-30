package com.github.tartaricacid.touhoulittlemaid.client.renderer.tileentity;

import com.github.tartaricacid.simplebedrockmodel.client.bedrock.model.BedrockPart;
import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.block.BlockSnackCabinet;
import com.github.tartaricacid.touhoulittlemaid.client.model.bedrock.SimpleBedrockModel;
import com.github.tartaricacid.touhoulittlemaid.client.resource.BedrockModelLoader;
import com.github.tartaricacid.touhoulittlemaid.tileentity.TileEntitySnackCabinet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

public class TileEntitySnackCabinetRenderer implements MaidBlockRenderer<TileEntitySnackCabinet> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "textures/bedrock/block/snack_cabinet.png");
    private final SimpleBedrockModel<Entity> model;
    private final BedrockPart full;
    private final BedrockPart half;

    public TileEntitySnackCabinetRenderer(BlockEntityRendererProvider.Context context) {
        this.model = BedrockModelLoader.getModel(BedrockModelLoader.SNACK_CABINET);
        if (this.model == null) {
            throw new IllegalStateException("Snack Cabinet model is null!");
        }
        this.full = this.model.getPart("full");
        this.half = this.model.getPart("half");
    }

    @Override
    public void extract(TileEntitySnackCabinet cabinet, float partialTick, PoseStack poseStack,
                       Scene bufferIn, int combinedLightIn, int combinedOverlayIn) {
        BlockState blockState = cabinet.getBlockState();
        Direction facing = blockState.getValue(BlockSnackCabinet.FACING);
        int type = blockState.getValue(BlockSnackCabinet.TYPE);

        poseStack.pushPose();
        poseStack.translate(0.5, 1.5, 0.5);
        poseStack.mulPose(Axis.ZN.rotationDegrees(180));
        poseStack.mulPose(Axis.YN.rotationDegrees(180 - facing.get2DDataValue() * 90));
        bufferIn.model(model, poseStack, TEXTURE, () -> {
            full.visible = type == BlockSnackCabinet.TYPE_FULL;
            half.visible = type == BlockSnackCabinet.TYPE_HALF;
        });
        poseStack.popPose();
    }
}
