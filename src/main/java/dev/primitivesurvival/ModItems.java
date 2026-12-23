package dev.primitivesurvival;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumables;

public final class ModItems {
    public static final Item SMALL_BRANCH = add("small_branch", new Item.Properties().component(net.minecraft.core.component.DataComponents.COOKING_FUEL, fuel(50)));
    public static final Item BRANCH = add("branch", new Item.Properties().component(net.minecraft.core.component.DataComponents.COOKING_FUEL, fuel(100)));
    public static final Item THICK_BRANCH = add("thick_branch", new Item.Properties().stacksTo(16).component(net.minecraft.core.component.DataComponents.COOKING_FUEL, fuel(200)));
    public static final ResourceKey<net.minecraft.world.item.equipment.EquipmentAsset> BRACELET_ASSET =
        ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID, Identifier.parse("primitive_survival:gold_bracelet"));
    public static final Item GOLD_BRACELET = add("gold_bracelet", new Item.Properties().stacksTo(1)
        .component(net.minecraft.core.component.DataComponents.EQUIPPABLE,
            net.minecraft.world.item.equipment.Equippable.builder(net.minecraft.world.entity.EquipmentSlot.FEET)
                .setAsset(BRACELET_ASSET).setEquipSound(net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_GOLD).build()));
    public static final Item METAL_NAIL = add("metal_nail", new Item.Properties());
    public static final Item UNLIT_TORCH = add("unlit_torch",new Item.Properties().component(net.minecraft.core.component.DataComponents.COOKING_FUEL,fuel(100)));
    public static final Item PLANT_FIBER = add("plant_fiber", new Item.Properties());
    public static final Item SCENT_MASKING = Registry.register(BuiltInRegistries.ITEM,Identifier.parse("primitive_survival:scent_masking"),new ScentMaskingItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Identifier.parse("primitive_survival:scent_masking")))));
    public static final Item ROPE = add("rope", new Item.Properties());
    public static final Item BONE_FISHING_HOOK = add("bone_fishing_hook", new Item.Properties().durability(32));
    public static final Item BRONZE_FISHING_HOOK = add("bronze_fishing_hook", new Item.Properties().durability(64));
    public static final Item IRON_FISHING_HOOK = add("iron_fishing_hook", new Item.Properties().durability(96));
    public static final Item FISHING_FLOAT = add("fishing_float", new Item.Properties());
    public static final Item CHERT_PEBBLE = add("chert_pebble", CombatRules.weapon(2,2,false));
    public static final Item SHALE_PEBBLE = add("shale_pebble", CombatRules.weapon(2,2,false));
    public static final Item GRANITE_PEBBLE = stone("granite_pebble");
    public static final Item QUARTZITE_PEBBLE = stone("quartzite_pebble",48);
    public static final Item STONE_PEBBLE=stone("stone_pebble");
    public static final Item BASALT_PEBBLE=stone("basalt_pebble",40);
    public static final Item HORNFELS_PEBBLE=stone("hornfels_pebble",40);
    public static final Item LIMESTONE_PEBBLE=add("limestone_pebble",CombatRules.weapon(2,2,false));
    public static final Item SANDSTONE_PEBBLE=add("sandstone_pebble",CombatRules.weapon(2,2,false));
    public static final Item RED_SANDSTONE_PEBBLE=add("red_sandstone_pebble",CombatRules.weapon(2,2,false));
    public static final Item OBSIDIAN_PEBBLE=add("obsidian_pebble",CombatRules.weapon(3,2.6F,false));
    public static final Item CHERT_FLAKE = stone("chert_flake",16,CombatRules.weapon(3,3,false).component(net.minecraft.core.component.DataComponents.WEAPON,new net.minecraft.world.item.component.Weapon(1)));
    public static final Item QUARTZITE_FLAKE = flake("quartzite_flake",16,3,3);
    public static final Item HORNFELS_FLAKE = flake("hornfels_flake",16,3,3);
    public static final Item OBSIDIAN_FLAKE = flake("obsidian_flake",6,5,3.45F);
    /** Save compatibility only; all loaded wedges migrate to kindling. No recipe or tool function. */
    public static final Item WOODEN_WEDGE = add("wooden_wedge", new Item.Properties().durability(24));
    public static final Item STONE_KNIFE = add("stone_knife", CombatRules.weapon(CombatRules.STONE_KNIFE_DAMAGE,2.8F,true).durability(48));
    public static final Item STONE_AXE = add("stone_axe", new Item.Properties().axe(ToolMaterial.STONE, 6.0F, -3.2F).attributes(CombatRules.attributes(7,.8F)).component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new net.minecraft.world.item.component.AttackRange(0,3.5F,0,5.5F,0,1)).durability(96));
    public static final Item STONE_SPEAR = add("stone_spear",spear(false));
    public static final Item OBSIDIAN_KNIFE = add("obsidian_knife",CombatRules.weapon(CombatRules.OBSIDIAN_KNIFE_DAMAGE,2.8F*1.15F,true).durability(17));
    public static final Item OBSIDIAN_AXE = add("obsidian_axe",new Item.Properties().axe(ToolMaterial.STONE,8,.8F*1.15F-4).component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new net.minecraft.world.item.component.AttackRange(0,3.5F,0,5.5F,0,1)).durability(34));
    public static final Item OBSIDIAN_SPEAR = add("obsidian_spear",spear(true));
    public static final Item PRIMITIVE_SHIELD = shield();
    public static final Item NETHERITE_HAMMER = add("netherite_hammer",new Item.Properties().pickaxe(ToolMaterial.NETHERITE,3,-2.6F)
        .component(net.minecraft.core.component.DataComponents.WEAPON,new net.minecraft.world.item.component.Weapon(1))
        .component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new net.minecraft.world.item.component.AttackRange(0,3.5F,0,5.5F,0,1)));
    public static final Item NETHERITE_KNIFE = add("netherite_knife",new Item.Properties().sword(ToolMaterial.NETHERITE,CombatRules.IRON_KNIFE_BASE_DAMAGE,-1.2F)
        .component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new net.minecraft.world.item.component.AttackRange(0,3.5F,0,5.5F,0,1)));
    // Decode pre-0.31.21 saves only. VanillaReplacements refunds the original nugget.
    public static final Item RETIRED_NETHERITE_HOOK = add("netherite_fishing_hook",new Item.Properties().durability(128));
    static {
        for(String part : new String[]{"pickaxe_head","axe_head","shovel_head","knife_blade","spear_head","hammer_head"})
            add("netherite_"+part,new Item.Properties());
    }
    public static final Item IRON_HAMMER = add("iron_hammer", new Item.Properties().pickaxe(MiningRules.ironMaterial(),3,-2.6F).attributes(CombatRules.attributes(6,1.4F)).component(net.minecraft.core.component.DataComponents.WEAPON,new net.minecraft.world.item.component.Weapon(1)).component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new net.minecraft.world.item.component.AttackRange(0,3.5F,0,5.5F,0,1)).durability(MiningRules.ironDurability()));
    public static final Item ATLATL = add("atlatl",new Item.Properties().stacksTo(1));
    public static final Item IRON_PICKAXE_HEAD=add("iron_pickaxe_head",new Item.Properties());
    public static final Item IRON_AXE_HEAD=add("iron_axe_head",new Item.Properties());
    public static final Item IRON_SHOVEL_HEAD=add("iron_shovel_head",new Item.Properties());
    public static final Item IRON_KNIFE_BLADE=add("iron_knife_blade",new Item.Properties());
    public static final Item IRON_SPEAR_HEAD=add("iron_spear_head",new Item.Properties());
    public static final Item IRON_HAMMER_HEAD=add("iron_hammer_head",new Item.Properties());
    public static final Item SUNFLOWER_SEEDS = add("sunflower_seeds", new Item.Properties().food(new net.minecraft.world.food.FoodProperties(1, 0.2F, false)));
    public static final Item IRON_SAND = add("iron_sand", new Item.Properties());
    public static final Item HEMATITE_POWDER = add("hematite_powder",new Item.Properties());
    public static final Item PLACER_GOLD = add("placer_gold", new Item.Properties());
    public static final Item UNFIRED_SAND_SEPARATOR = add("unfired_sand_separator",new Item.Properties().stacksTo(16));
    public static final Item SAND_SEPARATOR = Registry.register(BuiltInRegistries.ITEM,Identifier.parse("primitive_survival:sand_separator"),new SandPanningItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Identifier.parse("primitive_survival:sand_separator"))).durability(64)));
    public static final Item BOW_DRILL = add("bow_drill", new Item.Properties().durability(3));
    public static final Item KINDLING = add("kindling", new Item.Properties().component(net.minecraft.core.component.DataComponents.COOKING_FUEL, fuel(50)));
    public static final Item EMBER = add("ember", new Item.Properties().durability(400).stacksTo(1));
    public static final Item STONE_HAMMER = Registry.register(BuiltInRegistries.ITEM,Identifier.parse("primitive_survival:stone_hammer"),new StoneHammerItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Identifier.parse("primitive_survival:stone_hammer"))).pickaxe(ToolMaterial.STONE,3,-2.7F).component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new net.minecraft.world.item.component.AttackRange(0,3.5F,0,5.5F,0,1)).durability(5)));
    public static final Item HEMATITE = add("hematite", new Item.Properties());
    public static final Item IRON_BLOOM = add("iron_bloom", new Item.Properties());
    public static final Item BELLOWS = add("bellows", new Item.Properties().durability(128));
    public static final Item CLAY_POT = add("clay_pot", new Item.Properties().stacksTo(16));
    public static final Item UNFIRED_LARGE_POT = add("unfired_large_pot",new Item.Properties().stacksTo(64));
    public static final Item FIRED_POT = add("fired_pot", new Item.Properties().stacksTo(16));
    public static final Item IRON_KNIFE = add("iron_knife", new Item.Properties().sword(ToolMaterial.IRON,CombatRules.IRON_KNIFE_BASE_DAMAGE,-1.2F).component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new net.minecraft.world.item.component.AttackRange(0,3.5F,0,5.5F,0,1)).durability(250));
    public static final Item VENISON = add("venison", new Item.Properties().food(new net.minecraft.world.food.FoodProperties(3,.3F,false)));
    public static final Item COOKED_VENISON = add("cooked_venison", new Item.Properties().food(new net.minecraft.world.food.FoodProperties(8,.8F,false)));
    public static final Item GAME_MEAT = add("game_meat", new Item.Properties().food(new net.minecraft.world.food.FoodProperties(3,.3F,false)));
    public static final Item COOKED_GAME_MEAT = add("cooked_game_meat", new Item.Properties().food(new net.minecraft.world.food.FoodProperties(7,.7F,false)));
    public static final Item SEAFOOD_MEAT = add("seafood_meat", new Item.Properties().food(new net.minecraft.world.food.FoodProperties(3,.3F,false)));
    public static final Item COOKED_SEAFOOD_MEAT = add("cooked_seafood_meat", new Item.Properties().food(new net.minecraft.world.food.FoodProperties(7,.7F,false)));
    public static final Item ANTLER = add("antler", new Item.Properties());
    public static final Item MOUFLON_HORN = add("mouflon_horn", new Item.Properties());
    public static final Item ANIMAL_FAT = add("animal_fat",new Item.Properties().component(net.minecraft.core.component.DataComponents.COOKING_FUEL,fuel(200)));
    public static final Item HORSEHAIR = add("horsehair",new Item.Properties());
    public static final Item RESIN = add("resin", new Item.Properties());
    public static final Item CLAY_BOWL = add("clay_bowl", new Item.Properties().stacksTo(16));
    public static final Item FIRED_BOWL = add("fired_bowl",new Item.Properties().stacksTo(16));
    public static final Item SUGAR_CANE_JUICE_BOWL = add("sugar_cane_juice_bowl", new Item.Properties().stacksTo(1)
        .food(new FoodProperties(1, 0.2F, true), Consumables.DEFAULT_DRINK)
        .usingConvertsTo(FIRED_BOWL));
    public static final Item POISON_BOWL = dev.primitivesurvival.combat.PoisonArrows.registerBowl();
    public static final Item IRON_PIECE = add("iron_piece", new Item.Properties());
    public static final Item FIRE_HARDENED_SPEAR = add("fire_hardened_spear", new Item.Properties().spear(ToolMaterial.WOOD,.65F,.75F,.7F,5F,14F,10F,5.1F,15F,4.6F).component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new net.minecraft.world.item.component.AttackRange(0,4.5F,0,6.5F,0,1)).durability(24)
        .attributes(net.minecraft.world.item.component.ItemAttributeModifiers.builder()
            .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,3,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
            .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED,new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_SPEED_ID,1.0F/.65F-4.0,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND).build()));

    private static Item.Properties spear(boolean obsidian) {
        float speed=obsidian?1.15F:1;
        return new Item.Properties().spear(ToolMaterial.STONE,.75F/speed,.82F,.7F,4.5F,13F,9F,5.1F,13.75F,4.6F)
            .component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new net.minecraft.world.item.component.AttackRange(0,4.5F,0,6.5F,0,1))
            .attributes(CombatRules.attributes((obsidian?CombatRules.OBSIDIAN_KNIFE_DAMAGE+2:CombatRules.STONE_KNIFE_DAMAGE+1),speed/.75F))
            .durability(obsidian?Math.round(ToolMaterial.STONE.durability()*.35F):ToolMaterial.STONE.durability());
    }
    private static Item shield() {
        var id=Identifier.parse("primitive_survival:primitive_shield");
        return Registry.register(BuiltInRegistries.ITEM,id,new net.minecraft.world.item.ShieldItem(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM,id)).durability(336)
            .delayedComponent(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS,lookup->new net.minecraft.world.item.component.BlocksAttacks(dev.primitivesurvival.combat.CombatBalance.BLOCK_DELAY,1,
                java.util.List.of(new net.minecraft.world.item.component.BlocksAttacks.DamageReduction(90,java.util.Optional.empty(),0,1)),
                new net.minecraft.world.item.component.BlocksAttacks.ItemDamageFunction(3,1,1),
                java.util.Optional.of(lookup.getOrThrow(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD)),
                java.util.Optional.of(net.minecraft.sounds.SoundEvents.SHIELD_BLOCK),java.util.Optional.of(net.minecraft.sounds.SoundEvents.SHIELD_BREAK)))));
    }
    private static Item flake(String name,int durability,float damage,float speed) {
        return stone(name,durability,CombatRules.weapon(damage,speed,false).component(net.minecraft.core.component.DataComponents.WEAPON,new net.minecraft.world.item.component.Weapon(1)));
    }
    private static Item stone(String name) {
        return stone(name,32);
    }
    private static Item stone(String name,int durability) {
        return stone(name,durability,CombatRules.weapon(3,1.8F,false));
    }
    private static Item stone(String name,int durability,Item.Properties properties) {
        var id = Identifier.parse("primitive_survival:" + name);
        return Registry.register(BuiltInRegistries.ITEM, id, new StoneItem(properties.setId(ResourceKey.create(Registries.ITEM, id)),durability));
    }

    private static Item add(String name, Item.Properties properties) {
        var id = Identifier.fromNamespaceAndPath(PrimitiveSurvival.MOD_ID, name);
        return Registry.register(BuiltInRegistries.ITEM, id, new Item(properties.setId(ResourceKey.create(Registries.ITEM, id))));
    }
    private static net.minecraft.world.item.component.CookingFuel fuel(int ticks) {
        return new net.minecraft.world.item.component.CookingFuel(
            new net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant(ticks),
            new net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat.Constant(1.0F));
    }
    public static void initialize() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,Identifier.parse("primitive_survival:items"),
            net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab.builder()
                .title(net.minecraft.network.chat.Component.translatable("primitive.creative_tab")).icon(()->new net.minecraft.world.item.ItemStack(STONE_HAMMER))
                .displayItems((parameters,output)->CreativeCatalog.entries().forEach(output::accept)).build());
        net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((tab,output)->{
            output.getDisplayStacks().removeIf(s->dev.primitivesurvival.world.VanillaReplacements.removed(s.getItem())||dev.primitivesurvival.difficulty.PrimitiveDifficulty.clientRealistic()&&dev.primitivesurvival.difficulty.EraContent.hidden(s));
            output.getSearchTabStacks().removeIf(s->dev.primitivesurvival.world.VanillaReplacements.removed(s.getItem())||dev.primitivesurvival.difficulty.PrimitiveDifficulty.clientRealistic()&&dev.primitivesurvival.difficulty.EraContent.hidden(s));
        });
        net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.modifyOutputEvent(net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES)
            .register(output->output.accept(STONE_HAMMER));
        dev.primitivesurvival.brewing.EdibleHerbs.initialize();
        // Appended initializer preserves all vanilla seagrass components, including placement.
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(ResourceKey.create(Registries.ITEM, Identifier.withDefaultNamespace("seagrass")), (components, context, key) -> {
            components.set(net.minecraft.core.component.DataComponents.FOOD, new net.minecraft.world.food.FoodProperties(1, 0.2F, false));
            components.set(net.minecraft.core.component.DataComponents.CONSUMABLE, net.minecraft.world.item.component.Consumables.DEFAULT_FOOD);
        });
    }
}
