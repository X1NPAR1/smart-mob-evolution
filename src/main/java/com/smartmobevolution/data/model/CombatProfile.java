package com.smartmobevolution.data.model;

import com.smartmobevolution.util.ArmorTier;
import com.smartmobevolution.util.WeaponCategory;

import java.util.Arrays;

/**
 * A player's combat fingerprint: how they fight, expressed as exponentially-smoothed
 * rates so the profile tracks recent behaviour without unbounded growth.
 *
 * <p>This class is plain data — it performs no Minecraft API calls and is safe to read
 * and mutate from the analytics thread. Mutation happens only on the analytics thread;
 * the server thread reads snapshots via {@link #copy()}.
 */
public final class CombatProfile {

    /** Smoothing factor for exponential moving averages (higher = more reactive). */
    private static final float EMA_ALPHA = 0.1f;

    private final float[] weaponDamageShares = new float[WeaponCategory.COUNT];
    private float shieldUsageRate;
    private float criticalHitRate;
    private float retreatFrequency;
    private float averageCombatDuration;
    private float kiteDistance;
    private ArmorTier armorTier = ArmorTier.NONE;

    public CombatProfile() {
        // SWORD is the implicit vanilla default until evidence says otherwise.
        weaponDamageShares[WeaponCategory.SWORD.ordinal()] = 1.0f;
    }

    /**
     * Records a single combat hit, shifting the weapon-share distribution toward the
     * observed weapon and updating the crit rate.
     */
    public void recordPlayerHit(WeaponCategory weapon, boolean critical) {
        for (int i = 0; i < weaponDamageShares.length; i++) {
            float target = (i == weapon.ordinal()) ? 1.0f : 0.0f;
            weaponDamageShares[i] += EMA_ALPHA * (target - weaponDamageShares[i]);
        }
        criticalHitRate += EMA_ALPHA * ((critical ? 1.0f : 0.0f) - criticalHitRate);
    }

    public void recordShieldBlock(boolean blocked) {
        shieldUsageRate += EMA_ALPHA * ((blocked ? 1.0f : 0.0f) - shieldUsageRate);
    }

    public void recordRetreat(boolean retreated) {
        retreatFrequency += EMA_ALPHA * ((retreated ? 1.0f : 0.0f) - retreatFrequency);
    }

    public void recordCombatDuration(float seconds) {
        averageCombatDuration += EMA_ALPHA * (seconds - averageCombatDuration);
    }

    public void recordKiteDistance(float blocks) {
        kiteDistance += EMA_ALPHA * (blocks - kiteDistance);
    }

    public float weaponShare(WeaponCategory weapon) {
        return weaponDamageShares[weapon.ordinal()];
    }

    /** Combined bow + crossbow damage share. */
    public float rangedShare() {
        return weaponShare(WeaponCategory.BOW) + weaponShare(WeaponCategory.CROSSBOW);
    }

    public float shieldUsageRate() {
        return shieldUsageRate;
    }

    public float criticalHitRate() {
        return criticalHitRate;
    }

    public float retreatFrequency() {
        return retreatFrequency;
    }

    public float averageCombatDuration() {
        return averageCombatDuration;
    }

    public float kiteDistance() {
        return kiteDistance;
    }

    public ArmorTier armorTier() {
        return armorTier;
    }

    public void setArmorTier(ArmorTier armorTier) {
        this.armorTier = armorTier;
    }

    /** Direct array access for codecs only — the returned array is the live backing store. */
    public float[] rawWeaponShares() {
        return weaponDamageShares;
    }

    public void setScalarState(float shieldUsageRate, float criticalHitRate, float retreatFrequency,
                               float averageCombatDuration, float kiteDistance) {
        this.shieldUsageRate = shieldUsageRate;
        this.criticalHitRate = criticalHitRate;
        this.retreatFrequency = retreatFrequency;
        this.averageCombatDuration = averageCombatDuration;
        this.kiteDistance = kiteDistance;
    }

    public CombatProfile copy() {
        CombatProfile c = new CombatProfile();
        System.arraycopy(this.weaponDamageShares, 0, c.weaponDamageShares, 0, weaponDamageShares.length);
        c.setScalarState(shieldUsageRate, criticalHitRate, retreatFrequency, averageCombatDuration, kiteDistance);
        c.armorTier = this.armorTier;
        return c;
    }

    @Override
    public String toString() {
        return "CombatProfile{weapons=" + Arrays.toString(weaponDamageShares)
                + ", shield=" + shieldUsageRate + ", crit=" + criticalHitRate
                + ", retreat=" + retreatFrequency + ", armor=" + armorTier + '}';
    }
}
