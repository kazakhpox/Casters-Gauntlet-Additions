package com.kazakhpox.classicgauntlet.client;

import com.kazakhpox.classicgauntlet.ClassicGauntlet;
import com.kazakhpox.classicgauntlet.GauntletCharge;
import com.kazakhpox.classicgauntlet.PowerSource;
import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Client side: Thaumcraft 6 style colouring (dark burgundy leather by default, or a colour matching
 * the powered inlay) and the charge tooltip of powered gauntlets.
 */
public final class ClassicGauntletClient {
    /** Thaumcraft 6 caster's gauntlet leather. */
    public static final int CLASSIC_LEATHER = 0xFF6E3A4A;
    private static final int DEFAULT_METAL = 0xFFDCDCDC;
    /** Fitting tints sampled from the matching ingot textures (vanilla / Thaumaturge). */
    private static final Map<String, Integer> METAL_COLORS = Map.of(
            "iron", 0xFFDCDCDC,
            "copper", 0xFFE77C56,
            "silver", 0xFFB4CCE2,
            "gold", 0xFFFFD23C,
            "thaumium", 0xFF8C7CC4,
            "void", 0xFF4A2A70);

    private ClassicGauntletClient() {}

    @EventBusSubscriber(modid = ClassicGauntlet.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        // LOWEST so this runs after Caster's Gauntlet's own handler and replaces it.
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void colors(RegisterColorHandlersEvent.Item event) {
            Item gauntlet = ClassicGauntlet.gauntletItem();
            if (gauntlet != Items.AIR) {
                event.register(ClassicGauntletClient::tint, gauntlet);
            }
        }
    }

    @EventBusSubscriber(modid = ClassicGauntlet.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.GAME)
    public static final class GameEvents {
        @SubscribeEvent
        public static void tooltip(ItemTooltipEvent event) {
            ItemStack stack = event.getItemStack();
            PowerSource source = GauntletCharge.sourceOf(stack);
            if (source == null) {
                return;
            }
            event.getToolTip().add(1, Component.translatable(
                            "tooltip.classic_gauntlet.charge",
                            String.format("%,d", GauntletCharge.get(stack)),
                            String.format("%,d", source.bufferSize()),
                            Component.translatable("tooltip.classic_gauntlet.unit." + source.unitKey))
                    .withStyle(ChatFormatting.GOLD));
            event.getToolTip().add(2, Component.translatable("tooltip.classic_gauntlet.hint." + source.id)
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
    }

    private static int tint(ItemStack stack, int layer) {
        if (layer == 0) {
            PowerSource source = GauntletCharge.sourceOf(stack);
            int fallback = source != null ? source.defaultColor : CLASSIC_LEATHER;
            return 0xFF000000 | DyedItemColor.getOrDefault(stack, fallback);
        }
        if (layer == 1 || layer == 2) {
            return metalColor(stack);
        }
        return -1;
    }

    @SuppressWarnings("unchecked")
    private static int metalColor(ItemStack stack) {
        try {
            WandCap cap = WandVisHelper.getParts(stack).cap();
            Registry<WandCap> caps =
                    (Registry<WandCap>) BuiltInRegistries.REGISTRY.get(WandCap.REGISTRY_KEY.location());
            ResourceLocation id = caps == null ? null : caps.getKey(cap);
            return id == null ? DEFAULT_METAL : METAL_COLORS.getOrDefault(id.getPath(), DEFAULT_METAL);
        } catch (RuntimeException e) {
            return DEFAULT_METAL;
        }
    }
}
