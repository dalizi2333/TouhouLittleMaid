package dev.engine_room.flywheel.actorcheck;

import com.github.tartaricacid.touhoulittlemaid.client.renderer.BedrockPose;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidGeometry;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.BedrockLivingRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.EntityMaidRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.resource.CustomPackLoader;
import com.github.tartaricacid.touhoulittlemaid.compat.ysm.event.OpenYsmMaidScreenEvent;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitItems;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static dev.engine_room.flywheel.actorcheck.Control.*;

final class ClientScene {
    private final boolean ysm = ModList.get().isLoaded("ysm_aic");
    private final Set<String> requested = new HashSet<>();
    private final Set<Integer> headSamples = new HashSet<>(), geoSamples = new HashSet<>();
    private final int[] poses = new int[3];
    private final Field transforms;
    private final Method actorDrawn;
    private CompletableFuture<Void> reload;
    private int phase, frames, stable, mask, duplicate, checked, selectorFrames;
    private int shadowMask, shadowEvents, shadowDuplicates;
    private long before;
    private boolean picked, chosen;
    private Throwable error;

    ClientScene() {
        try {
            transforms = BedrockPose.class.getDeclaredField("transforms");
            transforms.setAccessible(true);
            actorDrawn = ysm ? Class.forName("com.elfmcys.ysm.client.render.gpu.PlayerModels")
                    .getMethod("localActorDrawn", UUID.class) : null;
        } catch (ReflectiveOperationException badProbe) {
            throw new AssertionError(badProbe);
        }
    }

    @SubscribeEvent
    public void begin(RenderFrameEvent.Pre event) {
        shadowMask = 0;
        mask = 0;
    }

    @SubscribeEvent
    public void observe(RenderLivingEvent.Post<?, ?, ?> event) {
        if (!(event.getRenderer() instanceof EntityMaidRenderer)
                || !(event.getRenderState() instanceof BedrockLivingRenderer.State state)
                || Math.abs(state.z - 4) > 0.2) return;
        int slot = Math.round((2 - (float)state.x) / 1.5f);
        if (slot < 0 || slot > 2) return;
        if (ActorViewer.shadowPass()) {
            if ((shadowMask & 1 << slot) != 0) shadowDuplicates++;
            shadowMask |= 1 << slot;
            shadowEvents++;
            return;
        }
        if ((mask & 1 << slot) != 0) duplicate++;
        mask |= 1 << slot;
        try {
            check(state.body != null && state.texture != null, "Missing model " + slot);
            int hash = 1, parts = 0;
            for (var pose : (PoseStack.Pose[]) transforms.get(state.body)) {
                if (pose == null) continue;
                check(pose.pose().isFinite() && pose.normal().isFinite(), "Non-finite matrix");
                hash = 31 * hash + pose.pose().hashCode();
                parts++;
            }
            check(parts > 4, "Incomplete geometry " + slot);
            poses[slot] = hash;
            if (phase == 0) {
                if (slot == 0) headSamples.add(hash);
                if (slot == 2) {
                    check(state.texture.toString().contains("winefox"), "Geo fallback " + state.texture);
                    geoSamples.add(hash);
                }
            }
        } catch (Throwable failure) {
            error = failure;
        }
    }

    private static void click(Minecraft mc, Button button) {
        var mouse = new MouseButtonEvent(button.getX() + 2, button.getY() + 3, new MouseButtonInfo(0, 0));
        check(mc.screen.mouseClicked(mouse, false), "Unclickable control " + button.getMessage().getString());
        if (mc.screen != null) mc.screen.mouseReleased(mouse);
    }

    @SubscribeEvent
    public void screen(RenderFrameEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (phase != 2 || mc.screen == null || mc.getOverlay() != null || !ysm) return;
        try {
            check(++selectorFrames < 600, "Unresponsive local selector");
            if (selectorFrames < 5) return;
            var screen = mc.screen;
            var buttons = screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                    .filter(b -> b.visible && b.active).toList();
            if (!picked) {
                String example = Component.translatable("ysm_aic.selector.example").getString();
                var row = buttons.stream().filter(b -> b.getMessage().getString().contains(example)).findFirst().orElseThrow();
                click(mc, row);
                picked = true;
            } else if (selectorFrames > 35 && !chosen) {
                String apply = Component.translatable("ysm_aic.selector.apply").getString();
                var use = buttons.stream().filter(b -> b.getMessage().getString().equals(apply)).findFirst();
                if (use.isPresent() && captured(mc, "maid-selector")) {
                    click(mc, use.get());
                    chosen = true;
                }
            }
        } catch (Throwable failure) {
            error = failure;
            mc.setScreen(null);
        }
    }

