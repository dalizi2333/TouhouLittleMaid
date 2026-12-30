package dev.engine_room.flywheel.actorcheck;

import com.github.tartaricacid.touhoulittlemaid.client.gui.entity.maid.AbstractMaidContainerGui;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidGeometry;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.BedrockLivingRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.EntityMaidRenderer;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;

import cn.sh1rocu.tacz.compat.meshloader.render.PolyMeshGpuRenderer;
import com.elfmcys.ysm.client.render.gpu.PlayerModels;
import com.tacz.guns.client.renderer.item.GunItemRendererWrapper;
import com.tacz.guns.client.renderer.snapshot.BedrockWorldCubes;
import mods.flammpfeil.slashblade.client.renderer.util.BladeGeometry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;

import java.util.HashSet;
import java.util.Set;

import static dev.engine_room.flywheel.actorcheck.Control.*;

final class ClientScene {
    private final Set<String> requested = new HashSet<>();
    private int phase, frames, screenFrames, grips, side, guns, gunVertices;

    ClientScene() {
        check(PolyMeshGpuRenderer.observer == null, "Another observer owns the TaCZ probe");
        PolyMeshGpuRenderer.observer = new PolyMeshGpuRenderer.DrawObserver() {
            @Override public void drawn(boolean flywheel, int vertices) {}
            @Override public void uploaded(boolean flywheel, int vertices) {}

            @Override
            public void worldDrawn(ItemDisplayContext context, Identifier key, boolean replacement, int vertices) {
                if (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                        || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
                    guns++;
                    gunVertices += vertices;
                }
            }
        };
    }
    private final Matrix4f hand = new Matrix4f();
    private java.util.UUID selected;

    @SubscribeEvent
    public void attachment(RenderLivingEvent.Post<?, ?, ?> event) {
        if (!ActorViewer.shadowPass() && event.getRenderer() instanceof EntityMaidRenderer
                && event.getRenderState() instanceof BedrockLivingRenderer.State state && selected != null
                && Math.abs(state.x - 2) < 0.05 && PlayerModels.copyLocalActorHand(selected, false, hand)) {
            if (hand.isFinite()) grips++;
            else error = new AssertionError("Invalid grip");
        }
    }
    private boolean open, picked, chosen, swing;
    private Throwable error;

    private void click(Minecraft mc, int x, int y) {
        var mouse = new MouseButtonEvent(x, y, new MouseButtonInfo(0, 0));
        check(mc.screen.mouseClicked(mouse, false), "Unclickable control " + x + "," + y);
        if (mc.screen != null) mc.screen.mouseReleased(mouse);
    }

    private boolean captured(Minecraft mc, String label) {
        if (requested.add(label)) ActorViewer.capture(mc, label);
        return has("captured." + label);
    }

    @SubscribeEvent
    public void screen(RenderFrameEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (phase != 3 || mc.screen == null || mc.getOverlay() != null) return;
        try {
            check(++screenFrames < 400, "Unresponsive menu " + mc.screen.getClass());
            if (mc.screen instanceof AbstractMaidContainerGui<?> screen && !open) {
                if (screenFrames >= 20 && captured(mc, "maid-inventory")) {
                    click(mc, screen.getLeftPos() + 55, screen.getTopPos() + 17);
                    open = true;
                    screenFrames = 0;
                }
            } else if (open && screenFrames > 8) {
                var buttons = mc.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                        .filter(b -> b.visible && b.active).toList();
                if (!picked) {
                    String title = Component.translatable("ysm_aic.selector.example").getString();
                    var row = buttons.stream().filter(b -> b.getMessage().getString().contains(title)).findFirst().orElseThrow();
                    click(mc, row.getX() + 4, row.getY() + 4);
                    picked = true;
                } else if (!chosen && screenFrames > 30) {
                    String apply = Component.translatable("ysm_aic.selector.apply").getString();
                    var use = buttons.stream().filter(b -> b.getMessage().getString().equals(apply)).findFirst();
                    if (use.isPresent() && captured(mc, "maid-local-selector")) {
                        click(mc, use.get().getX() + 4, use.get().getY() + 4);
                        chosen = true;
                    }
                }
            }
        } catch (Throwable failure) {
            error = failure;
            mc.setScreen(null);
        }
    }

