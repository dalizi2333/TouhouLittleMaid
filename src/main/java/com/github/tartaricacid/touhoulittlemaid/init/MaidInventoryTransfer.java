package com.github.tartaricacid.touhoulittlemaid.init;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStackResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.ArrayList;
import java.util.List;

/** Expose the existing equipment, backpack and bauble slots to transactional automation. */
final class MaidInventoryTransfer extends ItemStackResourceHandler {
    private final IItemHandlerModifiable inventory;
    private final int slot;

    static ResourceHandler<ItemResource> wrap(IItemHandlerModifiable inventory) {
        List<ResourceHandler<ItemResource>> slots = new ArrayList<>(inventory.getSlots());
        for (int i = 0; i < inventory.getSlots(); i++) {
            slots.add(new MaidInventoryTransfer(inventory, i));
        }
        return new CombinedResourceHandler<>(slots);
    }

    private MaidInventoryTransfer(IItemHandlerModifiable inventory, int slot) {
        this.inventory = inventory;
        this.slot = slot;
    }

    @Override
    protected ItemStack getStack() {
        // The transfer helper may mutate the returned stack before calling setStack.
        return inventory.getStackInSlot(slot).copy();
    }

    @Override
    protected void setStack(ItemStack stack) {
        inventory.setStackInSlot(slot, stack);
    }

    @Override
    protected boolean isValid(ItemResource resource) {
        return !resource.isEmpty() && inventory.isItemValid(slot, resource.toStack(1));
    }

    @Override
    protected int getCapacity(ItemResource resource) {
        return Math.min(inventory.getSlotLimit(slot), super.getCapacity(resource));
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (amount <= 0 || resource.isEmpty()) {
            return super.insert(index, resource, amount, transaction);
        }
        int offered = Math.min(amount, getCapacity(resource));
        int accepted = offered - inventory.insertItem(slot, resource.toStack(offered), true).getCount();
        return super.insert(index, resource, accepted, transaction);
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (amount <= 0 || resource.isEmpty()) {
            return super.extract(index, resource, amount, transaction);
        }
        ItemStack available = inventory.extractItem(slot, amount, true);
        return super.extract(index, resource, resource.matches(available) ? available.getCount() : 0, transaction);
    }
}
