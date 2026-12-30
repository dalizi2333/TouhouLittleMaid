package com.github.tartaricacid.touhoulittlemaid.client.animation;

import com.github.tartaricacid.simplebedrockmodel.client.bedrock.model.BedrockPart;
import com.github.tartaricacid.touhoulittlemaid.client.animation.BedrockExpressions.Frame;
import com.github.tartaricacid.touhoulittlemaid.client.animation.BedrockExpressions.Scalar;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 关键帧为秒，位移为基岩像素，角度为度。每份模板只编译一次。 */
final class BedrockClip {
    private enum Channel { ROTATION, POSITION, SCALE }

    private record Vector(Scalar x, Scalar y, Scalar z) {
        static Vector read(JsonElement value, BedrockExpressions compiler) {
            if (value.isJsonArray()) {
                var array = value.getAsJsonArray();
                return new Vector(compiler.scalar(array.get(0)), compiler.scalar(array.get(1)), compiler.scalar(array.get(2)));
            }
            Scalar constant = compiler.scalar(value);
            return new Vector(constant, constant, constant);
        }

        float component(int axis, Frame frame) {
            return switch (axis) {
                case 0 -> x.get(frame);
                case 1 -> y.get(frame);
                default -> z.get(frame);
            };
        }
    }

    private record Key(float time, Vector pre, Vector post, boolean smooth) {
        static Key read(float time, JsonElement value, BedrockExpressions compiler) {
            if (!Float.isFinite(time) || time < 0) {
                throw new IllegalArgumentException("Invalid keyframe time " + time);
            }
            if (value.isJsonObject()) {
                var object = value.getAsJsonObject();
                JsonElement target = object.has("post") ? object.get("post") : object.get("pre");
                Vector post = Vector.read(target, compiler);
                Vector pre = object.has("pre") ? Vector.read(object.get("pre"), compiler) : post;
                return new Key(time, pre, post, "catmullrom".equals(GsonHelper.getAsString(object, "lerp_mode", "")));
            }
            Vector vector = Vector.read(value, compiler);
            return new Key(time, vector, vector, false);
        }
    }

    private record Track(String bone, Channel channel, Key[] keys) {
        private int segment(float time) {
            int low = 0;
            int high = keys.length;
            while (low < high) {
                int mid = (low + high) >>> 1;
                if (time < keys[mid].time) {
                    high = mid;
                } else {
                    low = mid + 1;
                }
            }
            return low - 1;
        }

        float value(int index, int axis, Frame frame) {
            if (index < 0) {
                return keys[0].pre.component(axis, frame);
            }
            Key left = keys[index];
            float start = left.post.component(axis, frame);
            if (index == keys.length - 1 || frame.time == left.time) {
                return start;
            }
            Key right = keys[index + 1];
            float end = right.pre.component(axis, frame);
            float t = (frame.time - left.time) / (right.time - left.time);
            if (left.smooth || right.smooth) {
                float a = index == 0 ? start : keys[index - 1].post.component(axis, frame);
                float b = index + 2 >= keys.length ? end : keys[index + 2].pre.component(axis, frame);
                return Mth.catmullrom(t, a, start, end, b);
            }
            return Mth.lerp(t, start, end);
        }

        void apply(Frame frame, BedrockPart part, float weight) {
            int segment = segment(frame.time);
            float x = value(segment, 0, frame);
            float y = value(segment, 1, frame);
            float z = value(segment, 2, frame);
            switch (channel) {
                case ROTATION -> {
                    part.xRot += (float) Math.toRadians(x) * weight;
                    part.yRot += (float) Math.toRadians(y) * weight;
                    part.zRot += (float) Math.toRadians(z) * weight;
                }
                case POSITION -> {
                    part.offsetX += x * weight / 16;
                    part.offsetY -= y * weight / 16;
                    part.offsetZ += z * weight / 16;
                }
                case SCALE -> {
                    part.xScale *= Mth.lerp(weight, 1, x);
                    part.yScale *= Mth.lerp(weight, 1, y);
                    part.zScale *= Mth.lerp(weight, 1, z);
                }
            }
        }
    }

    private record Cue(float time, List<Scalar> commands) {
    }

    private final List<Track> tracks = new ArrayList<>();
    private final List<Cue> timeline = new ArrayList<>();
    private final Scalar blend;
    private final boolean loop;
    private final float duration;

    BedrockClip(JsonObject clip, BedrockExpressions compiler) {
        loop = clip.has("loop") && clip.get("loop").getAsBoolean();
        blend = clip.has("blend_weight") ? compiler.scalar(clip.get("blend_weight")) : frame -> 1;
        float last = 0;
        if (clip.has("bones")) {
            for (var bone : clip.getAsJsonObject("bones").entrySet()) {
                for (var channel : bone.getValue().getAsJsonObject().entrySet()) {
                    List<Key> keys = new ArrayList<>();
                    JsonElement value = channel.getValue();
                    if (value.isJsonObject()) {
                        for (var entry : value.getAsJsonObject().entrySet()) {
                            keys.add(Key.read(Float.parseFloat(entry.getKey()), entry.getValue(), compiler));
                        }
                        keys.sort(Comparator.comparingDouble(Key::time));
                    } else {
                        keys.add(Key.read(0, value, compiler));
                    }
                    if (!keys.isEmpty()) {
                        last = Math.max(last, keys.getLast().time);
                        Channel kind = switch (channel.getKey()) {
                            case "rotation" -> Channel.ROTATION;
                            case "position" -> Channel.POSITION;
                            case "scale" -> Channel.SCALE;
                            default -> throw new IllegalArgumentException("Unsupported channel " + channel.getKey());
                        };
                        tracks.add(new Track(bone.getKey(), kind, keys.toArray(Key[]::new)));
                    }
                }
            }
        }
        if (clip.has("timeline")) {
            for (var event : clip.getAsJsonObject("timeline").entrySet()) {
                List<Scalar> commands = new ArrayList<>();
                if (event.getValue().isJsonArray()) {
                    event.getValue().getAsJsonArray().forEach(command -> commands.add(compiler.scalar(command)));
                } else {
                    commands.add(compiler.scalar(event.getValue()));
                }
                float time = Float.parseFloat(event.getKey());
                timeline.add(new Cue(time, commands));
                last = Math.max(time, last);
            }
            timeline.sort(Comparator.comparingDouble(Cue::time));
        }
        duration = GsonHelper.getAsFloat(clip, "animation_length", last);
    }

    boolean empty() {
        return tracks.isEmpty() && timeline.isEmpty();
    }

    void apply(Frame frame, float elapsed, float previous) {
        float time = duration > 0 ? (loop ? elapsed % duration : Math.min(duration, elapsed)) : elapsed;
        if (!timeline.isEmpty() && previous < elapsed) {
            boolean restart = loop && duration > 0 && Math.floor(previous / duration) < Math.floor(elapsed / duration);
            float before = previous < 0 || !loop || duration <= 0 ? previous : previous % duration;
            for (Cue cue : timeline) {
                if (restart ? cue.time <= time || cue.time > before && previous >= 0 : before < cue.time && cue.time <= time) {
                    frame.time = cue.time;
                    for (Scalar command : cue.commands) {
                        command.get(frame);
                    }
                }
            }
        }
        frame.time = time;
        float weight = Mth.clamp(blend.get(frame), 0, 1);
        for (Track track : tracks) {
            var wrapper = frame.bones.get(track.bone);
            if (wrapper != null) {
                track.apply(frame, wrapper.getModelRenderer(), weight);
            }
        }
    }
}
