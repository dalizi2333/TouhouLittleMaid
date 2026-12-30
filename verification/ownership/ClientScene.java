package dev.engine_room.flywheel.actorcheck;

import com.elfmcys.ysm.client.render.gpu.PlayerModels;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.MaidGeometry;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.network.message.YsmMaidModelPackage;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static dev.engine_room.flywheel.actorcheck.Control.*;

final class ClientScene {
    private static final boolean OWNER = ROLE.equals("ViewerA");
    private static final Path LOCAL = Path.of("config", "yes_steve_model", "custom", "actor-local");
    private int phase, frames, stable, restored;
    private long beforeFrame, fallback;
    private boolean captured;
    private UUID identity;

    @SubscribeEvent
    public void begin(RenderFrameEvent.Pre event) {
        beforeFrame = submitted();
    }

    private static void select(EntityMaid maid, String folder) {
        ClientPacketDistributor.sendToServer(new YsmMaidModelPackage(maid.getId(), maid.getUUID(), folder, 0));
    }

    private static long submitted() {
        var stats = MaidGeometry.stats();
        return stats.gpuSubmissions() + stats.host();
    }

    boolean frame(Minecraft mc) {
        check(PAIRED, "Run with two viewers");
        if (!has("ownership.ready")) return false;
        check(++frames < 3000, "Stuck in phase " + phase);
        mc.options.hideGui = true;
        var visible = mc.level.getEntitiesOfClass(EntityMaid.class, mc.player.getBoundingBox().inflate(8));
        if (phase == 4) {
            if (!has("ownership.removed") || !visible.isEmpty()) return false;
            var stats = MaidGeometry.stats();
            if (stats.uploads() != stats.releases()) return false;
            check(!PlayerModels.localActorDrawn(identity), "Stale YSM submission after removal");
            check(Files.isDirectory(LOCAL) == OWNER, "Local model appeared or disappeared");
            LOG.info("MAID_OWNER_CLIENT role={} ysm={} selectedFrames={} hostBodies={} restored={} stats={}",
                    ROLE, OWNER, stable, fallback, restored, stats);
            return true;
        }
        if (visible.isEmpty()) return false;
        check(visible.size() == 1, "Wrong number of actors");
        var maid = visible.getFirst();
        if (phase == 0) {
            if (frames < 30) return false;
            identity = maid.getUUID();
            check(maid.isOwnedBy(mc.player) == OWNER, "Wrong owner");
            check(Files.isRegularFile(LOCAL.resolve("ysm.json")) == OWNER, "Wrong local fixture");
            signal("ownership.joined." + ROLE);
            phase++;
        }
        check(identity.equals(maid.getUUID()), "Actor replaced");
        boolean drawn = PlayerModels.localActorDrawn(identity);
        if (!OWNER) check(!drawn, "B rendered an uninstalled model");
        if (phase == 1 && has("ownership.joined.ViewerA") && has("ownership.joined.ViewerB")) {
            if (OWNER) select(maid, "actor-local");
            phase++;
        } else if (phase == 2 && has("ownership.selected") && maid.isYsmModel()) {
            check(maid.getYsmModelId().equals("actor-local") && maid.getYsmModelTexture().equals("0"), "Wrong key");
            if (OWNER && !drawn) return false;
            long bodies = submitted() - beforeFrame;
            check(OWNER ? bodies == 0 : bodies > 0, "Expected one body route for " + ROLE + " got " + bodies);
            fallback += bodies;
            if (stable++ == 0) {
                if (!OWNER) {
                    select(maid, "@example");
                    signal("ownership.tried");
                }
            }
            if (stable < 40) return false;
            if (!captured) {
                ActorViewer.capture(mc, "owner-" + ROLE);
                captured = true;
            }
            if (!has("captured.owner-" + ROLE)) return false;
            check(OWNER ? fallback == 0 : fallback >= stable, "Missing fallback or duplicate body " + fallback);
            signal("ownership.shown." + ROLE);
            phase++;
        } else if (phase == 3 && has("ownership.restore")) {
            if (OWNER && restored == 0) {
                select(maid, "");
                restored = 1;
            }
            if (maid.isYsmModel()) return false;
            check(!drawn, "YSM visible after restore");
            if (++restored >= 25) {
                signal("ownership.restored." + ROLE);
                phase++;
            }
        }
        return false;
    }
}
