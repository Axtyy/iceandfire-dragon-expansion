package com.iafexpansion.block;

import com.iafexpansion.element.DragonElement;
import com.iafexpansion.registry.ModBlocks;
import com.iafexpansion.registry.ModItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

/** Slot layout matches Ice and Fire's dragonforge GUI so its artwork lines up. */
public class ElementForgeMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;
    public final DragonElement element;

    /** Client constructor. */
    public ElementForgeMenu(int id, Inventory playerInventory, FriendlyByteBuf buf) {
        this(id, playerInventory, new SimpleContainer(3), new SimpleContainerData(3), elementAt(playerInventory, buf));
    }

    private static DragonElement elementAt(Inventory inv, FriendlyByteBuf buf) {
        var state = inv.player.level().getBlockState(buf.readBlockPos());
        return state.getBlock() instanceof ElementForgeBlock block ? block.element : DragonElement.BLOSSOM;
    }

    public ElementForgeMenu(int id, Inventory playerInventory, Container container, ContainerData data, DragonElement element) {
        super(ModBlocks.FORGE_MENU.get(), id);
        this.container = container;
        this.data = data;
        this.element = element;
        this.addSlot(new Slot(container, ElementForgeBlockEntity.SLOT_INPUT, 68, 34) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.is(Items.IRON_INGOT);
            }
        });
        this.addSlot(new Slot(container, ElementForgeBlockEntity.SLOT_BLOOD, 86, 34) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.is(ModItems.BLOOD.get(element).get());
            }
        });
        this.addSlot(new Slot(container, ElementForgeBlockEntity.SLOT_OUTPUT, 148, 35) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
        this.addDataSlots(data);
    }

    public int cookProgress(int width) {
        int cook = this.data.get(0);
        int max = Math.max(1, this.data.get(1));
        return cook * width / max;
    }

    public boolean isHeated() {
        return this.data.get(2) > 0;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return this.container.stillValid(player);
    }

    @NotNull
    @Override
    public ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < 3) {
                if (!this.moveItemStackTo(stack, 3, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (stack.is(Items.IRON_INGOT)) {
                if (!this.moveItemStackTo(stack, 0, 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (stack.is(ModItems.BLOOD.get(this.element).get())) {
                if (!this.moveItemStackTo(stack, 1, 2, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }
}