    private boolean captured(Minecraft mc, String label) {
        if (requested.add(label)) ActorViewer.capture(mc, label);
        return has("captured." + label);
    }

    private boolean drawn(EntityMaid maid) throws ReflectiveOperationException {
        return ysm && (boolean) actorDrawn.invoke(null, maid.getUUID());
    }

    private void next(String marker) {
        LOG.info("MAID_PHASE phase={} frames={} stable={} stats={}", phase, frames, stable, MaidGeometry.stats());
        signal(marker);
        phase++;
        stable = frames = 0;
    }

    boolean frame(Minecraft mc) throws Throwable {
        if (error != null) throw error;
        if (!has("maids.ready")) return false;
        var stats = MaidGeometry.stats();
        if (++frames % 120 == 0) {
            LOG.info("MAID_WAIT phase={} mask={} stable={} stats={}", phase, mask, stable, stats);
        }
        check(frames < 1200, "Stuck at phase " + phase);
        if (phase == 5) {
            if (!has("maids.removed") || mask != 0 || stats.uploads() != stats.releases()) return false;
            LOG.info("MAID_SHADOW events={} repeated={}", shadowEvents, shadowDuplicates);
            check(shadowDuplicates == 0, "Duplicate shadow bodies " + shadowDuplicates);
            check(duplicate == 0, "Duplicate world bodies " + duplicate);
            LOG.info("MAID_DRAW checked={} head={} geo={} ysm={} duplicate={} stats={}", checked,
                    headSamples.size(), geoSamples.size(), chosen, duplicate, stats);
            return true;
        }
        if (mask != 7) {
            stable = 0;
            return false;
        }
        var maids = mc.level.getEntitiesOfClass(EntityMaid.class, mc.player.getBoundingBox().inflate(8));
        if (maids.size() != 3) return false;
        maids.sort((a, b) -> Double.compare(b.getX(), a.getX()));
        var first = maids.get(0);
        var second = maids.get(1);
        check(second.isMaidInSittingPose() && !first.isMaidInSittingPose(), "Seat sync");
        check(poses[0] != poses[1], "Two actors shared the last pose");
        checked++;
        stable++;
        if (phase == 0 && stable >= 60) {
            var library = CustomPackLoader.MAID_MODELS;
            check(library.getModel("geckolib:winefox").isPresent(), "Geo model missing");
            check(headSamples.size() >= 3 && geoSamples.size() >= 3, "Static animation");
            if ("host".equals(MODE)) {
                check(stats.host() >= 3 * stable && stats.gpuSubmissions() == 0, "Host path");
            } else {
                check(stats.uploads() >= 2 && stats.uploads() < 5 && stats.gpuSubmissions() >= 3 * (stable - 1)
                        && stats.draws() >= stats.gpuSubmissions(), "No GPU reuse " + stats);
            }
            if (!captured(mc, "maid-trio")) return false;
            LOG.info("MAID_MODELS registry={} clock={} geo={} stats={}", library.getModelIdSet().size(),
                    headSamples.size(), geoSamples.size(), stats);
            next("maids.seen");
        } else if (phase == 1 && has("maids.icons") && mc.player.getInventory().getItem(1).is(InitItems.GARAGE_KIT.get())
                && stable >= 24 && captured(mc, "maid-icons")) {
            phase++;
            frames = stable = 0;
            if (ysm) {
                NeoForge.EVENT_BUS.post(new OpenYsmMaidScreenEvent(first));
                check(mc.screen != null, "No actor selector");
            }
        } else if (phase == 2 && (!ysm || (chosen && first.isYsmModel() && drawn(first)))) {
            check(!second.isYsmModel() && !drawn(second), "Selection changed another actor");
            next("maids.iconSeen");
        } else if (phase == 3 && has("maids.pair") && stable >= 40 && (!ysm || drawn(first) && drawn(second))) {
            check(!drawn(maids.get(2)), "YSM replaced a third actor");
            if (captured(mc, "maid-pair")) next("maids.pairSeen");
        } else if (phase == 4 && has("maids.restored") && !first.isYsmModel() && !second.isYsmModel()) {
            check(!drawn(first) && !drawn(second), "Stale actor submission");
            if (reload == null) {
                before = stats.uploads();
                reload = mc.reloadResourcePacks();
                stable = 0;
            } else if (reload.isDone() && stable >= 30) {
                reload.join();
                check(stats.releases() >= before, "Reload retained old meshes");
                if (!"host".equals(MODE)) check(stats.uploads() > before, "No re-upload after reload");
                if (captured(mc, "maid-reload")) next("maids.reloaded");
            }
        }
        return false;
    }
}
