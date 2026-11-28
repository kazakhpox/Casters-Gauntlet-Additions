package com.kazakhpox.classicgauntlet;

/**
 * The alternative resource a powered gauntlet runs on. Following Congrega Mystica's alternate
 * resource casters, the resource pays the vis cost directly: every primal pool of the gauntlet
 * reads as "how much vis the stored resource can still pay for".
 */
public enum PowerSource {
    /** Forge Energy / Redstone Flux. Charged in any FE charger. */
    FLUX("flux", 1000, 100, 0xFF9C3B2E, "FE"),
    /** Create compressed air. Refilled from a worn backtank. */
    PNEUMATIC("pneumatic", 2, 60, 0xFFB98A42, "air"),
    /** Botania mana. Charged on a mana pool, refilled from mana tablets / rings. */
    MANA("mana", 100, 100, 0xFF3F7CC4, "mana");

    public final String id;
    /** Resource units consumed per one whole vis. */
    public final int unitsPerVis;
    /** Vis shown per primal pool when the buffer is full. */
    public final int capacityVis;
    /** Default leather tint of a gauntlet built around this inlay. */
    public final int defaultColor;
    public final String unitKey;

    PowerSource(String id, int unitsPerVis, int capacityVis, int defaultColor, String unitKey) {
        this.id = id;
        this.unitsPerVis = unitsPerVis;
        this.capacityVis = capacityVis;
        this.defaultColor = defaultColor;
        this.unitKey = unitKey;
    }

    public int bufferSize() {
        return unitsPerVis * capacityVis;
    }
}
