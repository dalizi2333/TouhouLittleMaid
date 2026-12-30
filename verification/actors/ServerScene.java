package dev.engine_room.flywheel.actorcheck;

import com.github.tartaricacid.touhoulittlemaid.crafting.AltarRecipe;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import com.github.tartaricacid.touhoulittlemaid.init.InitItems;
import com.github.tartaricacid.touhoulittlemaid.util.MaidTagIO;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.HashSet;
import java.util.Set;

import static dev.engine_room.flywheel.actorcheck.Control.*;

final class ServerScene {
    private static final String REIMU = "touhou_little_maid:hakurei_reimu";
    private static final String FOX = "geckolib:winefox";
    private int tick, phase, ground;
    private final EntityMaid[] actors = new EntityMaid[3];
    private boolean ysm;

    private static void recipes(ServerLevel level) {
        int total = 0;
        var ids = new HashSet<String>();
        for (var recipe : level.recipeAccess().getRecipes()) {
            if (recipe.value() instanceof AltarRecipe altar) {
                total++;
                check(!altar.getResult().isEmpty(), "Empty altar recipe");
                if (!altar.isItemCraft()) ids.add(altar.getRecipeString());
            }
        }
        LOG.info("MAID_ALTAR count={} entities={}", total, ids);
        check(total > 20 && ids.containsAll(Set.of("spawn_box", "reborn_maid", "spawn_lightning_bolt")), "Altar templates");
    }

    private static int count(ResourceHandler<ItemResource> handler, ItemResource item) {
        int count = 0;
        for (int i = 0; i < handler.size(); i++) {
            if (handler.getResource(i).equals(item)) count += handler.getAmountAsInt(i);
        }
        return count;
    }

    private static void verifyState(EntityMaid maid, ServerPlayer player) {
        var level = player.level();
        check(MaidSchedule.DAY.activityAt(11999) == Activity.WORK && MaidSchedule.DAY.activityAt(12000) == Activity.IDLE
                && MaidSchedule.DAY.activityAt(-1) == Activity.REST && MaidSchedule.NIGHT.activityAt(7999) == Activity.REST
                && MaidSchedule.NIGHT.activityAt(8000) == Activity.IDLE && MaidSchedule.NIGHT.activityAt(12000) == Activity.WORK
                && MaidSchedule.NIGHT.activityAt(24000) == Activity.REST, "Schedule edges");
        maid.getBrain().setMemoryWithExpiry(MemoryModuleType.ATTACK_COOLING_DOWN, true, 43);
        maid.setSchedule(MaidSchedule.ALL);
        maid.setTask(TaskManager.findTask(Identifier.parse("touhou_little_maid:attack")).orElseThrow());
        check(maid.getBrain().getTimeUntilExpiry(MemoryModuleType.ATTACK_COOLING_DOWN) == 43, "Task change lost memory");
        check(maid.getScheduleDetail() == Activity.WORK, "Worker schedule");
        check(Double.isFinite(maid.getLeashOffset().lengthSqr()), "Leash queried a client model on the server");
        var inventory = maid.getCapability(Capabilities.Item.ENTITY, null);
        check(inventory != null && inventory.size() == maid.getAllInv().getSlots(), "Automation slots");
        var item = ItemResource.of(Items.CARROT);
        int before = count(inventory, item);
        try (var tx = Transaction.openRoot()) {
            check(inventory.insert(item, 7, tx) == 7, "Insert rejected");
            check(count(inventory, item) == before + 7, "Provisional insert");
        }
        check(count(inventory, item) == before, "Aborted insert leaked");
        try (var tx = Transaction.openRoot()) {
            check(inventory.insert(item, 7, tx) == 7, "Commit insert");
            tx.commit();
        }
        try (var tx = Transaction.openRoot()) {
            check(inventory.extract(item, 3, tx) == 3, "Extract rejected");
            check(count(inventory, item) == before + 4, "Provisional extract");
        }
        check(count(inventory, item) == before + 7, "Aborted extract leaked");
        var tag = MaidTagIO.save(level.registryAccess(), maid::saveWithoutId);
        var copy = new EntityMaid(level);
        copy.load(MaidTagIO.input(level.registryAccess(), tag));
        check(copy.getSchedule() == MaidSchedule.ALL && copy.getTask().getUid().equals(maid.getTask().getUid()), "Task save");
        check(copy.getModelId().equals(maid.getModelId()) && copy.isOwnedBy(player), "Owner or skin save");
        check(count(copy.getCapability(Capabilities.Item.ENTITY, null), item) == before + 7, "Item save");
        LOG.info("MAID_STATE task={} slots={} schedule={} ttl=43 rollback=true persisted=7",
                copy.getTask().getUid(), inventory.size(), copy.getSchedule());
    }

