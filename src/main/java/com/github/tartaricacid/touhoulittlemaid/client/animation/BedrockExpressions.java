package com.github.tartaricacid.touhoulittlemaid.client.animation;

import com.github.tartaricacid.touhoulittlemaid.client.animation.gecko.molang.functions.physics.SecondOrder;
import com.github.tartaricacid.touhoulittlemaid.client.animation.script.ModelRendererWrapper;
import com.github.tartaricacid.touhoulittlemaid.entity.backpack.EmptyBackpack;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.molang.MolangEngine;
import com.github.tartaricacid.touhoulittlemaid.molang.parser.ast.Expression;
import com.github.tartaricacid.touhoulittlemaid.molang.runtime.AssignableVariable;
import com.github.tartaricacid.touhoulittlemaid.molang.runtime.ExecutionContext;
import com.github.tartaricacid.touhoulittlemaid.molang.runtime.ExpressionEvaluator;
import com.github.tartaricacid.touhoulittlemaid.molang.runtime.Function;
import com.github.tartaricacid.touhoulittlemaid.molang.runtime.HashMapStruct;
import com.github.tartaricacid.touhoulittlemaid.molang.runtime.Variable;
import com.github.tartaricacid.touhoulittlemaid.molang.runtime.binding.ObjectBinding;
import com.github.tartaricacid.touhoulittlemaid.molang.runtime.binding.ValueConversions;

import com.google.gson.JsonElement;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SplittableRandom;

/** 将动画表达式编译为女仆自己的 Molang AST。绑定只持有名称，执行状态由本次提取传入。 */
final class BedrockExpressions {
    interface Scalar {
        float get(Frame frame);
    }

    static final class State {
        final Map<String, Object> variables = new HashMap<>();
        final Map<String, Spring> springs = new HashMap<>();
        final Map<String, Float> starts = new HashMap<>();
        final Map<String, Float> lastTime = new HashMap<>();
        final SplittableRandom random;
        float lastAge = Float.NaN;

        State(long seed) {
            random = new SplittableRandom(seed);
        }
    }

    private static final class Spring {
        final SecondOrder solver;
        final float origin;
        float lastAge;

        Spring(float input, float frequency, float damping, float response, float age) {
            origin = input;
            solver = new SecondOrder(0, frequency, damping, response);
            lastAge = age;
        }

        float sample(float input, float frequency, float damping, float response, float age) {
            if (age > lastAge) {
                solver.setArgs(input - origin, frequency, damping, response);
                solver.update(Math.min(age - lastAge, 4) / 20);
                lastAge = age;
            }
            return origin + solver.getValue();
        }
    }

    static final class Frame {
        final LivingEntity entity;
        final Map<String, ModelRendererWrapper> bones;
        final State state;
        final float age;
        final float yaw;
        final float pitch;
        final float speed;
        final Map<String, Object> temporary = new HashMap<>();
        final ExpressionEvaluator<Frame> evaluator = ExpressionEvaluator.evaluator(this);
        float time;

        Frame(LivingEntity entity, Map<String, ModelRendererWrapper> bones, State state,
              float age, float yaw, float pitch, float speed) {
            this.entity = entity;
            this.bones = bones;
            this.state = state;
            this.age = age;
            this.yaw = yaw;
            this.pitch = pitch;
            this.speed = speed;
        }

