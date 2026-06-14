package com.smartmobevolution.util;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

/**
 * Derives a player's {@link ArmorTier} from their currently-equipped armour, taking the highest
 * tier among the four armour slots. Classification is by item registry path, which is stable
 * across the vanilla armour sets. Server-thread only.
 */
public final class ArmorClassifier {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private ArmorClassifier() {
    }

    public static ArmorTier classify(PlayerEntity player) {
        ArmorTier best = ArmorTier.NONE;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ArmorTier tier = tierOf(player.getEquippedStack(slot));
            if (tier.ordinal() > best.ordinal()) {
                best = tier;
            }
        }
        return best;
    }

    private static ArmorTier tierOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return ArmorTier.NONE;
        }
        String path = Registries.ITEM.getId(stack.getItem()).getPath();
        if (path.startsWith("netherite_")) return ArmorTier.NETHERITE;
        if (path.startsWith("diamond_")) return ArmorTier.DIAMOND;
        if (path.startsWith("iron_") || path.startsWith("chainmail_")) return ArmorTier.IRON;
        if (path.startsWith("golden_")) return ArmorTier.GOLD;
        if (path.startsWith("leather_")) return ArmorTier.LEATHER;
        return ArmorTier.NONE;
    }
}
