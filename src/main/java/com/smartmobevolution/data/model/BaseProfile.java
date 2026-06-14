package com.smartmobevolution.data.model;

/**
 * Coarse description of a player's base, fed by the base-structure observer. Used to gate
 * siege-style adaptations. Pure data, no Minecraft dependencies.
 */
public final class BaseProfile {

    /** Perimeter archetypes recognised by the structure scanner. */
    public enum PerimeterStyle {
        NONE, WALL, MOAT, TOWER, MIXED
    }

    private PerimeterStyle perimeterStyle = PerimeterStyle.NONE;
    private int entranceCount;
    private float lightingCoverage;
    private boolean heightAdvantageUsage;
    private boolean dormantBedPresence;

    public PerimeterStyle perimeterStyle() {
        return perimeterStyle;
    }

    public void setPerimeterStyle(PerimeterStyle perimeterStyle) {
        this.perimeterStyle = perimeterStyle;
    }

    public int entranceCount() {
        return entranceCount;
    }

    public void setEntranceCount(int entranceCount) {
        this.entranceCount = entranceCount;
    }

    public float lightingCoverage() {
        return lightingCoverage;
    }

    public void setLightingCoverage(float lightingCoverage) {
        this.lightingCoverage = Math.max(0.0f, Math.min(1.0f, lightingCoverage));
    }

    public boolean heightAdvantageUsage() {
        return heightAdvantageUsage;
    }

    public void setHeightAdvantageUsage(boolean heightAdvantageUsage) {
        this.heightAdvantageUsage = heightAdvantageUsage;
    }

    public boolean dormantBedPresence() {
        return dormantBedPresence;
    }

    public void setDormantBedPresence(boolean dormantBedPresence) {
        this.dormantBedPresence = dormantBedPresence;
    }

    public BaseProfile copy() {
        BaseProfile b = new BaseProfile();
        b.perimeterStyle = this.perimeterStyle;
        b.entranceCount = this.entranceCount;
        b.lightingCoverage = this.lightingCoverage;
        b.heightAdvantageUsage = this.heightAdvantageUsage;
        b.dormantBedPresence = this.dormantBedPresence;
        return b;
    }
}