        private Object query(String key) {
            return switch (key) {
                case "anim_time" -> time;
                case "life_time" -> age / 20;
                case "head_yaw", "head_y_rotation" -> yaw;
                case "head_pitch", "head_x_rotation" -> pitch;
                case "body_y_rotation" -> entity.yBodyRot;
                case "yaw_speed" -> Mth.wrapDegrees(entity.yBodyRot - entity.yBodyRotO) * 20;
                case "ground_speed" -> Math.max(speed, entity.getDeltaMovement().horizontalDistance() * 20);
                case "vertical_speed" -> entity.getDeltaMovement().y * 20;
                case "is_in_water" -> entity.isInWater();
                case "is_in_water_or_rain" -> entity.isInWaterOrRain();
                case "is_sneaking" -> entity.isCrouching();
                case "is_jumping" -> !entity.onGround() && entity.getDeltaMovement().y > 0;
                case "is_close_eyes" -> entity.isSleeping() || entity.isDeadOrDying();
                case "has_mainhand" -> !entity.getMainHandItem().isEmpty();
                case "has_offhand" -> !entity.getOffhandItem().isEmpty();
                case "has_helmet" -> !entity.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
                case "has_elytra" -> entity.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
                case "has_backpack" -> entity instanceof EntityMaid maid && !(maid.getMaidBackpackType() instanceof EmptyBackpack);
                case "is_sitting" -> entity.isPassenger() || entity instanceof EntityMaid maid && maid.isMaidInSittingPose();
                case "input_vertical" -> entity.zza;
                case "input_horizontal" -> entity.xxa;
                case "food_level" -> entity instanceof EntityMaid maid ? maid.getHunger() : 20;
                case "health" -> entity.getHealth();
                case "max_health" -> entity.getMaxHealth();
                case "first_person_mod_hide" -> false;
                default -> 0;
            };
        }

        private HashMapStruct rotation(String name) {
            var result = new HashMapStruct();
            var wrapper = bones.get(name);
            if (wrapper != null) {
                result.putProperty("x", Math.toDegrees(wrapper.getRotateAngleX()));
                result.putProperty("y", Math.toDegrees(wrapper.getRotateAngleY()));
                result.putProperty("z", Math.toDegrees(wrapper.getRotateAngleZ()));
            }
            return result;
        }
    }

    private record Slot(String key, boolean temporary) implements AssignableVariable {
        private Map<String, Object> map(ExecutionContext<?> context) {
            Frame frame = (Frame) context.entity();
            return temporary ? frame.temporary : frame.state.variables;
        }

        @Override
        public void assign(ExecutionContext<?> context, Object value) {
            map(context).put(key, value);
        }

        @Override
        public Object evaluate(ExecutionContext<?> context) {
            // 未绑定和显式 0 在 ?? 左侧语义不同。普通数值运算由 ValueConversions 将 null 转成 0。
            return map(context).get(key);
        }
    }

    private final MolangEngine engine = MolangEngine.fromCustomBinding(BedrockExpressions::bind);
    private final Map<String, Scalar> compiled = new HashMap<>();
    private final Map<String, String> failures = new HashMap<>();

    private static Object bind(String namespace) {
        return switch (namespace.toLowerCase(Locale.ROOT)) {
            case "q", "query", "tlm", "ysm" -> (ObjectBinding) BedrockExpressions::query;
            case "v", "variable" -> (ObjectBinding) key -> new Slot(key.toLowerCase(Locale.ROOT), false);
            case "t", "temp" -> (ObjectBinding) key -> new Slot(key.toLowerCase(Locale.ROOT), true);
            case "math" -> (ObjectBinding) BedrockExpressions::math;
            case "true" -> (Variable) ctx -> 1;
            case "false" -> (Variable) ctx -> 0;
            default -> null;
        };
    }

