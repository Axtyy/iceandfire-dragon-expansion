package com.iafexpansion.element;

import com.github.alexthe666.iceandfire.entity.DragonType;

/** Which Ice and Fire dragon model (and base class) an element reuses. */
public enum ModelFamily {
    FIRE(DragonType.FIRE),
    ICE(DragonType.ICE),
    LIGHTNING(DragonType.LIGHTNING);

    public final DragonType iafType;

    ModelFamily(DragonType iafType) {
        this.iafType = iafType;
    }
}
