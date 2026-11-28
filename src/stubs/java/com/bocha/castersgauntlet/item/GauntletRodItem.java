package com.bocha.castersgauntlet.item;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
public class GauntletRodItem extends Item {
    public GauntletRodItem(Item.Properties props, Supplier<WandRod> rod) { super(props); }
    public WandRod rod() { throw new AssertionError(); }
}
