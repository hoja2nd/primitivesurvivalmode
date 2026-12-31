package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.equipment.FishingTackle;
import dev.primitivesurvival.dimensions.PiglinMarket;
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
    @GameTest public void pebblesBranchesAndWoodUseNewUnitPrices(GameTestHelper h){
        int pebbles=0;for(var item:BuiltInRegistries.ITEM)if(BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("primitive_survival")&&BuiltInRegistries.ITEM.getKey(item).getPath().endsWith("_pebble")){price(h,new ItemStack(item),.002);pebbles++;}check(h,pebbles==11,"Every registered pebble is covered");for(var item:List.of(ModItems.SMALL_BRANCH,ModItems.BRANCH,ModItems.THICK_BRANCH,Items.BAMBOO))price(h,new ItemStack(item),.002);
        price(h,new ItemStack(dev.primitivesurvival.world.Yews.BRANCH),1);price(h,new ItemStack(Items.STONE),.01);price(h,new ItemStack(Items.OAK_PLANKS),.01);price(h,new ItemStack(Items.OAK_LOG),.04);price(h,new ItemStack(BrewingItems.GINSENG),.01);h.succeed();
    }
    @GameTest public void oresDrinksAndFiveObsidianImplementsUseTheRequestedReferenceValues(GameTestHelper h){
        price(h,new ItemStack(ModItems.PLACER_GOLD),CampMarket.baseValue(new ItemStack(Items.GOLD_NUGGET)));price(h,new ItemStack(ModItems.IRON_SAND),CampMarket.baseValue(new ItemStack(Items.IRON_NUGGET)));price(h,new ItemStack(Minerals.MERCURY_BOTTLE),23D/750);price(h,new ItemStack(Minerals.WHETSTONE),.15);price(h,new ItemStack(BrewingItems.BEER),.8);price(h,new ItemStack(BrewingItems.MEAD),.8);price(h,new ItemStack(BrewingItems.SPIRIT),.12);
        price(h,new ItemStack(Items.QUARTZ),.5);
        price(h,new ItemStack(Items.LAPIS_LAZULI),.75);
        price(h,new ItemStack(Items.GOLD_NUGGET),1);
        price(h,new ItemStack(Items.GOLD_INGOT),9);
        for(String kind:List.of("knife","axe","spear","javelin")){var obsidian=BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("primitive_survival:obsidian_"+kind));var stone=BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("primitive_survival:stone_"+kind));price(h,new ItemStack(obsidian),CampMarket.baseValue(new ItemStack(stone)));}price(h,new ItemStack(ModItems.OBSIDIAN_FLAKE),.001);h.succeed();
    }
    @GameTest public void everyHerbalCombinationHasOneSpiritPlusItsDistinctKnownIngredientsAndKeepsNativeSaveData(GameTestHelper h){
        var all=List.of("chili","tea","coca","ginseng","willow","reishi","nether_wart");for(int mask=0;mask<128;mask++){var herbs=new ArrayList<String>();for(int i=0;i<7;i++)if((mask&(1<<i))!=0)herbs.add(all.get(i));for(var type:List.of(BrewingItems.STIMULANT,BrewingItems.RESTORATIVE,BrewingItems.ULTIMATE)){var s=infusion(type,herbs.toArray(String[]::new));double expected=.12+herbs.size()*.01;price(h,s,expected);var saved=ItemStack.CODEC.encodeStart(h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),s).getOrThrow();var restored=ItemStack.CODEC.parse(h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),saved).getOrThrow();price(h,restored,expected);check(h,ItemStack.matches(s,restored),"Valuation never rewrites the original dose or item");}}
        var malformed=new ItemStack(BrewingItems.STIMULANT);malformed.set(ModComponents.HERBAL_DOSE,new HerbalDose(List.of("chili","chili","unknown"),List.of()));price(h,malformed,.12+.01);price(h,new ItemStack(BrewingItems.STIMULANT),.12);h.succeed();
    }
    @GameTest public void onlyFinishedAlcoholInTheSharedPotGetsTheAlcoholPrice(GameTestHelper h){
        for(String stage:List.of("beer","mead",PotBrews.CANE_WINE))price(h,PotBrews.create(stage),.8);for(String stage:List.of("water","mash","ferment_beer","ferment_mead","ferment_cane_wine","vinegar"))price(h,PotBrews.create(stage),.05);var pot=PotBrews.create("beer");var before=pot.copy();CampMarket.baseValue(pot);check(h,ItemStack.matches(before,pot),"A quote cannot advance fermentation, souring or change the pot");h.succeed();
    }
    @GameTest public void craftedArcheryAndFishingItemsUseRevisedPrices(GameTestHelper h) {
        var expected = Map.of("longbow",1.03,"horn_bow",1.29,"poison_arrow",.09925,"bone_fishing_hook",.03,"fishing_float",.023);
        for (var entry : expected.entrySet()) {
            var id = net.minecraft.resources.Identifier.parse("primitive_survival:" + entry.getKey());
            price(h, new ItemStack(BuiltInRegistries.ITEM.getValue(id)), entry.getValue());
        }
        price(h, new ItemStack(Items.BOW), .15);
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
        price(h, new ItemStack(Items.CACTUS_FLOWER), .01);
        price(h, new ItemStack(ModItems.PLANT_FIBER), .01);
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
        var rods = Map.of(ModItems.BONE_FISHING_HOOK, .062, ModItems.BRONZE_FISHING_HOOK, .032 + .55/9,
            ModItems.IRON_FISHING_HOOK, .032 + 1.2/9);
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
                if (FishingTackle.has(tackle, FishingTackle.FLOAT)) expected += .023;
                if (FishingTackle.has(tackle, FishingTackle.SINKER)) expected += .5/9;
                price(h, restored, expected);
                check(h, Math.abs(CampMarket.value(merchant, restored, false, player) - expected / 2) < 1e-9
                    && Math.abs(CampMarket.value(merchant, restored, true, player) - expected / 2) < 1e-9,
                    "Both trade directions apply half wear to the saved rod and its attachments");
            }
        }
        price(h, new ItemStack(Items.FISHING_ROD), .032 + .55/9);
        var customRod = new ItemStack(Items.FISHING_ROD);
        customRod.set(net.minecraft.core.component.DataComponents.MAX_DAMAGE, 120);
        price(h, customRod, .01);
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
    @GameTest public void fiveHundredPebblesBuyOneGoldAndHerbsAddTheirActualCost(GameTestHelper h) {
        var p = Molar2812GameTests.player(h);
        var n = merchant(h.getLevel(),p.position().add(0,0,1));
        p.setAttached(MolarReputation.TYPE,128L);
        var give = new SimpleContainer(10);
        var take = new SimpleContainer(new ItemStack(Minerals.GOLD_COIN));
        for (int slot = 0; slot < 7; slot++) give.setItem(slot, new ItemStack(ModItems.CHERT_PEBBLE,64));
        give.setItem(7, new ItemStack(ModItems.CHERT_PEBBLE,51));
        check(h,CampMarket.judgement(n,give,take,p)==8,"499 pebbles are short of one coin");
        give.getItem(7).grow(1);
        check(h,CampMarket.judgement(n,give,take,p)==1,"500 pebbles buy one coin at full reputation");
        var drink = infusion(BrewingItems.STIMULANT,"chili");
        give.clearContent();
        take.setItem(0,drink);
        give.setItem(0,new ItemStack(BrewingItems.SPIRIT));
        check(h,CampMarket.judgement(n,give,take,p)==8,"Spirit alone cannot buy the contained herb");
        give.setItem(1,new ItemStack(ModItems.SMALL_BRANCH,5));
        check(h,CampMarket.judgement(n,give,take,p)==1,"Five branches cover one herb");
        p.setAttached(MolarReputation.TYPE,0L);
        double price = .12+.01;
        check(h,CampMarket.value(n,drink,true,p)>price && CampMarket.value(n,drink,false,p)<price,
            "Original reputation and merchant buy/sell factors remain");
        n.discard();
        h.succeed();
    }

    @GameTest public void oneCoinBuysLeatherAtAllFourMarkets(GameTestHelper h) {
        var p = Molar2812GameTests.player(h);
        var w = h.getLevel();
        var pos = p.position().add(1,0,0);
        p.setAttached(MolarReputation.TYPE,128L);
        p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.GOLDEN_HELMET));
        var pale = Tribes.TYPES.get("pale_tribesman").create(w,EntitySpawnReason.COMMAND);
        pale.configure(UUID.randomUUID(),"pale",net.minecraft.core.BlockPos.containing(pos),false);
        pale.setPos(pos);
        pale.setNoAi(true);
        w.addFreshEntity(pale);
        var pig = EntityTypes.PIGLIN.create(w,EntitySpawnReason.COMMAND);
        pig.setNoAi(true);
        pig.setPos(pos);
        w.addFreshEntity(pig);
        var wanderer = Trader2815GameTests.fixture(w,pos);
        for (var npc : List.of(merchant(w,pos),pale,(TradePartner)wanderer,(PiglinMarket.Partner)pig)) {
            var coin = new SimpleContainer(new ItemStack(Minerals.GOLD_COIN));
            var leather = new SimpleContainer(new ItemStack(Items.LEATHER));
            int units = npc instanceof TribeNpc ? 20
                : (int)Math.floor(20 / (1.05 + Math.floorMod(npc.entity().getUUID().hashCode(),13)/100D) + 1e-9);
            leather.getItem(0).setCount(units+1);
            check(h,CampMarket.judgement(npc,coin,leather,p)==8,"Extra leather exceeds the offer");
            leather.getItem(0).shrink(1);
            check(h,CampMarket.judgement(npc,coin,leather,p)==1,"One coin covers "+units+" leather");
            check(h,CampMarket.value(npc,new ItemStack(Items.LEATHER),false,p)<=.05
                && CampMarket.value(npc,new ItemStack(Items.LEATHER),true,p)>=.05,"No cross-market profit on leather");
            npc.entity().discard();
        }
        for (var item : PiglinMarket.candidates()) {
            var stack = new ItemStack(item);
            check(h,PiglinMarket.price(stack)==CampMarket.baseValue(stack),"Common piglin goods use shared rates: "+item);
        }
        check(h,PiglinMarket.price(new ItemStack(Items.IRON_INGOT))==0
            && PiglinMarket.price(new ItemStack(Items.NETHERITE_INGOT))==120
            && CampMarket.baseValue(new ItemStack(Items.NETHERITE_INGOT))==120,"Restricted items and shared netherite rates");
        h.succeed();
    }

    @GameTest public void netheritePricesFollowMetalAndRespectPiglinRestrictions(GameTestHelper h) {
        var expected = Map.ofEntries(
            Map.entry("minecraft:ancient_debris",21D),Map.entry("minecraft:netherite_scrap",21D),
            Map.entry("minecraft:netherite_ingot",120D),Map.entry("minecraft:netherite_block",1080D),
            Map.entry("primitive_survival:netherite_nugget",120D/9),Map.entry("primitive_survival:netherite_plate",30D),
            Map.entry("primitive_survival:netherite_knife",120D),Map.entry("primitive_survival:netherite_hammer",240D),
            Map.entry("minecraft:netherite_axe",360D),Map.entry("minecraft:netherite_pickaxe",360D),
            Map.entry("minecraft:netherite_shovel",240D),Map.entry("minecraft:netherite_spear",120D),
            Map.entry("primitive_survival:netherite_longsword",360D),Map.entry("primitive_survival:netherite_javelin",120D),
            Map.entry("minecraft:netherite_helmet",600D),Map.entry("minecraft:netherite_chestplate",960D),
            Map.entry("minecraft:netherite_leggings",480D),Map.entry("minecraft:obsidian",.01),
            Map.entry("primitive_survival:obsidian",.01));
        for (var entry : expected.entrySet()) {
            var stack = new ItemStack(RecipeCatalog.item(entry.getKey()));
            price(h,stack,entry.getValue());
            double piglin = PiglinMarket.price(stack);
            if (entry.getKey().startsWith("primitive_survival:netherite_") && !entry.getKey().endsWith("_plate")
                && !entry.getKey().endsWith("_nugget")) check(h,piglin==0,"No new piglin payments "+entry.getKey());
            else check(h,piglin==entry.getValue(),"Same rate "+entry.getKey());
            check(h,MetalEquipmentValue.value(stack)==0,"No new hiring supplement "+entry.getKey());
        }
        h.succeed();
    }

    @GameTest public void processingAndReturnsCannotMultiplyOrdinaryValue(GameTestHelper h) {
        double ingot = CampMarket.baseValue(new ItemStack(Items.IRON_INGOT));
        price(h,new ItemStack(Items.IRON_NUGGET),ingot/9);
        price(h,new ItemStack(ModItems.IRON_PIECE),ingot/9);
        price(h,new ItemStack(RecipeCatalog.item("primitive_survival:iron_plate")),ingot/2);
        price(h,new ItemStack(ModItems.IRON_KNIFE),1.2);
        price(h,new ItemStack(ModItems.IRON_HAMMER),2.4);
        price(h,new ItemStack(Items.IRON_AXE),3.6);
        price(h,new ItemStack(Items.IRON_PICKAXE),3.6);
        price(h,new ItemStack(RecipeCatalog.item("primitive_survival:iron_longsword")),3.6);
        price(h,new ItemStack(Items.HAY_BLOCK),9*CampMarket.baseValue(new ItemStack(ModItems.PLANT_FIBER)));
        price(h,new ItemStack(ModItems.CHERT_FLAKE),CampMarket.baseValue(new ItemStack(ModItems.CHERT_PEBBLE))/2);
        for (var drink : List.of("beer","mead",PotBrews.CANE_WINE)) {
            double inputs = CampMarket.baseValue(PotBrews.create(drink)) + 8*CampMarket.baseValue(new ItemStack(Items.GLASS_BOTTLE));
            double outputs = 8*CampMarket.baseValue(new ItemStack(BrewingItems.SPIRIT)) + CampMarket.baseValue(new ItemStack(ModItems.FIRED_POT));
            check(h,Math.abs(outputs-inputs-67D/1500)<1e-12,"Intentional distillation premium including the returned pot: "+drink);
        }
        var p = Molar2812GameTests.player(h);
        p.setAttached(MolarReputation.TYPE,128L);
        var n = merchant(h.getLevel(),p.position().add(0,0,1));
        price(h,new ItemStack(Items.ARROW),.093);
        price(h,new ItemStack(RecipeCatalog.item("primitive_survival:stone_arrow")),.093);
        price(h,new ItemStack(RecipeCatalog.item("primitive_survival:poison_arrow")),.09925);
        var bowl = new ItemStack(ModItems.POISON_BOWL);
        for (int damage=0;damage<8;damage++) {
            bowl.setDamageValue(damage);
            double before=CampMarket.value(n,bowl,true,p);
            bowl.setDamageValue(damage+1);
            double after=damage==7 ? CampMarket.baseValue(new ItemStack(ModItems.FIRED_BOWL))
                : CampMarket.value(n,bowl,true,p);
            check(h,Math.abs(before-after-.00625)<1e-12,"One dose and empty bowl value: "+damage);
            for (var arrow : List.of(Items.ARROW,RecipeCatalog.item("primitive_survival:stone_arrow")))
                check(h,Math.abs(after+CampMarket.baseValue(new ItemStack(RecipeCatalog.item("primitive_survival:poison_arrow")))
                    -before-CampMarket.baseValue(new ItemStack(arrow)))<1e-12,"Poison dose "+damage);
        }
        n.discard();
        h.succeed();
    }

    @GameTest public void generatedPricesMatchTheLiveRegistryAndRecipeCosts(GameTestHelper h) {
        var market = CampMarket.class.getResourceAsStream("/data/primitive_survival/settlements/values.json");
        var prices = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(market,
            java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        for (var entry : prices.entrySet()) {
            if (entry.getKey().startsWith("#")) continue;
            var item = RecipeCatalog.item(entry.getKey());
            price(h, new ItemStack(item), entry.getValue().getAsDouble());
        }
        int paths = 0;
        var excess = new ArrayList<String>();
        for (var entry : RecipeCatalog.all().entrySet()) {
            String id = entry.getKey();
            var row = entry.getValue();
            if (row.has("legacy") || row.has("operation") || row.has("herbs") || row.has("pot_stage")
                || id.endsWith(":counterfeit_gold_coin") || id.endsWith(":fishing_rod")) continue;
            var recipe = RecipeCatalog.resolve(id,row,true);
            double output = CampMarket.baseValue(new ItemStack(RecipeCatalog.item(recipe.result().item())))
                * recipe.result().count();
            for (var option : recipe.materialOptions()) {
                double inputs = 0;
                var reusable = dev.primitivesurvival.crafting.RecipeCatalysts.indices(row);
                for (int i = 0; i < option.size(); i++) {
                    if (reusable.contains(i)) continue;
                    var ingredient = option.get(i);
                    double cheapest = ingredient.items().stream().mapToDouble(key ->
                        CampMarket.baseValue(new ItemStack(RecipeCatalog.item(key)))).min().orElseThrow();
                    inputs += cheapest * ingredient.count();
                }
                if (row.has("distillation") && row.get("distillation").getAsString().equals("mercury"))
                    inputs += CampMarket.baseValue(new ItemStack(Items.GLASS_BOTTLE));
                if (id.endsWith("/boil_sugar_cane_juice")) output += CampMarket.baseValue(new ItemStack(ModItems.FIRED_BOWL));
                if (output > inputs + 1e-10) excess.add(id+" "+inputs+" -> "+output);
                paths++;
            }
        }
        System.out.println("TRADE_AUDIT items="+prices.size()+" paths="+paths+" excess="+excess);
        check(h,excess.isEmpty() && paths>300,"Every ordinary loaded recipe is capped by the cheapest inputs: "+excess);
        h.succeed();
    }

    @GameTest public void allMetalHiringRatesRemainAtTheOldSchedule(GameTestHelper h) {
        var rates = Map.of("minecraft:iron_nugget",4D/9, "minecraft:copper_nugget",2D/9,
            "minecraft:gold_nugget",1D, "primitive_survival:bronze_nugget",4D/9,
            "primitive_survival:brass_nugget",3D/9, "primitive_survival:tin_nugget",2D/9,
            "primitive_survival:zinc_nugget",2D/9, "primitive_survival:lead_nugget",2D/9,
            "primitive_survival:meteoric_iron_chunk",100D);
        var input = CampMarket.class.getResourceAsStream("/data/primitive_survival/settlements/metal_content.json");
        var contents = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(input,
            java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        int equipment = 0;
        for (var entry : contents.entrySet()) {
            var stack = new ItemStack(RecipeCatalog.item(entry.getKey()));
            if (!MetalEquipmentValue.gear(stack)) continue;
            double expected = 0;
            for (var part : entry.getValue().getAsJsonObject().entrySet()) {
                var fraction = part.getValue().getAsJsonObject();
                expected += rates.get(part.getKey()) * (fraction.get("numerator").getAsDouble()
                    / fraction.get("denominator").getAsDouble());
            }
            for (int damage : new int[]{0,stack.getMaxDamage()/2,Math.max(0,stack.getMaxDamage()-1)}) {
                stack.setDamageValue(damage);
                double remaining = stack.isDamageableItem()?Math.max(.02,1-damage/(double)stack.getMaxDamage()):1;
                check(h,Math.abs(expected*remaining-MetalEquipmentValue.value(stack))<1e-9,
                    "Frozen recruitment value for "+entry.getKey()+" wear "+damage);
            }
            equipment++;
        }
        System.out.println("HIRE_AUDIT equipment="+equipment+" wearLevels=3");
        check(h,equipment>20,"All armors and weapons checked");
        h.succeed();
    }
}
