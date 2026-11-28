package com.kazakhpox.classicgauntlet;

import com.bocha.castersgauntlet.item.GauntletRodItem;
import com.kazakhpox.classicgauntlet.compat.BotaniaCompat;
import com.kazakhpox.classicgauntlet.compat.CreateCompat;
import com.leclowndu93150.thaumaturge.api.wands.IWandRodOnUpdate;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.ComponentEnergyStorage;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

@Mod(ClassicGauntlet.MODID)
public final class ClassicGauntlet {
    public static final String MODID = "classic_gauntlet";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final ResourceLocation GAUNTLET_ID =
            ResourceLocation.fromNamespaceAndPath("casters_gauntlet", "casters_gauntlet_basic");

    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGE =
            COMPONENTS.registerComponentType("charge", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredRegister<WandRod> RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public static final Map<PowerSource, DeferredHolder<WandRod, WandRod>> RODS_BY_SOURCE = new EnumMap<>(PowerSource.class);
    public static final Map<PowerSource, DeferredItem<GauntletRodItem>> INLAYS = new EnumMap<>(PowerSource.class);

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("classic_gauntlet", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.classic_gauntlet"))
                    .icon(() -> gauntletStack(PowerSource.MANA, "gold", false))
                    .displayItems((params, out) -> {
                        for (PowerSource source : PowerSource.values()) {
                            out.accept(INLAYS.get(source).get());
                        }
                        for (String cap : new String[] {"gold", "thaumium", "void"}) {
                            for (PowerSource source : PowerSource.values()) {
                                ItemStack stack = gauntletStack(source, cap, true);
                                if (!stack.isEmpty()) {
                                    out.accept(stack);
                                }
                            }
                        }
                    })
                    .build());

    /** A gauntlet built from the given Caster's Gauntlet cap and our powered inlay. */
    @SuppressWarnings("unchecked")
    public static ItemStack gauntletStack(PowerSource source, String capPath, boolean charged) {
        try {
            Registry<WandCap> caps = (Registry<WandCap>) BuiltInRegistries.REGISTRY.get(WandCap.REGISTRY_KEY.location());
            WandCap cap = caps == null ? null : caps.get(ResourceLocation.fromNamespaceAndPath("casters_gauntlet", capPath));
            if (cap == null || gauntletItem() == Items.AIR) {
                return new ItemStack(INLAYS.get(source).get());
            }
            ItemStack stack = ItemWand.create(gauntletItem(), cap, RODS_BY_SOURCE.get(source).get(), false);
            if (charged) {
                GauntletCharge.set(stack, source.bufferSize());
            }
            return stack;
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Could not build {} gauntlet", source.id, e);
            return new ItemStack(INLAYS.get(source).get());
        }
    }

    static {
        rod(PowerSource.FLUX, "quartz", null);
        rod(PowerSource.PNEUMATIC, "reed", (wand, player) -> {
            if (ModList.get().isLoaded("create")) {
                CreateCompat.refill(wand, player);
            }
        });
        rod(PowerSource.MANA, "silverwood", (wand, player) -> {
            if (ModList.get().isLoaded("botania")) {
                BotaniaCompat.refill(wand, player);
            }
        });
    }

    private static void rod(PowerSource source, String texture, IWandRodOnUpdate onUpdate) {
        DeferredHolder<WandRod, WandRod> rod = RODS.register(source.id, () -> new WandRod(
                source.capacityVis,
                9,
                ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/models/wand_rod_" + texture + ".png"),
                onUpdate,
                true,
                false,
                false,
                null,
                new ResourceVisStorage(source)));
        RODS_BY_SOURCE.put(source, rod);
        INLAYS.put(source, ITEMS.registerItem(
                "magic_circuit_inlay_" + source.id, props -> new GauntletRodItem(props, rod), new Item.Properties()));
    }

    private static Item gauntlet;

    public static Item gauntletItem() {
        if (gauntlet == null || gauntlet == Items.AIR) {
            gauntlet = BuiltInRegistries.ITEM.get(GAUNTLET_ID);
        }
        return gauntlet;
    }

    public ClassicGauntlet(IEventBus modBus) {
        COMPONENTS.register(modBus);
        RODS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
        modBus.addListener(this::registerCapabilities);
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            com.kazakhpox.classicgauntlet.client.wrench.GauntletWrench.init(modBus);
        }
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        Item item = gauntletItem();
        if (item == Items.AIR) {
            LOGGER.error("Caster's Gauntlet item {} not found; powered gauntlets disabled", GAUNTLET_ID);
            return;
        }
        PowerSource flux = PowerSource.FLUX;
        event.registerItem(
                Capabilities.EnergyStorage.ITEM,
                (stack, ctx) -> GauntletCharge.sourceOf(stack) == flux
                        ? new ComponentEnergyStorage(stack, CHARGE.get(), flux.bufferSize(), flux.bufferSize() / 50, 0)
                        : null,
                item);
        if (ModList.get().isLoaded("botania")) {
            try {
                BotaniaCompat.registerCapability(event, item);
            } catch (LinkageError e) {
                LOGGER.error("Incompatible Botania API, mana pool charging disabled", e);
            }
        }
    }

}
