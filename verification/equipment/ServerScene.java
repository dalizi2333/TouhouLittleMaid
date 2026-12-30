package dev.engine_room.flywheel.actorcheck;

import com.github.tartaricacid.touhoulittlemaid.compat.gun.common.task.TaskGunAttack;
import com.github.tartaricacid.touhoulittlemaid.compat.gun.tacz.TacCompat;
import com.github.tartaricacid.touhoulittlemaid.compat.slashblade.SlashBladeCompat;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.backpack.BackpackManager;
import com.github.tartaricacid.touhoulittlemaid.entity.backpack.SmallBackpack;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskAttack;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import mods.flammpfeil.slashblade.SlashBlade;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Set;

import static dev.engine_room.flywheel.actorcheck.Control.*;

final class ServerScene {
    private final EntityMaid[] actors = new EntityMaid[3];
    private LivingEntity target;
    private ItemEntity drop;
    private int tick, phase, floor, start;
    private boolean melee, fired, aimed;
    private float gunDamage;

    private void setup(ServerPlayer player) {
        var level = player.level();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        level.getGameRules().set(GameRules.SPAWN_MOBS, false, level.getServer());
        floor = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
        check(player.teleportTo(level, 0.5, floor, 0.5, Set.of(), 0, 11, true), "Teleport");
        player.setInvulnerable(true);
        player.getInventory().clearContent();
        for (int i = 0; i < actors.length; i++) {
            var maid = actors[i] = new EntityMaid(level);
            maid.snapTo(2 - i * 1.5, floor, 4, 180, 0);
            maid.setInvulnerable(true);
            maid.tame(player);
            maid.setSchedule(MaidSchedule.ALL);
            maid.setModelId(i == 2 ? "geckolib:winefox" : "touhou_little_maid:hakurei_reimu");
            check(level.addFreshEntity(maid), "Spawn " + i);
        }
        actors[0].setTask(TaskManager.findTask(TaskAttack.UID).orElseThrow());
        actors[0].setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
        actors[0].setMaidBackpackType(BackpackManager.findBackpack(SmallBackpack.ID).orElseThrow());
        var def = SlashBlade.getSlashBladeDefinitionRegistry(level).getValue(SlashBlade.prefix("yasha"));
        check(def != null, "Blade definition");
        actors[1].setItemSlot(EquipmentSlot.MAINHAND, def.getBlade(level.registryAccess()));
        check(SlashBladeCompat.isSlashBladeItem(actors[1].getMainHandItem()), "Blade bridge");
        boolean rifle = Boolean.getBoolean("maid.rifle");
        var builder = GunItemBuilder.create().setId(Identifier.parse(rifle ? "tacz:m4a1" : "tacz:glock_17"))
                .setFireMode(FireMode.SEMI).setAmmoCount(9).setAmmoInBarrel(true);
        if (rifle) {
            builder.putAttachment(AttachmentType.SCOPE, Identifier.parse("tacz:scope_acog_ta31"));
            builder.putAttachment(AttachmentType.GRIP, Identifier.parse("tacz:grip_rk0"));
            builder.putAttachment(AttachmentType.MUZZLE, Identifier.parse("tacz:muzzle_brake_pioneer"));
        }
        var weapon = builder.build();
        if (rifle) {
            var gun = IGun.getIGunOrNull(weapon);
            check(gun != null && gun.getAttachmentId(weapon, AttachmentType.SCOPE).getPath().equals("scope_acog_ta31")
                    && gun.getAttachmentId(weapon, AttachmentType.GRIP).getPath().equals("grip_rk0")
                    && gun.getAttachmentId(weapon, AttachmentType.MUZZLE).getPath().equals("muzzle_brake_pioneer"),
                    "Missing optic, foregrip or muzzle");
            LOG.info("MAID_RIFLE attachments=3");
        }
        actors[2].setItemSlot(EquipmentSlot.MAINHAND, weapon);
        drop = new ItemEntity(level, 0.5, floor + 0.1, 3, weapon.copy(), 0, 0, 0);
        drop.setNeverPickUp();
        check(level.addFreshEntity(drop), "Ground gun");
        check(TacCompat.isInstalled() && TacCompat.isGun(actors[2].getMainHandItem()), "TaCZ bridge");
        LOG.info("MAID_LOADOUT melee={} blade={} gun={} backpack={}", actors[0].getMainHandItem().getItem(),
                actors[1].getMainHandItem().getItem(), TacCompat.getGunId(weapon), actors[0].getMaidBackpackType().getId());
        next("fight.ready");
    }