    private void next(String marker) {
        signal(marker);
        phase++;
        frames = 0;
    }

    boolean frame(Minecraft mc) throws Throwable {
        if (error != null) throw error;
        if (!has("fight.ready")) return false;
        mc.options.hideGui = true;
        var maids = mc.level.getEntitiesOfClass(EntityMaid.class, mc.player.getBoundingBox().inflate(8));
        check(++frames < 2000, "Stuck phase " + phase);
        if (phase == 4) {
            var stats = MaidGeometry.stats();
            var blade = BladeGeometry.counters();
            var cubes = BedrockWorldCubes.stats();
            if (!has("fight.cleanup") || !maids.isEmpty() || stats.uploads() != stats.releases()
                    || blade.uploads() != blade.releases() || cubes.uploads() != cubes.releases()) return false;
            check(swing && chosen && grips > 0, "Missing melee swing, YSM selection or grip " + swing + "/" + chosen + "/" + grips);
            // The player has no YSM body in this scene. A successful grip alone would also
            // pass if the maid had silently fallen back to a post-composite draw.
            var packs = PlayerModels.packStats();
            if (System.getProperty("actor.expectedBackend") != null) {
                check(packs.world() > 0 && packs.shadows() > 0 && packs.solved() > 0 && packs.fallback() == 0,
                        "Missing maid in Iris entity or shadow pass " + packs);
            } else {
                check(packs.world() == 0 && packs.shadows() == 0, "Iris active without pack " + packs);
            }
            LOG.info("MAID_YSM_PACK {}", packs);
            LOG.info("MAID_WEAPONS polyThird={} polyVertices={} blade={}", guns, gunVertices, blade);
            LOG.info("MAID_CUBES {}", cubes);
            check(guns == 0 && gunVertices == 0, "Gun unexpectedly submitted a second mesh");
            if (!MODE.equals("host") && !"false".equalsIgnoreCase(System.getProperty("tacz.aic.cubes", "auto"))) {
                check(cubes.thirdPerson() >= 20 && cubes.ground() >= 20, "Missing world gun " + cubes);
                check(cubes.residentBytes() == 0 && cubes.vertices() > 0, "Leaked world layouts " + cubes);
            } else {
                check(cubes.host() > 20 && cubes.draws() == 0, "Host route skipped " + cubes);
            }
            check(!GunItemRendererWrapper.IS_MAIN_HAND_SUBMIT, "TaCZ main arm escaped a submission");
            PolyMeshGpuRenderer.observer = null;
            LOG.info("MAID_GRIP frames={} position={},{},{}", grips, hand.m30(), hand.m31(), hand.m32());
            LOG.info("MAID_FIGHT_CLIENT swing={} chosen={} stats={} blade={}", swing, chosen, stats, blade);
            return true;
        }
        if (maids.size() != 3) return false;
        maids.sort((a, b) -> Double.compare(b.getX(), a.getX()));
        var first = maids.get(0);
        selected = first.getUUID();
        swing |= first.swinging;
        if (phase == 0 && frames >= 60) {
            var blade = BladeGeometry.counters();
            var actors = MaidGeometry.stats();
            if (MODE.equals("host")) {
                check(blade.draws() == 0 && blade.fallbacks() > 0, "Host blade path " + blade);
                check(actors.gpuSubmissions() == 0 && actors.host() > 0, "Host maid path " + actors);
            } else {
                check(blade.draws() > 0, "Missing maid blade or sheath");
                check(actors.gpuSubmissions() > 0, "Missing world actors");
            }
            if (captured(mc, "maid-loadout")) {
                if (side++ == 0) signal("fight.side");
                if (side > 65 && captured(mc, "maid-side")) next("fight.seen");
            }
        } else if (phase == 1 && has("fight.ranged") && captured(mc, "maid-aim")) {
            next("fight.aim");
        } else if (phase == 2 && has("fight.landed") && captured(mc, "maid-shot")) {
            next("fight.done");
        } else if (phase == 3 && chosen && first.isYsmModel() && PlayerModels.localActorDrawn(first.getUUID())
                && grips >= 20 && captured(mc, "maid-equipped-ysm")) {
            check(mc.player.containerMenu == mc.player.inventoryMenu, "Orphaned client container");
            next("fight.closed");
        }
        return false;
    }
}
