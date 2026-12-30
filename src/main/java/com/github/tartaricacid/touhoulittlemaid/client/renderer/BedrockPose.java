package com.github.tartaricacid.touhoulittlemaid.client.renderer;

import com.github.tartaricacid.simplebedrockmodel.client.bedrock.AbstractBedrockModel;
import com.github.tartaricacid.simplebedrockmodel.client.bedrock.model.BedrockPart;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.engine_room.flywheel.backend.actor.ActorMesh;
import dev.engine_room.flywheel.backend.actor.ActorPose;
import dev.engine_room.flywheel.backend.actor.SessionParts;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

/** 静态方块由多个实体共享。提交回调只能读取已提取的矩阵，不能再次运行脚本。 */
public final class BedrockPose {
    private record Rest(BedrockPart part, float x, float y, float z, float rx, float ry, float rz,
                        float ox, float oy, float oz, float sx, float sy, float sz,
                        Quaternionf quaternion, boolean visible, boolean illuminated) {
        Rest(BedrockPart part) {
            this(part, part.x, part.y, part.z, part.xRot, part.yRot, part.zRot,
                    part.offsetX, part.offsetY, part.offsetZ, part.xScale, part.yScale, part.zScale,
                    new Quaternionf(part.additionalQuaternion), part.visible, part.illuminated);
        }

        void reset() {
            part.setPos(x, y, z);
            part.xRot = rx;
            part.yRot = ry;
            part.zRot = rz;
            part.offsetX = ox;
            part.offsetY = oy;
            part.offsetZ = oz;
            part.xScale = sx;
            part.yScale = sy;
            part.zScale = sz;
            part.additionalQuaternion.set(quaternion);
            part.visible = visible;
            part.illuminated = illuminated;
        }
    }

    private record Node(Rest rest, int slot, List<Node> children) {
        static Node index(BedrockPart part, List<BedrockPart> parts) {
            int slot = -1;
            // 空 UV 方块仍可作为子骨骼的枢轴，但不能占用零顶点的网格槽。
            if (part.cubes.stream().anyMatch(cube -> cube.vertexCount() > 0)) {
                slot = parts.size();
                parts.add(part);
            }
            return new Node(new Rest(part), slot, part.children.stream().map(child -> index(child, parts)).toList());
        }

        void reset() {
            rest.reset();
            children.forEach(Node::reset);
        }

        void capture(PoseStack stack, BedrockPose pose, boolean bright, IdentityHashMap<BedrockPart, Integer> mapping) {
            BedrockPart part = rest.part;
            if (!part.visible) return;
            int collapsed = (Math.abs(part.xScale) < 1E-5 ? 1 : 0)
                    + (Math.abs(part.yScale) < 1E-5 ? 1 : 0) + (Math.abs(part.zScale) < 1E-5 ? 1 : 0);
            if (collapsed >= 2) return;
            stack.pushPose();
            part.translateAndRotateAndScale(stack);
            boolean lit = bright || part.illuminated;
            Integer attached = mapping == null ? null : mapping.get(part);
            if ((slot >= 0 || attached != null) && stack.last().pose().isFinite()) {
                PoseStack.Pose transform = stack.last().copy();
                if (!transform.normal().isFinite()) {
                    // 部分模型把平面的一维缩放置零，逆转置矩阵在这时不可用。
                    transform.normal().set(transform.pose()).cofactor();
                }
                if (slot >= 0) {
                    pose.transforms[slot] = transform;
                    pose.bright[slot] = lit;
                    pose.visible++;
                    if (lit) pose.illuminated++;
                }
                if (attached != null) {
                    pose.skin.transforms[attached] = transform;
                    pose.skin.bright[attached] = lit;
                }
            }
            for (Node child : children) {
                child.capture(stack, pose, lit, mapping);
            }
            stack.popPose();
        }
    }

    static final class Skeleton {
        final List<BedrockPart> parts = new ArrayList<>();
        final List<Node> roots;

        Skeleton(AbstractBedrockModel model) {
            roots = model.roots().stream().map(root -> Node.index(root, parts)).toList();
        }

        void reset() {
            roots.forEach(Node::reset);
        }

        BedrockPose capture() {
            return capture(null, null, null, null);
        }

        BedrockPose capture(AbstractBedrockModel host, Identifier target, Object token, SessionParts.Model model) {
            PoseStack stack = new PoseStack();
            var pose = new BedrockPose(this);
            IdentityHashMap<BedrockPart, Integer> mapping = null;
            if (model != null) {
                mapping = new IdentityHashMap<>();
                for (int i = 0; i < model.size(); ++i) {
                    var bone = host.getModelMap().get(model.name(i));
                    if (bone == null || mapping.put(bone, i) != null) {
                        mapping = null;
                        break;
                    }
                }
                if (mapping != null) pose.skin = new SkinPose(target, token, model.size());
            }
            for (Node node : roots) {
                node.capture(stack, pose, false, mapping);
            }
            return pose;
        }

