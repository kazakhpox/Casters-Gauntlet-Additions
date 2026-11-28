package com.leclowndu93150.thaumaturge.content.wands;
import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
public record WandParts(WandCap cap, WandRod rod, boolean sceptre) {
    public int maxCentivis() { throw new AssertionError(); }
}
