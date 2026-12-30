package com.github.tartaricacid.touhoulittlemaid.network.message;

import com.github.tartaricacid.touhoulittlemaid.debug.target.DebugClientRenderEvent;
import com.github.tartaricacid.touhoulittlemaid.debug.target.DebugTarget;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

import static com.github.tartaricacid.touhoulittlemaid.util.ResourceLocationUtil.getResourceLocation;

public record MaidTracePackage(int entity, List<BlockPos> path, List<DebugTarget> targets) implements CustomPacketPayload {
    public static final int MAX_PATH = 256;
    public static final int MAX_TARGETS = 64;
    public static final int MAX_LABEL = 256;
    public static final Type<MaidTracePackage> TYPE = new Type<>(getResourceLocation("debug/maid_trace"));
    private static final StreamCodec<ByteBuf, DebugTarget> TARGET = StreamCodec.composite(
            BlockPos.STREAM_CODEC, DebugTarget::pos,
            ByteBufCodecs.INT, DebugTarget::color,
            ByteBufCodecs.stringUtf8(MAX_LABEL), DebugTarget::text,
            ByteBufCodecs.VAR_INT, DebugTarget::lifeTime,
            DebugTarget::new);
    public static final StreamCodec<ByteBuf, MaidTracePackage> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MaidTracePackage::entity,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_PATH)), MaidTracePackage::path,
            TARGET.apply(ByteBufCodecs.list(MAX_TARGETS)), MaidTracePackage::targets,
            MaidTracePackage::new);

    @Override
    public Type<MaidTracePackage> type() {
        return TYPE;
    }

    public static void handle(MaidTracePackage message, IPayloadContext context) {
        if (context.flow().isClientbound()) {
            context.enqueueWork(() -> DebugClientRenderEvent.accept(message));
        }
    }
}
