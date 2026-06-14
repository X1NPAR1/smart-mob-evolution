package com.smartmobevolution.observer;

import com.smartmobevolution.util.WeaponCategory;

import java.util.UUID;

/**
 * An immutable record of something a player did, captured on the server thread and handed to
 * the analytics thread. Kept deliberately small and primitive-typed to minimise allocation
 * pressure and to carry no Minecraft references across the thread boundary (architecture
 * rule 18.2.6: the analytics thread never touches Minecraft objects).
 *
 * @param type    the kind of event
 * @param playerId the player the event concerns
 * @param weapon  weapon used (for {@link Type#PLAYER_HIT}; otherwise {@link WeaponCategory#OTHER})
 * @param flag    boolean payload whose meaning depends on {@code type} (e.g. crit, blocked)
 * @param value   numeric payload whose meaning depends on {@code type} (e.g. distance, seconds)
 */
public record ObservedEvent(Type type, UUID playerId, WeaponCategory weapon, boolean flag, float value) {

    public enum Type {
        PLAYER_HIT,
        SHIELD_BLOCK,
        RETREAT,
        COMBAT_KILL,
        SLEEP,
        /** Equipment snapshot: {@code weapon} = held weapon, {@code value} = {@link com.smartmobevolution.util.ArmorTier} ordinal. */
        EQUIPMENT,
        /** Base detection: {@code value} = {@link com.smartmobevolution.data.model.BaseProfile.PerimeterStyle} ordinal. */
        BASE
    }

    public static ObservedEvent playerHit(UUID player, WeaponCategory weapon, boolean critical) {
        return new ObservedEvent(Type.PLAYER_HIT, player, weapon, critical, 0.0f);
    }

    public static ObservedEvent shieldBlock(UUID player, boolean blocked) {
        return new ObservedEvent(Type.SHIELD_BLOCK, player, WeaponCategory.OTHER, blocked, 0.0f);
    }

    public static ObservedEvent kill(UUID player, float combatSeconds) {
        return new ObservedEvent(Type.COMBAT_KILL, player, WeaponCategory.OTHER, false, combatSeconds);
    }

    public static ObservedEvent retreat(UUID player, boolean retreated, float kiteDistance) {
        return new ObservedEvent(Type.RETREAT, player, WeaponCategory.OTHER, retreated, kiteDistance);
    }

    public static ObservedEvent sleep(UUID player) {
        return new ObservedEvent(Type.SLEEP, player, WeaponCategory.OTHER, true, 0.0f);
    }

    public static ObservedEvent equipment(UUID player, WeaponCategory heldWeapon, int armorTierOrdinal) {
        return new ObservedEvent(Type.EQUIPMENT, player, heldWeapon, false, armorTierOrdinal);
    }

    public static ObservedEvent base(UUID player, int perimeterStyleOrdinal) {
        return new ObservedEvent(Type.BASE, player, WeaponCategory.OTHER, false, perimeterStyleOrdinal);
    }
}
