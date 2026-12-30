package com.github.tartaricacid.touhoulittlemaid.client.renderer;

import com.github.tartaricacid.simplebedrockmodel.client.bedrock.AbstractBedrockModel;
import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.backend.actor.ActorMesh;
import dev.engine_room.flywheel.backend.actor.ActorPose;
import dev.engine_room.flywheel.backend.actor.ActorRenderer;
import dev.engine_room.flywheel.backend.actor.SessionParts;
import dev.engine_room.flywheel.lib.util.ShadersModHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** 女仆与家具共用的静态网格。Iris、轮廓和 GUI 走宿主的同一份姿态快照。 */
public final class MaidGeometry {
    private static final boolean HOST = Boolean.getBoolean("touhou_little_maid.aic.host");
    private static final MaidGeometry INSTANCE = new MaidGeometry();

    private final Map<AbstractBedrockModel, BedrockPose.Skeleton> templates = new WeakHashMap<>();
    private final Map<BedrockPose.Skeleton, Geometry> meshes = new IdentityHashMap<>();
    private final ActorPose palette = new ActorPose();
    private ActorRenderer renderer;
    private SessionParts skins;
    private long skinDraws, skinHost, incompatible;
    private Level level;
    private boolean world;
    private long frame, uploads, releases, draws, host, vertices, snapshots, gpuSubmissions;

    public static void register(IEventBus modBus) {
        INSTANCE.skins = new SessionParts(TouhouLittleMaid.SKIN);
        modBus.addListener(AddClientReloadListenersEvent.class, e -> e.addListener(
                Identifier.fromNamespaceAndPath(TouhouLittleMaid.AIC_ID, "actor_meshes"),
                (PreparableReloadListener) (state, worker, barrier, game) ->
                        barrier.wait(Boolean.TRUE).thenRunAsync(INSTANCE::release, game)));
        var events = NeoForge.EVENT_BUS;
        events.addListener(GameShuttingDownEvent.class, event -> INSTANCE.release());
        events.addListener(RenderFrameEvent.Pre.class, event -> INSTANCE.nextFrame());
        events.addListener(RenderLevelStageEvent.AfterOpaqueBlocks.class, event ->
                INSTANCE.world = !HOST && !ShadersModHelper.isShaderPackInUse());
        events.addListener(RenderLevelStageEvent.AfterOpaqueFeatures.class, event -> INSTANCE.world = false);
    }

    private void nextFrame() {
        world = false;
        frame++;
        Level current = Minecraft.getInstance().level;
        if (current != level) {
            release();
            level = current;
        }
        if (frame % 60 == 0) {
            meshes.values().removeIf(geometry -> {
                if (frame - geometry.lastUse <= 180) return false;
                geometry.close();
                return true;
            });
        }
    }

    private void release() {
        world = false;
        skins.releaseMeshes();
        meshes.values().forEach(Geometry::close);
        meshes.clear();
        templates.clear();
        if (renderer != null) renderer.close();
        renderer = null;
    }

    public static BedrockPose extract(AbstractBedrockModel model, Runnable animation) {
        return extract(model, null, animation);
    }

    public static BedrockPose extract(AbstractBedrockModel model, Identifier target, Runnable animation) {
        var tree = INSTANCE.templates.computeIfAbsent(model, BedrockPose.Skeleton::new);
        tree.reset();
        try {
            animation.run();
            INSTANCE.snapshots++;
            var skin = target == null ? null : INSTANCE.skins.get(target);
            if (skin == null) return tree.capture();
            var pose = tree.capture(model, target, INSTANCE.skins.iconIdentity(target), skin);
            if (pose.skin == null) INSTANCE.incompatible++;
            return pose;
        } finally {
            tree.reset();
        }
    }

    public static Identifier skinTarget(java.util.UUID entity) {
        return INSTANCE.skins.entityTarget(entity);
    }