    private static Object query(String key) {
        String name = key.toLowerCase(Locale.ROOT);
        return switch (name) {
            case "bone_rot" -> (Function) (ctx, args) -> ((Frame) ctx.entity()).rotation(args.getAsString(ctx, 0));
            case "position", "position_delta" -> (Function) (ctx, args) -> {
                LivingEntity entity = ((Frame) ctx.entity()).entity;
                boolean delta = name.equals("position_delta");
                return switch (args.getAsInt(ctx, 0)) {
                    case 0 -> entity.getX() - (delta ? entity.xo : 0);
                    case 1 -> entity.getY() - (delta ? entity.yo : 0);
                    case 2 -> entity.getZ() - (delta ? entity.zo : 0);
                    default -> 0;
                };
            };
            case "is_item_name_any" -> (Function) (ctx, args) -> {
                var mob = ((Frame) ctx.entity()).entity;
                var item = args.getAsString(ctx, 0).equalsIgnoreCase("offhand") ? mob.getOffhandItem() : mob.getMainHandItem();
                var id = BuiltInRegistries.ITEM.getKey(item.getItem());
                for (int n = 1; n < args.size(); n++) {
                    String wanted = args.getAsString(ctx, n);
                    if (id.getPath().equals(wanted) || id.toString().equals(wanted)) {
                        return 1;
                    }
                }
                return 0;
            };
            case "second_order" -> (Function) (ctx, args) -> {
                Frame frame = (Frame) ctx.entity();
                String id = args.getAsString(ctx, 0);
                float input = args.getAsFloat(ctx, 1);
                float frequency = Mth.clamp(args.getAsFloat(ctx, 2), 0.01F, 5);
                float damping = args.getAsFloat(ctx, 3);
                float response = args.getAsFloat(ctx, 4);
                var spring = frame.state.springs.computeIfAbsent(id, ignored -> new Spring(input, frequency, damping, response, frame.age));
                return spring.sample(input, frequency, damping, response, frame.age);
            };
            case "anim_time", "life_time", "head_yaw", "head_y_rotation", "head_pitch", "head_x_rotation",
                 "body_y_rotation", "yaw_speed", "ground_speed", "vertical_speed", "is_in_water",
                 "is_in_water_or_rain", "is_sneaking", "is_jumping", "is_close_eyes", "has_mainhand",
                 "has_offhand", "has_helmet", "has_elytra", "has_backpack", "is_sitting", "input_vertical",
                 "input_horizontal", "food_level", "health", "max_health", "first_person_mod_hide" ->
                    (Variable) ctx -> ((Frame) ctx.entity()).query(name);
            default -> null;
        };
    }

    private static Object math(String key) {
        String name = key.toLowerCase(Locale.ROOT);
        if (name.equals("pi")) {
            return (Variable) ctx -> Math.PI;
        }
        if (!List.of("sin", "cos", "abs", "sqrt", "exp", "floor", "pow", "min", "max", "lerp",
                "clamp", "random", "random_integer").contains(name)) {
            return null;
        }
        return (Function) (ctx, args) -> {
            double a = args.getAsDouble(ctx, 0);
            double b = args.size() > 1 ? args.getAsDouble(ctx, 1) : 0;
            double c = args.size() > 2 ? args.getAsDouble(ctx, 2) : 0;
            return switch (name) {
                case "sin" -> Math.sin(Math.toRadians(a));
                case "cos" -> Math.cos(Math.toRadians(a));
                case "abs" -> Math.abs(a);
                case "sqrt" -> Math.sqrt(Math.max(0, a));
                case "exp" -> Math.exp(a);
                case "floor" -> Math.floor(a);
                case "pow" -> Math.pow(a, b);
                case "min" -> Math.min(a, b);
                case "max" -> Math.max(a, b);
                case "lerp" -> a + (b - a) * c;
                case "clamp" -> Math.max(b, Math.min(c, a));
                case "random" -> a + ((Frame) ctx.entity()).state.random.nextDouble() * (b - a);
                default -> Math.floor(a + ((Frame) ctx.entity()).state.random.nextDouble() * (b - a + 1));
            };
        };
    }

    Scalar scalar(JsonElement value) {
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            float constant = value.getAsFloat();
            return frame -> constant;
        }
        return compiled.computeIfAbsent(value.getAsString(), this::compile);
    }

    private Scalar compile(String text) {
        try {
            List<Expression> expressions = engine.parse(text);
            return frame -> {
                frame.temporary.clear();
                Object result = null;
                for (Expression expression : expressions) {
                    result = frame.evaluator.eval(expression);
                    Object returned = frame.evaluator.popReturnValue();
                    if (returned != null) {
                        result = returned;
                        break;
                    }
                }
                float value = ValueConversions.asFloat(result);
                return Float.isFinite(value) ? value : 0;
            };
        } catch (Exception error) {
            failures.putIfAbsent(text, error.getMessage());
            return frame -> 0;
        }
    }

    int failures() {
        return failures.size();
    }

    String firstError() {
        return failures.isEmpty() ? "" : failures.values().iterator().next();
    }
}
