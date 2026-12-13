package dev.primitivesurvival;

import dev.primitivesurvival.storage.MaterialPouchMenu;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
    public static final MenuType<dev.primitivesurvival.painting.PaintBoxes.Menu> PAINT_BOX=Registry.register(BuiltInRegistries.MENU,Identifier.parse("primitive_survival:paint_box"),new MenuType<>(dev.primitivesurvival.painting.PaintBoxes.Menu::new,FeatureFlags.VANILLA_SET));
    public static final MenuType<dev.primitivesurvival.tribes.MercenaryMenu> MERCENARY=Registry.register(BuiltInRegistries.MENU,Identifier.parse("primitive_survival:mercenary"),new MenuType<>(dev.primitivesurvival.tribes.MercenaryMenu::new,FeatureFlags.VANILLA_SET));
    public static final MenuType<dev.primitivesurvival.carcass.CorpseInventoryMenu> CORPSE_INVENTORY=Registry.register(BuiltInRegistries.MENU,Identifier.parse("primitive_survival:corpse_inventory"),new MenuType<>(dev.primitivesurvival.carcass.CorpseInventoryMenu::new,FeatureFlags.VANILLA_SET));
    public static final MenuType<dev.primitivesurvival.tribes.TradeMenu> TRIBE_TRADE=Registry.register(BuiltInRegistries.MENU,Identifier.parse("primitive_survival:tribe_trade"),new MenuType<>(dev.primitivesurvival.tribes.TradeMenu::new,FeatureFlags.VANILLA_SET));
    public static final MenuType<dev.primitivesurvival.brewing.CopperStillMenu> COPPER_STILL=Registry.register(BuiltInRegistries.MENU,Identifier.parse("primitive_survival:copper_still"),new MenuType<>(dev.primitivesurvival.brewing.CopperStillMenu::new,FeatureFlags.VANILLA_SET));
    public static final MenuType<dev.primitivesurvival.brewing.BrewingMenu> BREWING=Registry.register(BuiltInRegistries.MENU,Identifier.parse("primitive_survival:brewing"),
        new MenuType<>(dev.primitivesurvival.brewing.BrewingMenu::new,FeatureFlags.VANILLA_SET));
    public static final MenuType<dev.primitivesurvival.metallurgy.DistillerMenu> DISTILLER=Registry.register(BuiltInRegistries.MENU,Identifier.parse("primitive_survival:distiller"),
        new MenuType<>(dev.primitivesurvival.metallurgy.DistillerMenu::new,FeatureFlags.VANILLA_SET));
    public static final MenuType<dev.primitivesurvival.carcass.CarcassMenu> CARCASS=Registry.register(BuiltInRegistries.MENU,Identifier.parse("primitive_survival:carcass"),
        new MenuType<>(dev.primitivesurvival.carcass.CarcassMenu::new,FeatureFlags.VANILLA_SET));
    public static final MenuType<dev.primitivesurvival.metallurgy.FacilityMenu> FACILITY = Registry.register(BuiltInRegistries.MENU, Identifier.parse("primitive_survival:facility"),
        new MenuType<>(dev.primitivesurvival.metallurgy.FacilityMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<dev.primitivesurvival.furnace.PrimitiveFurnaceMenu> FURNACE = Registry.register(BuiltInRegistries.MENU, Identifier.parse("primitive_survival:furnace"),
        new MenuType<>(dev.primitivesurvival.furnace.PrimitiveFurnaceMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<MaterialPouchMenu> POUCH = Registry.register(BuiltInRegistries.MENU, Identifier.parse("primitive_survival:pouch"),
        new MenuType<>(MaterialPouchMenu::new, FeatureFlags.VANILLA_SET));
    public static void initialize() {}
}
