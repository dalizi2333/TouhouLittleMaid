package dev.engine_room.flywheel.actorcheck;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.util.MaidTagIO;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Set;

import static dev.engine_room.flywheel.actorcheck.Control.*;

/** Two clients share a selection key. Only the owner has a local copy under that key. */
final class ServerScene {
    private int tick, ground, phase, guard;
    private EntityMaid maid;

    void tick(ServerPlayer owner) {
        check(PAIRED && ++tick < 3500, "Expected both clients and a timely selection, phase " + phase);
        if (tick < 15 || phase == 5) return;
        var level = owner.level();
        var witness = level.getServer().getPlayerList().getPlayerByName("ViewerB");
        check(witness != null, "Missing observer");
        if (phase == 0) {
            ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
            check(owner.teleportTo(level, -0.6, ground, 0.5, Set.of(), -18, 12, true), "Teleport A");
            check(witness.teleportTo(level, 1.6, ground, 0.5, Set.of(), 18, 12, true), "Teleport B");
            maid = new EntityMaid(level);
            maid.snapTo(0.5, ground, 4, 180, 0);
            maid.tame(owner);
            maid.setInvulnerable(true);
            maid.setModelId("touhou_little_maid:hakurei_reimu");
            check(level.addFreshEntity(maid), "Spawn");
            signal("ownership.ready");
            phase++;
        }
        maid.setPos(0.5, ground, 4);
        maid.setDeltaMovement(0, 0, 0);
        maid.setYRot(180);
        maid.setYBodyRot(180);
        maid.setYHeadRot(180);
        check(maid.isAlive() && maid.isOwnedBy(owner) && !maid.isOwnedBy(witness), "Ownership changed");
        check(owner.isWithinEntityInteractionRange(maid, 2) && witness.isWithinEntityInteractionRange(maid, 2),
                "Both players must be close enough");
        if (phase == 1 && maid.isYsmModel()) {
            check(active(maid), "Wrong initial selection");
            var tag = MaidTagIO.save(level.registryAccess(), maid::saveWithoutId);
            var copy = new EntityMaid(level);
            copy.load(MaidTagIO.input(level.registryAccess(), tag));
            check(active(copy) && copy.isOwnedBy(owner), "Selection or ownership was not persisted");
            signal("ownership.selected");
            phase++;
        } else if (phase == 2) {
            check(active(maid), "Observer changed the owner's model");
            if (has("ownership.tried") && has("ownership.shown.ViewerA") && has("ownership.shown.ViewerB")) {
                guard = tick;
                phase++;
            }
        } else if (phase == 3) {
            check(active(maid), "Observer bypassed ownership");
            if (tick - guard >= 20) {
                signal("ownership.restore");
                phase++;
            }
        } else if (phase == 4 && !maid.isYsmModel()) {
            check(maid.getYsmModelId().isEmpty() && maid.getYsmModelTexture().isEmpty(), "Stale selection");
            if (has("ownership.restored.ViewerA") && has("ownership.restored.ViewerB")) {
                maid.discard();
                signal("ownership.removed");
                phase++;
            }
        }
    }

    private static boolean active(EntityMaid entity) {
        return entity.isYsmModel() && entity.getYsmModelId().equals("actor-local") && entity.getYsmModelTexture().equals("0");
    }

    void verify() {
        check(phase == 5 && maid.isRemoved(), "Incomplete ownership check");
        LOG.info("MAID_OWNER_SERVER saved=true guard={} restored=true", tick - guard);
    }
}
