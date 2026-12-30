package com.github.tartaricacid.touhoulittlemaid.client.animation;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.client.animation.BedrockExpressions.Frame;
import com.github.tartaricacid.touhoulittlemaid.client.animation.BedrockExpressions.State;
import com.github.tartaricacid.touhoulittlemaid.client.animation.inner.IAnimation;
import com.github.tartaricacid.touhoulittlemaid.client.animation.script.ModelRendererWrapper;
import com.github.tartaricacid.touhoulittlemaid.compat.gun.tacz.TacCompat;
import com.github.tartaricacid.touhoulittlemaid.entity.item.EntitySit;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;

import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** 新版客户端以模型为单位复用动作定义，播放时间、变量和二阶响应按实体隔离。 */
public final class BedrockMotion implements IAnimation<LivingEntity> {
    private static final int LAYERS = 8;
    private static final String[] BEFORE = new String[LAYERS];
    private static final String[] AFTER = new String[LAYERS];

    static {
        for (int i = 0; i < LAYERS; ++i) {
            BEFORE[i] = "pre_parallel" + i;
            AFTER[i] = "parallel" + i;
        }
    }

    private final Map<String, BedrockClip> clips = new LinkedHashMap<>();
    private final Map<LivingEntity, State> players = new WeakHashMap<>();
    private final BedrockExpressions compiler = new BedrockExpressions();
    private final boolean chair;
    private boolean warned;
    private int rejected;

    public BedrockMotion(boolean chair) {
        this.chair = chair;
    }

    public void inherit(BedrockMotion fallback) {
        clips.putAll(fallback.clips);
    }

