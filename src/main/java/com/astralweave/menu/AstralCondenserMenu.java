package com.astralweave.menu;

import com.astralweave.block.entity.AstralCondenserBlockEntity;
import com.astralweave.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Server/client menu for the Astral Condenser. Slots 0-3 belong to the
 * machine; slots 4-30 are the player's main inventory and 31-39 the hotbar.
 */
public class AstralCondenserMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOT_COUNT = 4;
    public static final int PLAYER_INVENTORY_START = MACHINE_SLOT_COUNT;
    public static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 36;

    private final Container condenser;
    private final ContainerData data;

    /** Client-side constructor used by the menu type. */
    public AstralCondenserMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(MACHINE_SLOT_COUNT), new SimpleContainerData(AstralCondenserBlockEntity.DATA_COUNT));
    }

    public AstralCondenserMenu(int containerId, Inventory inventory, AstralCondenserBlockEntity condenser) {
        this(containerId, inventory, condenser, condenser);
    }

    public AstralCondenserMenu(int containerId, Inventory inventory, Container condenser, ContainerData data) {
        super(ModMenus.ASTRAL_CONDENSER.get(), containerId);
        checkContainerSize(condenser, MACHINE_SLOT_COUNT);
        checkContainerDataCount(data, AstralCondenserBlockEntity.DATA_COUNT);
        this.condenser = condenser;
        this.data = data;

        this.addSlot(new Slot(condenser, AstralCondenserBlockEntity.INPUT_A_SLOT, 32, 24));
        this.addSlot(new Slot(condenser, AstralCondenserBlockEntity.INPUT_B_SLOT, 58, 24));
        this.addSlot(new Slot(condenser, AstralCondenserBlockEntity.FUEL_SLOT, 45, 62));
        this.addSlot(new Slot(condenser, AstralCondenserBlockEntity.OUTPUT_SLOT, 128, 37) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        this.addStandardInventorySlots(inventory, 8, 98);
        this.addDataSlots(data);
    }

    public int getEnergy() {
        return this.data.get(AstralCondenserBlockEntity.DATA_ENERGY);
    }

    public int getMaxEnergy() {
        return AstralCondenserBlockEntity.MAX_ENERGY;
    }

    public int getProgress() {
        return this.data.get(AstralCondenserBlockEntity.DATA_PROGRESS);
    }

    public int getMaxProgress() {
        return Math.max(1, this.data.get(AstralCondenserBlockEntity.DATA_MAX_PROGRESS));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack clicked = stack.copy();

        if (slotIndex == AstralCondenserBlockEntity.OUTPUT_SLOT) {
            if (!this.moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, clicked);
        } else if (slotIndex < MACHINE_SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            // First try the machine slots (including fuel). Fuel items were inserted before raw materials.
            if (!this.moveItemStackTo(stack, 0, MACHINE_SLOT_COUNT, false)) {
                boolean inMainInventory = slotIndex < PLAYER_INVENTORY_START + 27;
                if (inMainInventory) {
                    if (!this.moveItemStackTo(stack, PLAYER_INVENTORY_START + 27, PLAYER_INVENTORY_END, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!this.moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_START + 27, false)) {
                    return ItemStack.EMPTY;
                }
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == clicked.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return clicked;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.condenser.stillValid(player);
    }
}
