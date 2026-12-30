package com.github.tartaricacid.touhoulittlemaid.entity.ai.brain;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.entity.schedule.Activity;

import java.util.function.IntFunction;

public enum MaidSchedule {
    // 日程表的模式
    DAY, NIGHT, ALL;

    public Activity activityAt(long time) {
        int tick = Math.floorMod(time, 24000);
        return switch (this) {
            case ALL -> Activity.WORK;
            case DAY -> tick < 12000 ? Activity.WORK : tick < 16000 ? Activity.IDLE : Activity.REST;
            case NIGHT -> tick < 8000 ? Activity.REST : tick < 12000 ? Activity.IDLE : Activity.WORK;
        };
    }

    public static final IntFunction<MaidSchedule> BY_ID =
            ByIdMap.continuous(
                    MaidSchedule::ordinal,
                    MaidSchedule.values(),
                    ByIdMap.OutOfBoundsStrategy.ZERO
            );
    public static final StreamCodec<ByteBuf, MaidSchedule> STREAM_CODEC = ByteBufCodecs.idMapper(MaidSchedule.BY_ID, MaidSchedule::ordinal);

    public static final EntityDataSerializer<MaidSchedule> DATA = new EntityDataSerializer<>() {

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, MaidSchedule> codec() {
            return STREAM_CODEC;
        }

        @Override
        public MaidSchedule copy(MaidSchedule value) {
            return value;
        }
    };
}