    public void merge(Identifier id, InputStream stream) throws IOException {
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var animations = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animations");
            for (var entry : animations.entrySet()) {
                try {
                    clips.put(entry.getKey(), new BedrockClip(entry.getValue().getAsJsonObject(), compiler));
                } catch (RuntimeException error) {
                    rejected++;
                    TouhouLittleMaid.LOGGER.warn("Skipping unsupported clip {} in {}", entry.getKey(), id, error);
                }
            }
            if (compiler.failures() > 0) {
                TouhouLittleMaid.LOGGER.warn("Molang fallback in {} for {} expressions, first error {}", id, compiler.failures(), compiler.firstError());
            }
        } catch (RuntimeException error) {
            throw new IOException("Could not read animation " + id, error);
        }
    }

    public int clipCount() {
        return clips.size();
    }

    public int failures() {
        return rejected + compiler.failures();
    }

    @Override
    public void setRotationAngles(float swing, float speed, float age, float yaw, float pitch, float scaleFactor,
                                  LivingEntity entity, HashMap<String, ModelRendererWrapper> bones) {
        State state = players.get(entity);
        if (state == null || age < state.lastAge || age - state.lastAge > 100) {
            state = new State(entity.getUUID().getLeastSignificantBits());
            players.put(entity, state);
        }
        Frame frame = new Frame(entity, bones, state, age, yaw, pitch, speed);
        try {
            for (String layer : BEFORE) {
                play(frame, layer);
            }
            if (!chair) {
                String selected = action(entity, speed);
                var gun = TacCompat.pose(entity, speed);
                if ((gun == null || !play(frame, "tac:" + selected)) && !play(frame, selected) && !"idle".equals(selected)) {
                    play(frame, "idle");
                }
                if (!entity.isDeadOrDying() && !entity.isSleeping()) {
                    equipment(frame, gun);
                }
            } else {
                play(frame, entity.isVehicle() ? "sit" : "idle");
            }
            for (String layer : AFTER) {
                play(frame, layer);
            }
        } catch (RuntimeException error) {
            if (!warned) {
                TouhouLittleMaid.LOGGER.warn("Failed to evaluate custom animation for {}", entity.getType(), error);
                warned = true;
            }
        } finally {
            state.lastAge = age;
        }
    }

    private boolean play(Frame frame, String key) {
        BedrockClip clip = clips.get(key);
        if (clip == null || clip.empty()) {
            return false;
        }
        State player = frame.state;
        float last = player.lastTime.getOrDefault(key, Float.NaN);
        if (Float.isNaN(last) || (last != player.lastAge && last != frame.age)) {
            player.starts.put(key, frame.age);
            last = Float.NaN;
        }
        float start = player.starts.get(key);
        clip.apply(frame, (frame.age - start) / 20, Float.isNaN(last) ? -1 : (last - start) / 20);
        player.lastTime.put(key, frame.age);
        return true;
    }

    private String action(LivingEntity entity, float speed) {
        if (entity.isDeadOrDying()) return "death";
        if (entity.isSleeping()) return "sleep";
        if (entity.isVisuallySwimming()) return "swim";
        if (entity.onClimbable()) {
            double vertical = entity.getDeltaMovement().y;
            return vertical > 0 ? "ladder_up" : vertical < 0 ? "ladder_down" : "ladder_stillness";
        }
        if (entity.getVehicle() instanceof EntitySit seat) {
            String type = seat.getJoyType();
            if (clips.containsKey(type)) return type;
        }
        if (entity.getVehicle() instanceof AbstractBoat) return "boat";
        if (entity.isPassenger()) return "chair";
        if (entity instanceof EntityMaid maid && maid.isMaidInSittingPose()) return "sit";
        if (entity.isInWater()) return "swim_stand";
        if (entity.hurtTime > 0) return "attacked";
        if (!entity.onGround() && entity.getId() > 0 && entity.getDeltaMovement().y != 0) return "jump";
        if (entity.isSprinting()) return "run";
        if (speed > 0.05F) return "walk";
        return entity instanceof EntityMaid maid && maid.isBegging() ? "beg" : "idle";
    }

    private boolean gunClip(Frame frame, String prefix, TacCompat.GunPose gun) {
        return play(frame, prefix + "$" + gun.id()) || play(frame, prefix + ":" + gun.group())
                || (!gun.group().equals("rifle") && play(frame, prefix + ":rifle"));
    }

    private void equipment(Frame frame, TacCompat.GunPose gun) {
        LivingEntity entity = frame.entity;
        ItemStack held = entity.getMainHandItem();
        if (gun != null) {
            String prefix = "tac:" + gun.mode();
            if (!gun.firing() || !gunClip(frame, prefix + ":fire", gun)) {
                if (!gunClip(frame, prefix, gun) && !gun.mode().equals("hold")) gunClip(frame, "tac:hold", gun);
            }
        } else {
            playItem(frame, held, InteractionHand.MAIN_HAND);
        }
        playItem(frame, entity.getOffhandItem(), InteractionHand.OFF_HAND);
        if (entity.swinging) {
            if (entity.swingingArm == InteractionHand.OFF_HAND) {
                play(frame, "swing_offhand");
            } else if (!held.is(ItemTags.SWORDS) || !play(frame, "swing:sword")) {
                play(frame, "swing_hand");
            }
        }
    }

    private void playItem(Frame frame, ItemStack stack, InteractionHand hand) {
        var mob = frame.entity;
        boolean use = mob.isUsingItem() && mob.getUsedItemHand() == hand;
        String key = (use ? "use_" : "hold_") + (hand == InteractionHand.MAIN_HAND ? "mainhand" : "offhand");
        String kind = stack.isEmpty() ? "empty" : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (stack.is(ItemTags.SWORDS)) kind = "sword";
        if (stack.is(ItemTags.PICKAXES)) kind = "pickaxe";
        if (stack.is(ItemTags.AXES)) kind = "axe";
        if (use) {
            kind = switch (stack.getUseAnimation()) {
                case EAT -> "eat";
                case DRINK -> "drink";
                default -> kind;
            };
        }
        if (!play(frame, key + ":" + kind)) {
            play(frame, key);
        }
    }
}
