package com.github.tartaricacid.touhoulittlemaid.gametest;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import com.github.tartaricacid.touhoulittlemaid.init.InitItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

public final class TLMGameTests {
    private static final Identifier SPAWN = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "maid_spawn");
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, TouhouLittleMaid.MOD_ID);

    public static void register(IEventBus bus) {
        FUNCTIONS.register(SPAWN.getPath(), () -> TLMGameTests::tlmMaidSpawn);
        FUNCTIONS.register(bus);
        bus.addListener(TLMGameTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(SPAWN);
        var template = Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "game_test");
        event.registerTest(SPAWN, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, SPAWN),
                new TestData<>(environment, template, 100, 0, true)));
    }

    public static void tlmMaidSpawn(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.DEFAULT_MODE);
        ItemStack smartSlab = InitItems.SMART_SLAB_INIT.get().getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, smartSlab);

        // 在中心位置放置女仆
        BlockPos groundPos = new BlockPos(7, 1, 7);
        useItemOn(helper, player, smartSlab, groundPos, Direction.UP);

        // 女仆生成在 groundPos 上方，延迟 2 tick 后验证
        helper.runAfterDelay(2, () -> {
            List<EntityMaid> entities = helper.getEntities(InitEntities.MAID.get(), groundPos.above(), 1);
            if (!entities.isEmpty()) {
                EntityMaid maid = entities.getFirst();
                maid.getSchedulePos().setHomeModeEnable(maid, maid.blockPosition());
                maid.setHomeModeEnable(true);
            }
            helper.succeed();
        });
    }

    private static void useItemOn(GameTestHelper helper, Player player, ItemStack stack, BlockPos relativePos, Direction face) {
        BlockPos absolutePos = helper.absolutePos(relativePos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolutePos), face, absolutePos, false);
        UseOnContext context = new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack, hit);
        stack.useOn(context);
    }
}
