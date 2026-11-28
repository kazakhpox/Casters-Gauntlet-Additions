package com.leclowndu93150.thaumaturge.api.wands;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
public final class WandCap {
    public static final ResourceKey<Registry<WandCap>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("thaumaturge", "wand_cap"));
    private WandCap() {}
}
