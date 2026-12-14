package com.iafexpansion.item;

import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.DragonElement;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** Dragonsteel and scale armor. Rendered with Ice and Fire's armor models for the element's model family. */
public class ElementArmorItem extends ArmorItem {
    public enum Kind {
        DRAGONSTEEL("dragonsteel"),
        SCALE("scale");

        public final String id;

        Kind(String id) {
            this.id = id;
        }
    }

    public final DragonElement element;
    public final Kind kind;

    public ElementArmorItem(DragonElement element, Kind kind, Type type, Properties properties) {
        super(ElementMaterials.armor(element, kind), type, properties);
        this.element = element;
        this.kind = kind;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return IafExpansion.MODID + ":textures/models/armor/" + this.element.id() + "_" + this.kind.id + (slot == EquipmentSlot.LEGS ? "_legs.png" : ".png");
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.iafexpansion." + this.kind.id + "_armor.desc." + this.element.id()).withStyle(this.element.textColor));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @NotNull
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity living, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                return com.iafexpansion.client.ArmorModels.get(ElementArmorItem.this.element, ElementArmorItem.this.kind, slot, original);
            }
        });
    }
}