    public static SessionParts.Model skin(BedrockPose pose) {
        if (pose == null || pose.skin == null || pose.skin.token != INSTANCE.skins.iconIdentity(pose.skin.target)) return null;
        return INSTANCE.skins.get(pose.skin.target);
    }

    public static void submitSkin(BedrockPose pose, SessionParts.Model model, PoseStack stack, SubmitNodeCollector collector,
                                  RenderType type, int light, int overlay, float alpha, int outline) {
        collector.submitCustomGeometry(stack, type, (root, consumer) -> {
            if (model != skin(pose)) return;
            var pipeline = type.pipeline();
            if (outline == 0 && alpha == 1 && INSTANCE.world && pipeline.getStencilTest().isEmpty()) {
                if (INSTANCE.renderer == null) INSTANCE.renderer = new ActorRenderer();
                if (INSTANCE.renderer.supports(pipeline)) {
                    pose.skin.draw(model, INSTANCE.palette, root, null, light, overlay, alpha);
                    var image = Minecraft.getInstance().getTextureManager().getTexture(model.texture());
                    INSTANCE.skinDraws += INSTANCE.renderer.draw(model.mesh(), INSTANCE.palette, INSTANCE.frame, pipeline, image);
                    return;
                }
            }
            pose.skin.draw(model, INSTANCE.palette, root, consumer, light, overlay, alpha);
            INSTANCE.skinHost++;
        });
    }

    public record SkinStats(SessionParts.Stats residency, long gpu, long host, long incompatible) {}

    public static SkinStats skinStats() {
        return new SkinStats(INSTANCE.skins.stats(), INSTANCE.skinDraws, INSTANCE.skinHost, INSTANCE.incompatible);
    }

    public static void submit(BedrockPose pose, PoseStack stack, SubmitNodeCollector collector, RenderType type,
                              Identifier texture, int light, int overlay, float alpha, int outline) {
        if (pose == null || pose.visible == 0) return;
        collector.submitCustomGeometry(stack, type, (root, consumer) -> {
            if (outline == 0 && alpha == 1 && INSTANCE.world && INSTANCE.draw(pose, root, type, texture, light, overlay)) {
                return;
            }
            pose.drawHost(root, consumer, light, overlay, alpha);
            INSTANCE.host++;
        });
    }

    private boolean draw(BedrockPose pose, PoseStack.Pose root, RenderType type, Identifier texture, int light, int overlay) {
        var pipeline = type.pipeline();
        if (renderer == null) renderer = new ActorRenderer();
        if (pipeline.getStencilTest().isPresent() || !renderer.supports(pipeline)) return false;
        var geometry = meshes.computeIfAbsent(pose.skeleton, Geometry::new);
        geometry.lastUse = frame;
        var mesh = geometry.mesh;
        if (mesh == null) return false;
        var image = Minecraft.getInstance().getTextureManager().getTexture(texture);
        if (pose.visible > pose.illuminated) {
            pose.write(palette, root, light, overlay, 1, false);
            draws += renderer.draw(mesh, palette, frame, pipeline, image);
        }
        if (pose.illuminated > 0) {
            pose.write(palette, root, light, overlay, 1, true);
            draws += renderer.draw(mesh, palette, frame, pipeline, image);
        }
        gpuSubmissions++;
        return true;
    }

    private final class Geometry implements AutoCloseable {
        final ActorMesh mesh;
        long lastUse;

        Geometry(BedrockPose.Skeleton skeleton) {
            mesh = skeleton.bake();
            if (mesh != null) {
                uploads++;
                vertices += mesh.vertexCount();
            }
        }

        @Override
        public void close() {
            if (mesh != null) {
                mesh.close();
                releases++;
            }
        }
    }

    public record Stats(long snapshots, long uploads, long releases, long vertices, long gpuSubmissions, long draws, long host) {
    }

    public static Stats stats() {
        var g = INSTANCE;
        return new Stats(g.snapshots, g.uploads, g.releases, g.vertices, g.gpuSubmissions, g.draws, g.host);
    }
}
