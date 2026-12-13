package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.equipment.FishingTackle;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.metallurgy.Minerals;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

public final class Prices2825GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    private static void price(GameTestHelper h,ItemStack stack,double expected){check(h,Math.abs(CampMarket.baseValue(stack)-expected)<1e-9,"Price "+BuiltInRegistries.ITEM.getKey(stack.getItem())+" expected="+expected+" actual="+CampMarket.baseValue(stack));}
    public static TribeNpc merchant(ServerLevel w,Vec3 at){var n=Tribes.TYPES.get("tribesman").create(w,EntitySpawnReason.COMMAND);n.configure(UUID.randomUUID(),"woodland",net.minecraft.core.BlockPos.containing(at),false);n.job("merchant");n.setNoAi(true);n.setPos(at);w.addFreshEntity(n);n.stock().clearContent();return n;}
    public static ItemStack infusion(Item type,String... herbs){var s=new ItemStack(type);s.set(ModComponents.HERBAL_DOSE,BrewingData.dose(List.of(herbs)));return s;}
    @GameTest public void allElevenPebblesBranchesAndBambooAreCheapButYewAndOtherMaterialsKeepTheirPrices(GameTestHelper h){
        int pebbles=0;for(var item:BuiltInRegistries.ITEM)if(BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("primitive_survival")&&BuiltInRegistries.ITEM.getKey(item).getPath().endsWith("_pebble")){price(h,new ItemStack(item),.005);pebbles++;}check(h,pebbles==11,"Every registered pebble is covered");for(var item:List.of(ModItems.SMALL_BRANCH,ModItems.BRANCH,ModItems.THICK_BRANCH,Items.BAMBOO))price(h,new ItemStack(item),.005);
        price(h,new ItemStack(dev.primitivesurvival.world.Yews.BRANCH),1);price(h,new ItemStack(Items.STONE),.05);price(h,new ItemStack(Items.OAK_PLANKS),.1);price(h,new ItemStack(Items.OAK_LOG),.1);price(h,new ItemStack(BrewingItems.GINSENG),.05);h.succeed();
    }
    @GameTest public void oresDrinksAndFiveObsidianImplementsUseTheRequestedReferenceValues(GameTestHelper h){
        price(h,new ItemStack(ModItems.PLACER_GOLD),CampMarket.baseValue(new ItemStack(Items.GOLD_NUGGET)));price(h,new ItemStack(ModItems.IRON_SAND),CampMarket.baseValue(new ItemStack(Items.IRON_NUGGET)));price(h,new ItemStack(Minerals.MERCURY_BOTTLE),2);price(h,new ItemStack(Minerals.WHETSTONE),1);price(h,new ItemStack(BrewingItems.BEER),2);price(h,new ItemStack(BrewingItems.MEAD),2);price(h,new ItemStack(BrewingItems.SPIRIT),3);
        price(h,new ItemStack(Items.QUARTZ),.5);
        price(h,new ItemStack(Items.LAPIS_LAZULI),.75);
        price(h,new ItemStack(Items.GOLD_NUGGET),1);
        price(h,new ItemStack(Items.GOLD_INGOT),9);
        for(String kind:List.of("knife","axe","spear","javelin")){var obsidian=BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("primitive_survival:obsidian_"+kind));var stone=BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("primitive_survival:stone_"+kind));price(h,new ItemStack(obsidian),CampMarket.baseValue(new ItemStack(stone))*1.5);}price(h,new ItemStack(ModItems.OBSIDIAN_FLAKE),.075);h.succeed();
    }
    @GameTest public void everyHerbalCombinationHasOneSpiritPlusItsDistinctKnownIngredientsAndKeepsNativeSaveData(GameTestHelper h){
        var all=List.of("chili","tea","coca","ginseng","willow","reishi");for(int mask=0;mask<64;mask++){var herbs=new ArrayList<String>();for(int i=0;i<6;i++)if((mask&(1<<i))!=0)herbs.add(all.get(i));for(var type:List.of(BrewingItems.STIMULANT,BrewingItems.RESTORATIVE,BrewingItems.ULTIMATE)){var s=infusion(type,herbs.toArray(String[]::new));double expected=3+herbs.size()*.05;price(h,s,expected);var saved=ItemStack.CODEC.encodeStart(h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),s).getOrThrow();var restored=ItemStack.CODEC.parse(h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),saved).getOrThrow();price(h,restored,expected);check(h,ItemStack.matches(s,restored),"Valuation never rewrites the original dose or item");}}
        var malformed=new ItemStack(BrewingItems.STIMULANT);malformed.set(ModComponents.HERBAL_DOSE,new HerbalDose(List.of("chili","chili","unknown"),List.of()));price(h,malformed,3.05);price(h,new ItemStack(BrewingItems.STIMULANT),3);h.succeed();
    }
    @GameTest public void onlyFinishedAlcoholInTheSharedPotGetsTheAlcoholPrice(GameTestHelper h){
        for(String stage:List.of("beer","mead",PotBrews.CANE_WINE))price(h,PotBrews.create(stage),2);for(String stage:List.of("water","mash","ferment_beer","ferment_mead","ferment_cane_wine","vinegar"))price(h,PotBrews.create(stage),.05);var pot=PotBrews.create("beer");var before=pot.copy();CampMarket.baseValue(pot);check(h,ItemStack.matches(before,pot),"A quote cannot advance fermentation, souring or change the pot");h.succeed();
    }
    @GameTest public void craftedArcheryAndFishingItemsUseRevisedPrices(GameTestHelper h) {
        var expected = Map.of("longbow",1.2,"horn_bow",4.5,"poison_arrow",.7,"bone_fishing_hook",.1,"fishing_float",.15);
        for (var entry : expected.entrySet()) {
            var id = net.minecraft.resources.Identifier.parse("primitive_survival:" + entry.getKey());
            price(h, new ItemStack(BuiltInRegistries.ITEM.getValue(id)), entry.getValue());
        }
        price(h, new ItemStack(Items.BOW), .5);
        h.succeed();
    }
    @GameTest public void bulkDecorationsAndEmbersAddZeroToBothSidesOfTrade(GameTestHelper h) {
        var player = Molar2812GameTests.player(h);
        var merchant = merchant(h.getLevel(), player.position().add(0, 0, 1));
        var give = new SimpleContainer(2);
        var take = new SimpleContainer(new ItemStack(Minerals.GOLD_COIN));
        for (var item : List.of(Items.PINK_PETALS, Items.WILDFLOWERS, Items.DANDELION, Items.POPPY, Items.AZURE_BLUET,
                Items.OXEYE_DAISY, Items.CORNFLOWER, Items.LILAC, Items.ROSE_BUSH, Items.PEONY,
                Items.MOSS_CARPET, Items.LEAF_LITTER, ModItems.EMBER)) {
            var stack = new ItemStack(item, item.getDefaultMaxStackSize());
            price(h, stack, 0);
            check(h, CampMarket.value(merchant, stack, true, player) == 0
                && CampMarket.value(merchant, stack, false, player) == 0, "A stack adds no bid or ask value");
            give.setItem(0, stack);
            check(h, CampMarket.judgement(merchant, give, take, player) == 2, "Zero-value goods cannot buy a coin");
        }
        price(h, new ItemStack(Items.CACTUS_FLOWER), .05);
        price(h, new ItemStack(ModItems.PLANT_FIBER), .05);
        merchant.discard();
        h.succeed();
    }
    @GameTest public void craftedAndSavedFishingRodsAreValuedWithBothAttachmentsAndWear(GameTestHelper h) {
        var player = Molar2812GameTests.player(h);
        var merchant = merchant(h.getLevel(), player.position().add(0, 0, 1));
        player.setAttached(MolarReputation.TYPE, 128L);
        var recipe = RecipeCatalog.bookRow("primitive_survival:fishing_rod", "primitive_survival:fishing_rod");
        var grid = new SimpleContainer(9);
        grid.setItem(6, new ItemStack(ModItems.THICK_BRANCH));
        grid.setItem(4, new ItemStack(ModItems.ROPE));
        var rods = Map.of(ModItems.BONE_FISHING_HOOK, .205, ModItems.BRONZE_FISHING_HOOK, .105 + 4D/9,
            ModItems.IRON_FISHING_HOOK, .155 + 4D/9);
        var nbt = h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        for (var entry : rods.entrySet()) {
            grid.setItem(8, new ItemStack(entry.getKey()));
            var rod = RecipeCatalog.output(recipe, grid);
            price(h, rod, entry.getValue());
            for (int tackle = 0; tackle <= (FishingTackle.FLOAT | FishingTackle.SINKER); tackle++) {
                var equipped = rod.copy();
                if (tackle != 0) equipped.set(ModComponents.FISHING_TACKLE, tackle);
                equipped.setDamageValue(equipped.getMaxDamage() / 2);
                var saved = ItemStack.CODEC.encodeStart(nbt, equipped).getOrThrow();
                var restored = ItemStack.CODEC.parse(nbt, saved).getOrThrow();
                double expected = entry.getValue();
                if (FishingTackle.has(tackle, FishingTackle.FLOAT)) expected += .15;
                if (FishingTackle.has(tackle, FishingTackle.SINKER)) expected += 2D/9;
                price(h, restored, expected);
                check(h, Math.abs(CampMarket.value(merchant, restored, false, player) - expected / 2) < 1e-9
                    && Math.abs(CampMarket.value(merchant, restored, true, player) - expected / 2) < 1e-9,
                    "Both trade directions apply half wear to the saved rod and its attachments");
            }
        }
        price(h, new ItemStack(Items.FISHING_ROD), .105 + 4D/9);
        var customRod = new ItemStack(Items.FISHING_ROD);
        customRod.set(net.minecraft.core.component.DataComponents.MAX_DAMAGE, 120);
        price(h, customRod, .05);
        merchant.discard();
        h.succeed();
    }
    @GameTest public void bothCampSupplyPathsStockRealEmmer(GameTestHelper h) {
        int categorizedWithEmmer = 0;
        int legacyWithEmmer = 0;
        for (long seed = 0; seed < 24; seed++) {
            var categorized = new SimpleContainer(27);
            var legacy = new SimpleContainer(27);
            categorized.setItem(0, new ItemStack(Items.DIAMOND));
            legacy.setItem(0, new ItemStack(Items.DIAMOND));
            CampSupplies.fill(categorized, seed, "woodland", Items.OAK_LOG, "materials");
            CampSupplies.fill(legacy, seed, "woodland", Items.OAK_LOG);
            check(h, categorized.getItem(0).is(Items.DIAMOND) && legacy.getItem(0).is(Items.DIAMOND),
                "Both paths preserve preexisting stock");
            if (categorized.countItem(BrewingItems.EMMER) > 0) categorizedWithEmmer++;
            if (legacy.countItem(BrewingItems.EMMER) > 0) legacyWithEmmer++;
        }
        check(h, categorizedWithEmmer > 0 && legacyWithEmmer > 0, "Both supply pools produce the registered emmer grain");
        h.succeed();
    }
    @GameTest public void twoHundredPebblesBuyOneGoldAndOneHerbAddsExactlyItsCurrentPriceWithoutChangingMarkup(GameTestHelper h){
        var p=Molar2812GameTests.player(h);var n=merchant(h.getLevel(),p.position().add(0,0,1));p.setAttached(MolarReputation.TYPE,128L);var give=new SimpleContainer(10);var take=new SimpleContainer(10);give.setItem(0,new ItemStack(ModItems.CHERT_PEBBLE,20));take.setItem(0,new ItemStack(Minerals.GOLD_COIN));check(h,CampMarket.judgement(n,give,take,p)==2,"Twenty cheap pebbles no longer buy a gold coin");give.setItem(0,new ItemStack(ModItems.CHERT_PEBBLE,64));give.setItem(1,new ItemStack(ModItems.CHERT_PEBBLE,64));give.setItem(2,new ItemStack(ModItems.CHERT_PEBBLE,64));give.setItem(3,new ItemStack(ModItems.CHERT_PEBBLE,8));check(h,CampMarket.judgement(n,give,take,p)==1,"Exact200x0.005 is one gold, without integer rounding");
        var drink=infusion(BrewingItems.STIMULANT,"chili");give.clearContent();take.setItem(0,drink);give.setItem(0,new ItemStack(Minerals.GOLD_COIN,3));check(h,CampMarket.judgement(n,give,take,p)==8,"Spirit price alone cannot buy the additional herb");give.setItem(1,new ItemStack(ModItems.SMALL_BRANCH,10));check(h,CampMarket.judgement(n,give,take,p)==1,"Three gold and ten tiny branches equal3.05");p.setAttached(MolarReputation.TYPE,0L);check(h,CampMarket.value(n,drink,true,p)>3.05&&CampMarket.value(n,drink,false,p)<3.05,"Original reputation and merchant buy/sell factors remain");n.discard();h.succeed();
    }
}
