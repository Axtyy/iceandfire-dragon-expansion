package com.iafexpansion.entity;

import com.github.alexthe666.iceandfire.entity.EntityStoneStatue;
import com.iafexpansion.IafExpansion;
import com.iafexpansion.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Set;

/**
 * A creature turned to gold by an Aurum dragon. Breaking it drops gold nuggets.
 * The trapped creature's data is sent to every player, so it is kept small: only what is needed to draw the creature.
 */
public class GoldStatue extends EntityStoneStatue {
    /** Data the statue never needs: AI memories, trades, inventories, riders, capabilities, nested statues. */
    private static final Set<String> STRIP = Set.of("Brain", "Offers", "Gossips", "Inventory", "Items", "Passengers", "StatueEntityTag",
        "ForgeCaps", "ForgeData", "Attributes", "ActiveEffects", "Leash", "Xp", "LastGossipDecay", "EnderItems", "SelectedItem",
        "recipeBook", "Bukkit.updateLevel", "UUID", "Motion", "Pos", "Rotation", "FallDistance", "Fire", "Air", "PortalCooldown");
    /** Largest single value kept; anything bigger is dropped. */
    private static final int MAX_ENTRY_BYTES = 2048;
    /** Hard cap for the whole trapped tag. */
    private static final int MAX_TAG_BYTES = 16384;

    public GoldStatue(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    public static GoldStatue fromEntity(LivingEntity parent) {
        GoldStatue statue = ModEntities.GOLD_STATUE.get().create(parent.level());
        if (statue == null) {
            return null;
        }
        CompoundTag tag = new CompoundTag();
        try {
            parent.saveWithoutId(tag);
        } catch (Exception ignored) {
            // Some mobs cannot be saved; the statue still renders with default data.
        }
        statue.setTrappedTag(sanitize(tag));
        statue.setTrappedEntityTypeString(ForgeRegistries.ENTITY_TYPES.getKey(parent.getType()).toString());
        statue.setTrappedEntityWidth(parent.getBbWidth());
        statue.setTrappedHeight(parent.getBbHeight());
        statue.setTrappedScale(parent.getScale());
        statue.moveTo(parent.getX(), parent.getY(), parent.getZ(), parent.getYRot(), parent.getXRot());
        statue.yBodyRot = parent.yBodyRot;
        statue.setYHeadRot(parent.getYHeadRot());
        return statue;
    }

    private static boolean isStatueType(String id) {
        return id.equals(IafExpansion.MODID + ":gold_statue") || id.equals("iceandfire:stone_statue");
    }

    /** Keeps only small, render-relevant data from a creature's saved tag. */
    public static CompoundTag sanitize(CompoundTag in) {
        CompoundTag out = in.copy();
        STRIP.forEach(out::remove);
        for (String key : new ArrayList<>(out.getAllKeys())) {
            if (sizeOf(out.get(key)) > MAX_ENTRY_BYTES) {
                out.remove(key);
            }
        }
        if (sizeOf(out) > MAX_TAG_BYTES) {
            // Still too big: keep only appearance basics.
            CompoundTag minimal = new CompoundTag();
            for (String key : new String[]{"Variant", "Type", "VillagerData", "Age", "IsBaby", "Size", "Color", "CustomName", "ArmorItems", "HandItems"}) {
                if (out.contains(key)) {
                    minimal.put(key, out.get(key));
                }
            }
            out = sizeOf(minimal) > MAX_TAG_BYTES ? new CompoundTag() : minimal;
        }
        return out;
    }

    /** Serialized size of a tag in bytes. */
    public static int sizeOf(Tag tag) {
        if (tag == null) {
            return 0;
        }
        int[] count = {0};
        try (DataOutputStream out = new DataOutputStream(new OutputStream() {
            @Override
            public void write(int b) {
                count[0]++;
            }

            @Override
            public void write(byte @NotNull [] b, int off, int len) {
                count[0] += len;
            }
        })) {
            tag.write(out);
        } catch (IOException e) {
            return Integer.MAX_VALUE;
        }
        return count[0];
    }

    /**
     * Repairs statues saved by earlier versions: unwraps statues-of-statues and shrinks oversized data before the statue is
     * ever sent to a player (oversized statue data disconnects players with "NBT tag too big").
     */
    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        String type = this.getTrappedEntityTypeString();
        CompoundTag trapped = this.getTrappedTag();
        int depth = 0;
        while (isStatueType(type) && depth++ < 256) {
            String innerType = trapped.getString("StatueEntityType");
            CompoundTag inner = trapped.getCompound("StatueEntityTag");
            if (innerType.isEmpty()) {
                break;
            }
            type = innerType;
            trapped = inner;
        }
        if (isStatueType(type)) {
            type = "minecraft:pig";
            trapped = new CompoundTag();
        }
        this.setTrappedEntityTypeString(type);
        this.setTrappedTag(sanitize(trapped));
        if (depth > 0) {
            IafExpansion.LOGGER.info("Repaired a nested gold statue at {} ({} levels)", this.blockPosition().toShortString(), depth);
        }
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (this.level().isClientSide || !(source.getEntity() instanceof Player)) {
            return false;
        }
        int nuggets = Mth.clamp(Math.round(this.getTrappedWidth() * this.getTrappedHeight() * 9.0F), 2, 36);
        this.spawnAtLocation(new ItemStack(Items.GOLD_NUGGET, nuggets), 0.5F);
        this.playSound(SoundEvents.CHAIN_BREAK, 1.0F, 0.8F);
        this.discard();
        return true;
    }
}