        ActorMesh bake() {
            PoseStack.Pose identity = new PoseStack().last();
            var writer = new CubeWriter();
            int[] counts = new int[parts.size()];
            for (int i = 0; i < parts.size(); i++) {
                for (var cube : parts.get(i).cubes) {
                    counts[i] = Math.addExact(counts[i], cube.vertexCount());
                }
            }
            if (counts.length == 0) return null;
            return new ActorMesh(counts, (slot, out) -> {
                writer.out = out;
                parts.get(slot).compile(identity, writer, 0, 0, 1, 1, 1, 1);
            });
        }
    }

    /** 基岩方块固定以法线结束一个顶点。首次调用只计数，第二次写入 Flywheel 静态网格。 */
    private static final class CubeWriter implements VertexConsumer {
        private ActorMesh.Writer out;
        private float x, y, z, u, v;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.u = u;
            this.v = v;
            return this;
        }

        @Override
        public VertexConsumer setNormal(float nx, float ny, float nz) {
            out.vertex(x, y, z, -1, u, v, nx, ny, nz);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int color) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }

    // 只捕获姿态与本次安装的标记。模型字节和 GPU 网格归会话管理，不能留在实体渲染状态里。
    static final class SkinPose {
        final Identifier target;
        final Object token;
        final PoseStack.Pose[] transforms;
        final boolean[] bright;

        SkinPose(Identifier target, Object token, int count) {
            this.target = target;
            this.token = token;
            transforms = new PoseStack.Pose[count];
            bright = new boolean[count];
        }

        void draw(SessionParts.Model model, ActorPose palette, PoseStack.Pose root, VertexConsumer host,
                  int light, int overlay, float alpha) {
            if (host == null) palette.reset(transforms.length, 1, 1, 1, alpha, light, overlay);
            var world = root.copy();
            for (int i = 0; i < transforms.length; ++i) {
                var local = transforms[i];
                if (local == null) continue;
                root.pose().mul(local.pose(), world.pose());
                root.normal().mul(local.normal(), world.normal());
                int packed = bright[i] ? 0xF000F0 : light;
                if (host != null) {
                    model.drawHost(i, world, host, (Math.round(alpha * 255) << 24) | 0xFFFFFF, packed, overlay);
                } else {
                    palette.set(i, world.pose(), world.normal(), packed);
                    palette.show(i);
                }
            }
        }
    }

    SkinPose skin;
    final Skeleton skeleton;
    private final PoseStack.Pose[] transforms;
    private final boolean[] bright;
    int visible;
    int illuminated;

    private BedrockPose(Skeleton skeleton) {
        this.skeleton = skeleton;
        transforms = new PoseStack.Pose[skeleton.parts.size()];
        bright = new boolean[transforms.length];
    }

    public static Matrix4f anchor(BedrockPart part) {
        PoseStack stack = new PoseStack();
        applyParent(part, stack);
        return new Matrix4f(stack.last().pose());
    }

    private static void applyParent(BedrockPart part, PoseStack stack) {
        if (part == null) return;
        applyParent(part.getParent(), stack);
        part.translateAndRotateAndScale(stack);
    }

    void write(ActorPose target, PoseStack.Pose root, int light, int overlay, float alpha, boolean emissive) {
        target.reset(transforms.length, 1, 1, 1, alpha, emissive ? 0xF000F0 : light, overlay);
        Matrix4f position = new Matrix4f();
        Matrix3f normal = new Matrix3f();
        for (int slot = 0; slot < transforms.length; ++slot) {
            var local = transforms[slot];
            if (local != null && bright[slot] == emissive) {
                root.pose().mul(local.pose(), position);
                root.normal().mul(local.normal(), normal);
                target.set(slot, position, normal);
                target.show(slot);
            }
        }
    }

    void drawHost(PoseStack.Pose root, VertexConsumer consumer, int light, int overlay, float alpha) {
        var world = root.copy();
        for (int slot = 0; slot < transforms.length; ++slot) {
            var local = transforms[slot];
            if (local != null) {
                root.pose().mul(local.pose(), world.pose());
                root.normal().mul(local.normal(), world.normal());
                skeleton.parts.get(slot).compile(world, consumer, bright[slot] ? 0xF000F0 : light, overlay, 1, 1, 1, alpha);
            }
        }
    }
}