    private void spawn(ServerPlayer player) {
        var level = player.level();
        ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
        check(player.teleportTo(level, 0.5, ground, 0.5, Set.of(), 0, 12, true), "Teleport");
        player.setInvulnerable(true);
        ysm = ModList.get().isLoaded("ysm_aic");
        recipes(level);
        for (int i = 0; i < actors.length; i++) {
            var maid = actors[i] = new EntityMaid(level);
            maid.snapTo(2 - i * 1.5, ground, 4, 180, 0);
            maid.setInvulnerable(true);
            maid.tame(player);
            maid.setModelId(i == 2 ? FOX : REIMU);
            maid.setInSittingPose(i == 1);
            if (i == 0) {
                maid.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                verifyState(maid, player);
            }
            check(level.addFreshEntity(maid), "Spawn " + i);
        }
        signal("maids.ready");
    }

    void tick(ServerPlayer player) {
        if (++tick < 16) return;
        check(tick < 3500, "Stuck at phase " + phase);
        if (phase == 0) {
            spawn(player);
            phase++;
        }
        if (phase >= 5) return;
        for (int i = 0; i < actors.length; i++) {
            var maid = actors[i];
            check(maid.isAlive() && maid.isOwnedBy(player), "Maid removed");
            maid.setPos(2 - i * 1.5, ground, 4);
            maid.setDeltaMovement(0, 0, 0);
            maid.setYBodyRot(180);
            maid.setYRot(180);
            maid.setYHeadRot(180 + (i == 0 ? 24 * (float)Math.sin(tick / 8.0) : 0));
        }
        if (phase == 1 && has("maids.seen")) {
            check(actors[0].getTask().getUid().getPath().equals("attack"), "Lost active task");
            check(actors[1].isMaidInSittingPose(), "Lost seated state");
            check(actors[0].getBrain().isActive(Activity.WORK), "Work behavior not active");
            player.getInventory().setItem(1, new ItemStack(InitItems.GARAGE_KIT.get()));
            player.getInventory().setItem(2, new ItemStack(InitItems.PICNIC_BASKET.get()));
            player.getInventory().setItem(3, new ItemStack(InitItems.CHAIR.get()));
            signal("maids.icons");
            phase++;
        } else if (phase == 2 && has("maids.iconSeen")) {
            if (ysm) {
                check(actors[0].isYsmModel() && actors[0].getYsmModelId().equals("@example"), "Selector did not apply");
                check(!actors[1].isYsmModel() && !actors[2].isYsmModel(), "Selector affected another maid");
                actors[1].setYsmModel("@example", "0", net.minecraft.network.chat.Component.literal("test"));
                actors[1].setIsYsmModel(true);
            }
            signal("maids.pair");
            phase++;
        } else if (phase == 3 && has("maids.pairSeen")) {
            actors[0].setIsYsmModel(false);
            actors[1].setIsYsmModel(false);
            for (int slot = 1; slot <= 3; slot++) player.getInventory().setItem(slot, ItemStack.EMPTY);
            signal("maids.restored");
            phase++;
        } else if (phase == 4 && has("maids.reloaded")) {
            for (var maid : actors) maid.discard();
            signal("maids.removed");
            phase++;
        }
    }

    void verify() {
        check(phase == 5 && tick > 60, "Unfinished scene");
        LOG.info("MAID_SERVER ticks={} ysm={} entities=3", tick, ysm);
    }
}
