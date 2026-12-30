package com.github.tartaricacid.touhoulittlemaid.compat.gun.common;

import com.github.tartaricacid.touhoulittlemaid.compat.gun.common.task.TaskGunAttack;
import com.github.tartaricacid.touhoulittlemaid.compat.gun.tacz.TacCompat;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public class GunCommonUtil {
    public static void initAndAddTask(TaskManager manager) {
        if (TacCompat.init()) {
            manager.add(new TaskGunAttack());
        }
    }

    public static boolean isInstalled() {
        return TacCompat.isInstalled();
    }

    public static boolean isGun(ItemStack stack) {
        return TacCompat.isGun(stack);
    }

    /**
     * 不单单判断枪械，还判断女仆是否在载具上 <br>
     * 女仆在载具上时也可以开火
     */
    public static boolean canStartAttacking(EntityMaid maid) {
        return isGun(maid.getMainHandItem());
    }

    @Nullable
    public static Identifier getGunId(ItemStack stack) {
        if (TacCompat.isGun(stack)) {
            return TacCompat.getGunId(stack);
        }
        return null;
    }

    public static Optional<Boolean> canSee(EntityMaid maid, LivingEntity target) {
        ItemStack handItem = maid.getMainHandItem();
        if (TacCompat.isGun(handItem)) {
            return Optional.of(TacCompat.canSee(maid, target));
        }
        return Optional.empty();
    }


    public static int performGunAttack(EntityMaid shooter, LivingEntity target, ItemStack gunItem) throws Exception {
        if (TacCompat.isGun(gunItem)) {
            return TacCompat.performGunAttack(shooter, target, gunItem);
        }
        return 100;
    }

    public static void onStop(EntityMaid maid) {
        TacCompat.stopAim(maid);
    }
}
