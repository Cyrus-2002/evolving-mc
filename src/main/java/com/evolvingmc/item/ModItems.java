package com.evolvingmc.item;

import com.evolvingmc.EvolvingMC;
import com.evolvingmc.block.ModBlocks;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EvolvingMC.MODID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, EvolvingMC.MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EvolvingMC.MODID);

    public static final DeferredItem<Item> MUTATION_TISSUE = ITEMS.registerSimpleItem(
            "mutation_tissue", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> RAID_CORE = ITEMS.register("raid_core",
            () -> new RaidCoreItem(new Item.Properties().rarity(Rarity.RARE).fireResistant()));

    public static final DeferredItem<HunterBladeItem> HUNTER_BLADE = ITEMS.register("hunter_blade",
            () -> new HunterBladeItem(Tiers.NETHERITE, new Item.Properties().rarity(Rarity.RARE)
                    .fireResistant().attributes(HunterBladeItem.createAttributes())));
    public static final DeferredItem<QuakeHammerItem> QUAKE_HAMMER = ITEMS.register("quake_hammer",
            () -> new QuakeHammerItem(Tiers.NETHERITE, new Item.Properties().rarity(Rarity.RARE)
                    .fireResistant().attributes(QuakeHammerItem.createAttributes())));
    public static final DeferredItem<SuppressionArrowItem> SUPPRESSION_ARROW = ITEMS.register(
            "suppression_arrow", () -> new SuppressionArrowItem(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<HunterIntelItem> HUNTER_INTEL = ITEMS.register("hunter_intel",
            () -> new HunterIntelItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ADAPTIVE_MATERIAL = ARMOR_MATERIALS.register(
            "adaptive", () -> new ArmorMaterial(
                    Map.of(ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 8,
                            ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.BOOTS, 3),
                    18, SoundEvents.ARMOR_EQUIP_DIAMOND,
                    () -> Ingredient.of(MUTATION_TISSUE.get()),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(
                            EvolvingMC.MODID, "adaptive"))), 2.0F, 0.1F));

    public static final DeferredItem<ArmorItem> ADAPTIVE_HELMET = armor("adaptive_helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<ArmorItem> ADAPTIVE_CHESTPLATE = armor("adaptive_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> ADAPTIVE_LEGGINGS = armor("adaptive_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> ADAPTIVE_BOOTS = armor("adaptive_boots", ArmorItem.Type.BOOTS);

    public static final DeferredItem<net.minecraft.world.item.BlockItem> CREEPING_FLESH_ITEM = ITEMS.registerSimpleBlockItem(
            "creeping_flesh", ModBlocks.CREEPING_FLESH);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> COCOON_ITEM = ITEMS.registerSimpleBlockItem(
            "cocoon", ModBlocks.COCOON);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> WARD_ANCHOR_ITEM = ITEMS.registerSimpleBlockItem(
            "ward_anchor", ModBlocks.WARD_ANCHOR);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_TABS.register(
            "evolvingmc", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.evolvingmc"))
                    .icon(() -> RAID_CORE.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(MUTATION_TISSUE.get());
                        output.accept(RAID_CORE.get());
                        output.accept(HUNTER_BLADE.get());
                        output.accept(QUAKE_HAMMER.get());
                        output.accept(SUPPRESSION_ARROW.get());
                        output.accept(HUNTER_INTEL.get());
                        output.accept(ADAPTIVE_HELMET.get());
                        output.accept(ADAPTIVE_CHESTPLATE.get());
                        output.accept(ADAPTIVE_LEGGINGS.get());
                        output.accept(ADAPTIVE_BOOTS.get());
                        output.accept(CREEPING_FLESH_ITEM.get());
                        output.accept(COCOON_ITEM.get());
                        output.accept(WARD_ANCHOR_ITEM.get());
                    }).build());

    private static DeferredItem<ArmorItem> armor(String name, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new ArmorItem(ADAPTIVE_MATERIAL, type,
                new Item.Properties().durability(type.getDurability(33)).rarity(Rarity.RARE)));
    }

    private ModItems() {
    }
}