    private void spawn(ServerLevel level, double x, double z) {
        var husk = EntityType.HUSK.create(level, EntitySpawnReason.COMMAND);
        check(husk != null, "No husk");
        husk.setNoAi(true);
        husk.setPersistenceRequired();
        husk.snapTo(x, floor, z, 180, 0);
        check(level.addFreshEntity(husk), "No target");
        target = husk;
    }

    private void next(String marker) {
        signal(marker);
        start = tick;
        phase++;
    }

    private int ammo() {
        var stack = actors[2].getMainHandItem();
        var gun = IGun.getIGunOrNull(stack);
        check(gun != null, "Lost weapon");
        return gun.getCurrentAmmoCount(stack) + (gun.hasBulletInBarrel(stack) ? 1 : 0);
    }

    void tick(ServerPlayer player) {
        if (++tick < 18) return;
        if (actors[0] == null) setup(player);
        if (tick - start > 600) throw new AssertionError("Stuck phase=" + phase + " ammo=" + ammo());
        if (phase == 6) return;
        for (int i = 0; i < 3; ++i) {
            var maid = actors[i];
            maid.setPos(2 - i * 1.5, floor, 4);
            maid.setDeltaMovement(0, 0, 0);
            if (phase == 2 && i == 0 || phase == 3 && i == 2) continue;
            float yaw = phase == 1 && has("fight.side") ? 112 : 180;
            maid.setYRot(yaw);
            maid.setYBodyRot(yaw);
            maid.setYHeadRot(yaw);
        }
        if (phase == 1 && has("fight.seen")) {
            spawn(player.level(), 2.35, 5.4);
            next("fight.melee");
        } else if (phase == 2) {
            var maid = actors[0];
            if (tick % 40 == 0) LOG.info("MAID_MELEE_WAIT target={} hp={} owner={}", maid.getTarget() == target,
                    target.getHealth(), target.getLastHurtByMob() == maid);
            if (target.getLastHurtByMob() == maid && target.getHealth() < target.getMaxHealth()) {
                melee = true;
                LOG.info("MAID_MELEE landed={} ticks={}", target.getMaxHealth() - target.getHealth(), tick - start);
                target.discard();
                maid.setInSittingPose(true);
                actors[2].setTask(TaskManager.findTask(TaskGunAttack.UID).orElseThrow());
                initialAmmo = ammo();
                spawn(player.level(), -1, 11);
                next("fight.ranged");
            }
        } else if (phase == 3) {
            var gunner = actors[2];
            aimed |= gunner.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == target;
            fired |= ammo() < initialAmmo;
            if (tick % 40 == 0) LOG.info("MAID_TA_WAIT acquired={} hp={} ammo={} task={}", aimed, target.getHealth(),
                    ammo(), gunner.getTask().getUid());
            gunDamage = target.getMaxHealth() - target.getHealth();
            if (aimed && fired && gunDamage > 0 && has("fight.aim")) {
                LOG.info("MAID_TA acquired={} damage={} ammoBefore={} remaining={} ticks={}", aimed, gunDamage,
                        initialAmmo, ammo(), tick - start);
                target.discard();
                gunner.setInSittingPose(true);
                actors[0].setInSittingPose(false);
                next("fight.landed");
            }
        } else if (phase == 4 && has("fight.done")) {
            check(actors[0].openMaidGui(player), "Could not open inventory");
            next("fight.menu");
        } else if (phase == 5 && has("fight.closed")) {
            check(player.containerMenu == player.inventoryMenu, "Orphaned inventory");
            drop.discard();
            for (var maid : actors) maid.discard();
            next("fight.cleanup");
        }
    }

    private int initialAmmo;

    void verify() {
        check(phase == 6 && melee && aimed && fired && gunDamage > 0, "Combat incomplete");
        LOG.info("MAID_FIGHT ticks={} melee={} ranged={} ammo=true", tick, melee, gunDamage);
    }
}
