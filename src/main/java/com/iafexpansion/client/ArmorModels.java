package com.iafexpansion.client;

import com.github.alexthe666.iceandfire.client.model.armor.ModelDragonsteelFireArmor;
import com.github.alexthe666.iceandfire.client.model.armor.ModelDragonsteelIceArmor;
import com.github.alexthe666.iceandfire.client.model.armor.ModelDragonsteelLightningArmor;
import com.github.alexthe666.iceandfire.client.model.armor.ModelFireDragonScaleArmor;
import com.github.alexthe666.iceandfire.client.model.armor.ModelIceDragonScaleArmor;
import com.github.alexthe666.iceandfire.client.model.armor.ModelLightningDragonScaleArmor;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.item.ElementArmorItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;

/** Picks Ice and Fire's armor model for the element's model family, so the recolored textures line up. */
public final class ArmorModels {
    private static final Map<String, HumanoidModel<?>> CACHE = new HashMap<>();

    private ArmorModels() {
    }

    public static HumanoidModel<?> get(DragonElement element, ElementArmorItem.Kind kind, EquipmentSlot slot, HumanoidModel<?> original) {
        boolean inner = slot == EquipmentSlot.LEGS || slot == EquipmentSlot.HEAD;
        String key = element.family + "/" + kind + "/" + inner;
        return CACHE.computeIfAbsent(key, k -> {
            if (kind == ElementArmorItem.Kind.DRAGONSTEEL) {
                return switch (element.family) {
                    case FIRE -> new ModelDragonsteelFireArmor(inner);
                    case ICE -> new ModelDragonsteelIceArmor(inner);
                    case LIGHTNING -> new ModelDragonsteelLightningArmor(inner);
                };
            }
            return switch (element.family) {
                case FIRE -> new ModelFireDragonScaleArmor(inner);
                case ICE -> new ModelIceDragonScaleArmor(inner);
                case LIGHTNING -> new ModelLightningDragonScaleArmor(inner);
            };
        });
    }
}
