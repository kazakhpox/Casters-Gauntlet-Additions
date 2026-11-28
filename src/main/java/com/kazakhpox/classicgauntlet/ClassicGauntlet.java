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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.ComponentEnergyStorage;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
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
    public static final ResourceKey<CreativeModeTab> GAUNTLET_TAB = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath("casters_gauntlet", "casters_gauntlet"));

    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGE =
            COMPONENTS.registerComponentType("charge", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredRegister<WandRod> RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public static final Map<PowerSource, DeferredHolder<WandRod, WandRod>> RODS_BY_SOURCE = new EnumMap<>(PowerSource.class);
    public static final Map<PowerSource, DeferredItem<GauntletRodItem>> INLAYS = new EnumMap<>(PowerSource.class);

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
        modBus.addListener(this::registerCapabilities);
        modBus.addListener(this::buildTabs);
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

    private void buildTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(GAUNTLET_TAB)) {
            INLAYS.values().forEach(event::accept);
        }
    }
}
