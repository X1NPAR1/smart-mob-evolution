package com.smartmobevolution.util;

import net.minecraft.item.AxeItem;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.TridentItem;

/**
 * Maps a held {@link ItemStack} to a {@link WeaponCategory}. This is the one bridge between
 * Minecraft item types and the analytics model; it is called on the server thread only.
 */
public final class WeaponClassifier {

    private WeaponClassifier() {
    }

    public static WeaponCategory classify(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return WeaponCategory.FIST;
        }
        return switch (stack.getItem()) {
            case SwordItem ignored -> WeaponCategory.SWORD;
            case AxeItem ignored -> WeaponCategory.AXE;
            case BowItem ignored -> WeaponCategory.BOW;
            case CrossbowItem ignored -> WeaponCategory.CROSSBOW;
            case TridentItem ignored -> WeaponCategory.TRIDENT;
            default -> WeaponCategory.OTHER;
        };
    }
}
