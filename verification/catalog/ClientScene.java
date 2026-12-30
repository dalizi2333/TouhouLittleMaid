package dev.engine_room.flywheel.actorcheck;

import com.github.tartaricacid.touhoulittlemaid.client.animation.BedrockMotion;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.BedrockPose;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidGeometry;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.BedrockLivingRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.EntityChairRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.EntityMaidRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.resource.CustomPackLoader;
import com.github.tartaricacid.touhoulittlemaid.entity.item.EntityChair;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static dev.engine_room.flywheel.actorcheck.Control.*;

final class ClientScene {
    private final Field transforms;
    private final Identifier[] textures = new Identifier[3];
    private final List<Set<Integer>> samples = List.of(new HashSet<>(), new HashSet<>(), new HashSet<>());
    private final Set<String> requested = new HashSet<>();
    private List<String> ids;
    private int group, frames, stable, mask, duplicate;
    private long before;
    private final int[] visible = new int[3];
    private final Set<Integer> fallback = new HashSet<>();
    private Throwable error;

    ClientScene() {
        try {
            transforms = BedrockPose.class.getDeclaredField("transforms");
            transforms.setAccessible(true);
        } catch (ReflectiveOperationException badProbe) {
            throw new AssertionError(badProbe);
        }
    }

    @SubscribeEvent
    public void begin(RenderFrameEvent.Pre event) {
        mask = 0;
    }

    @SubscribeEvent
    public void observe(RenderLivingEvent.Post<?, ?, ?> event) {
        if (!(group < Catalog.MAID_GROUPS ? event.getRenderer() instanceof EntityMaidRenderer
                : event.getRenderer() instanceof EntityChairRenderer)
                || !(event.getRenderState() instanceof BedrockLivingRenderer.State state)
                || Math.abs(state.z - 4) > 0.2) return;
        int slot = Math.round((2 - (float) state.x) / 1.5f);
        if (slot < 0 || slot > 2) return;
        if ((mask & 1 << slot) != 0) duplicate++;
        mask |= 1 << slot;
        try {
            check(state.body != null && state.texture != null, "Missing model " + slot);
            textures[slot] = state.texture;
            if (ids == null || group >= Catalog.GROUPS || !state.texture.equals(expected(slot))) return;
            int hash = 1, parts = 0;
            for (var pose : (PoseStack.Pose[]) transforms.get(state.body)) {
                if (pose == null) continue;
                check(pose.pose().isFinite() && pose.normal().isFinite(), "Non-finite matrix " + state.texture);
                hash = 31 * hash + pose.pose().hashCode();
                parts++;
            }
            visible[slot] = Math.max(visible[slot], parts);
            samples.get(slot).add(hash);
        } catch (Throwable failure) {
            error = failure;
        }
    }

    private Identifier expected(int slot) {
        String id = Catalog.id(ids, group, slot);
        return group < Catalog.MAID_GROUPS ? CustomPackLoader.MAID_MODELS.getInfo(id).orElseThrow().getTexture()
                : CustomPackLoader.CHAIR_MODELS.getInfo(id).orElseThrow().getTexture();
    }

    private void index() {
        var library = CustomPackLoader.MAID_MODELS;
        ids = Catalog.sorted(library.getModelIdSet());
        int complete = 0, geo = 0, moving = 0, clips = 0;
        for (var id : library.getModelIdSet()) {
            var info = library.getInfo(id).orElseThrow();
            if (library.getModel(id).isPresent() && info.getTexture() != null) complete++;
            var animation = library.getAnimation(id).orElse(List.of());
            if (!animation.isEmpty()) moving++;
            if (Catalog.geo(id)) {
                geo++;
                check(info.isGeckoModel() && !animation.isEmpty() && animation.getFirst() instanceof BedrockMotion,
                        "Expected Bedrock motion " + id + " " + animation);
                var motion = (BedrockMotion) animation.getFirst();
                check(motion.failures() == 0 && motion.clipCount() > 0, "Animation fallback " + id);
                clips += motion.clipCount();
            }
        }
        LOG.info("MAID_CATALOG_INDEX count={} complete={} animations={} geo={} clips={}",
                library.getModelIdSet().size(), complete, moving, geo, clips);
        check(geo == 41 && complete == library.getModelIdSet().size(), "Incomplete library");
    }

    boolean frame(Minecraft mc) {
        if (error != null) throw new AssertionError(error);
        if (!has("catalog.ready")) return false;
        if (ids == null) {
            mc.options.hideGui = true;
            index();
        }
        var stats = MaidGeometry.stats();
        check(++frames <= 900, "Stuck at group " + group + " " + stats);
        if (group == Catalog.GROUPS) {
            if (!has("catalog.end") || mask != 0 || stats.releases() != stats.uploads()) return false;
            check(fallback.isEmpty(), "Missing draws in " + fallback);
            check(duplicate == 0, "Duplicate world bodies " + duplicate);
            LOG.info("MAID_CATALOG_DONE models={} chairs={} duplicate={} stats={}", Catalog.SIZE, ids.size(), duplicate, stats);
            return true;
        }
        if (mask != 7) return false;
        var groupBox = mc.player.getBoundingBox().inflate(8);
        var actors = mc.level.getEntitiesOfClass(LivingEntity.class, groupBox,
                e -> group < Catalog.MAID_GROUPS ? e instanceof EntityMaid : e instanceof EntityChair);
        if (actors.size() != 3) return false;
        actors.sort((a, b) -> Double.compare(b.getX(), a.getX()));
        for (int i = 0; i < 3; ++i) {
            var actor = actors.get(i);
            String id = actor instanceof EntityMaid maid ? maid.getModelId() : ((EntityChair) actor).getModelId();
            if (!Catalog.id(ids, group, i).equals(id) || !expected(i).equals(textures[i])) return false;
        }
        var count = "host".equals(MODE) ? stats.host() : stats.gpuSubmissions();
        if (stable++ == 0) before = count;
        if (stable < (group < 14 ? 26 : 13)) return false;
        if (group < 14 || group % 8 == 0) {
            var label = "maid-models-" + group;
            if (requested.add(label)) ActorViewer.capture(mc, label);
            if (!has("captured." + label)) return false;
        }
        var unique = samples.stream().map(Set::size).toList();
        LOG.info("MAID_CATALOG_GROUP ids={} poses={} visible={} frames={} submitted={} stats={}",
                ids.subList(Catalog.offset(group), Math.min(ids.size(), Catalog.offset(group) + 3)), unique, java.util.Arrays.toString(visible), stable, count - before, stats);
        if (count - before < 3L * (stable - 1)) fallback.add(group);
        for (int n : visible) if (n == 0) fallback.add(group);
        java.util.Arrays.fill(visible, 0);
        for (int i = 0; i < 3; i++) {
            String id = Catalog.id(ids, group, i);
            check(unique.get(i) > 0, "Invisible " + id);
            if (group < Catalog.MAID_GROUPS) check(unique.get(i) > 1, "Frozen actor " + id);
        }
        signal("catalog." + group++);
        if (group == Catalog.MAID_GROUPS) {
            ids = Catalog.chairs(CustomPackLoader.CHAIR_MODELS.getModelIdSet());
            var clips = CustomPackLoader.CHAIR_MODELS.getAnimation("geckolib:qingluka").orElseThrow();
            check(clips.getFirst() instanceof BedrockMotion motion && motion.failures() == 0 && motion.clipCount() > 0,
                    "Missing chair motion");
        }
        for (var set : samples) set.clear();
        stable = frames = 0;
        return false;
    }
}
