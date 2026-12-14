package com.iafexpansion.block;

import com.iafexpansion.ExpansionConfig;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.registry.ModBlocks;
import com.iafexpansion.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ElementForgeBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_BLOOD = 0;
    public static final int SLOT_INPUT = 1;
    public static final int SLOT_OUTPUT = 2;

    public final SimpleContainer inventory = new SimpleContainer(3) {
        @Override
        public void setChanged() {
            super.setChanged();
            ElementForgeBlockEntity.this.setChanged();
        }
    };
    private int cookTime;
    private int heat;

    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> ElementForgeBlockEntity.this.cookTime;
                case 1 -> ExpansionConfig.FORGE_COOK_TIME.get();
                case 2 -> ElementForgeBlockEntity.this.heat;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) {
                ElementForgeBlockEntity.this.cookTime = value;
            } else if (index == 2) {
                ElementForgeBlockEntity.this.heat = value;
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public ElementForgeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.FORGE_ENTITY.get(), pos, state);
    }

    public DragonElement getElement() {
        return this.getBlockState().getBlock() instanceof ElementForgeBlock block ? block.element : DragonElement.BLOSSOM;
    }

    /** Called by ElementBreath when a dragon's breath reaches this block. */
    public void onBreath(DragonElement element) {
        if (element == this.getElement()) {
            this.heat = 40;
        }
    }

    public boolean canCraft() {
        DragonElement e = this.getElement();
        ItemStack blood = this.inventory.getItem(SLOT_BLOOD);
        ItemStack input = this.inventory.getItem(SLOT_INPUT);
        ItemStack output = this.inventory.getItem(SLOT_OUTPUT);
        if (!blood.is(ModItems.BLOOD.get(e).get()) || !input.is(Items.IRON_INGOT)) {
            return false;
        }
        ItemStack result = new ItemStack(ModItems.INGOT.get(e).get());
        return output.isEmpty() || (ItemStack.isSameItemSameTags(output, result) && output.getCount() < output.getMaxStackSize());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ElementForgeBlockEntity forge) {
        boolean lit = forge.heat > 0;
        if (forge.heat > 0) {
            forge.heat--;
            if (forge.canCraft()) {
                forge.cookTime++;
                if (forge.cookTime >= ExpansionConfig.FORGE_COOK_TIME.get()) {
                    forge.cookTime = 0;
                    forge.inventory.removeItem(SLOT_BLOOD, 1);
                    forge.inventory.removeItem(SLOT_INPUT, 1);
                    ItemStack out = forge.inventory.getItem(SLOT_OUTPUT);
                    if (out.isEmpty()) {
                        forge.inventory.setItem(SLOT_OUTPUT, new ItemStack(ModItems.INGOT.get(forge.getElement()).get()));
                    } else {
                        out.grow(1);
                    }
                }
            } else {
                forge.cookTime = 0;
            }
        } else if (forge.cookTime > 0) {
            forge.cookTime = Math.max(0, forge.cookTime - 2);
        }
        boolean nowLit = forge.heat > 0;
        if (lit != nowLit || state.getValue(ElementForgeBlock.LIT) != nowLit) {
            level.setBlock(pos, state.setValue(ElementForgeBlock.LIT, nowLit), 3);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        net.minecraft.core.NonNullList<ItemStack> items = net.minecraft.core.NonNullList.withSize(3, ItemStack.EMPTY);
        for (int i = 0; i < 3; i++) {
            items.set(i, this.inventory.getItem(i));
        }
        net.minecraft.world.ContainerHelper.saveAllItems(tag, items);
        tag.putInt("CookTime", this.cookTime);
        tag.putInt("Heat", this.heat);
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        net.minecraft.core.NonNullList<ItemStack> items = net.minecraft.core.NonNullList.withSize(3, ItemStack.EMPTY);
        net.minecraft.world.ContainerHelper.loadAllItems(tag, items);
        for (int i = 0; i < 3; i++) {
            this.inventory.setItem(i, items.get(i));
        }
        this.cookTime = tag.getInt("CookTime");
        this.heat = tag.getInt("Heat");
    }

    @NotNull
    @Override
    public Component getDisplayName() {
        return Component.translatable("block.iafexpansion." + this.getElement().id() + "_dragonforge");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, @NotNull Inventory playerInventory, @NotNull Player player) {
        return new ElementForgeMenu(id, playerInventory, this.inventory, this.data, this.getElement());
    }
}
