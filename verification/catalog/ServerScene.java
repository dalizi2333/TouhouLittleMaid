package dev.engine_room.flywheel.actorcheck;

import com.github.tartaricacid.touhoulittlemaid.entity.info.ServerCustomPackLoader;
import com.github.tartaricacid.touhoulittlemaid.entity.item.EntityChair;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;
import java.util.Set;

import static dev.engine_room.flywheel.actorcheck.Control.*;

final class ServerScene {
    private final LivingEntity[] actors = new LivingEntity[3];
    private List<String> ids;
    private int group, tick, floor;

    void tick(ServerPlayer player) {
        if (++tick < 15) return;
        check(tick <= 3600, "Stuck on group " + group);
        if (ids == null) {
            ids = Catalog.sorted(ServerCustomPackLoader.SERVER_MAID_MODELS.getModelIdSet());
            var level = player.level();
            floor = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
            check(player.teleportTo(level, 0.5, floor, 0.5, Set.of(), 0, 12, true), "Teleport");
            player.setInvulnerable(true);
            for (int i = 0; i < actors.length; ++i) {
                var maid = new EntityMaid(level);
                actors[i] = maid;
                maid.snapTo(2 - i * 1.5, floor, 4, 180, 0);
                maid.setInvulnerable(true);
                maid.tame(player);
                maid.setInSittingPose(i == 1);
                maid.setModelId(ids.get(i));
                if (i == 2) maid.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                check(level.addFreshEntity(maid), "Spawn " + i);
            }
            signal("catalog.ready");
        }
        if (group == Catalog.GROUPS) return;
        if (has("catalog." + group)) {
            if (++group == Catalog.GROUPS) {
                for (var maid : actors) maid.discard();
                signal("catalog.end");
                return;
            }
            if (group == Catalog.MAID_GROUPS) {
                ids = Catalog.chairs(ServerCustomPackLoader.SERVER_CHAIR_MODELS.getModelIdSet());
                for (int i = 0; i < 3; i++) {
                    actors[i].discard();
                    var chair = new EntityChair(player.level(), 2 - 1.5 * i, floor, 4, 180);
                    chair.setModelId(Catalog.id(ids, group, i));
                    chair.setOwner(player);
                    chair.setInvulnerable(true);
                    chair.setTameableCanRide(false);
                    check(player.level().addFreshEntity(chair), "Spawn chair");
                    actors[i] = chair;
                }
            } else {
                for (int i = 0; i < actors.length; ++i) {
                    String key = Catalog.id(ids, group, i);
                    if (actors[i] instanceof EntityMaid maid) maid.setModelId(key);
                    else ((EntityChair) actors[i]).setModelId(key);
                }
            }
        }
        for (int i = 0; i < actors.length; i++) {
            var maid = actors[i];
            maid.setPos(2 - 1.5 * i, floor, 4);
            maid.setDeltaMovement(0, 0, 0);
            maid.setYRot(180);
            maid.setYBodyRot(180);
            maid.setYHeadRot(180 + (float)Math.sin(tick / 5.0) * 25);
        }
    }

    void verify() {
        check(group == Catalog.GROUPS, "Unfinished catalog");
        LOG.info("MAID_CATALOG_SERVER maids={} chairs={} ticks={}", Catalog.SIZE, ids.size(), tick);
    }
}
