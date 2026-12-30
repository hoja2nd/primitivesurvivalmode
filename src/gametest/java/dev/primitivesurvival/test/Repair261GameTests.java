package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.TraderLlama;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;
public final class Repair261GameTests {
    private static void check(GameTestHelper h,boolean ok,String text){h.assertTrue(ok,Component.literal(text));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,2,2))));return p;}
    @GameTest public void everyLoadedPlankAndLogUsesTheUserPriceIncludingModWood(GameTestHelper h){
        int logs=0,planks=0;for(var item:net.minecraft.core.registries.BuiltInRegistries.ITEM){var s=new ItemStack(item);var id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
            if(s.is(net.minecraft.tags.ItemTags.LOGS)||s.is(net.minecraft.tags.ItemTags.PLANKS)||id.getNamespace().equals("primitive_survival")&&(id.getPath().endsWith("_log")||id.getPath().endsWith("_planks"))){check(h,CampMarket.baseValue(s)==(id.getPath().endsWith("_planks")?.01:.04),"Log and plank prices: "+item);if(s.is(net.minecraft.tags.ItemTags.LOGS))logs++;else planks++;}
        }check(h,logs>30&&planks>10,"Native and mod tag membership is actually loaded");h.succeed();
    }
    @GameTest public void specifiedFoodStoneAndGemPricesReachTheSharedMarket(GameTestHelper h) {
        for (var item : List.of(Items.LEATHER,ModItems.GAME_MEAT,Items.BEEF,Items.PORKCHOP,Items.MUTTON,
            Items.CHICKEN,Items.RABBIT,Items.COD,Items.SALMON,ModItems.COOKED_GAME_MEAT,Items.COOKED_BEEF,
            Items.COOKED_PORKCHOP,Items.COOKED_MUTTON,Items.COOKED_CHICKEN,Items.COOKED_RABBIT,
            Items.COOKED_COD,Items.COOKED_SALMON,ModItems.FIRED_POT))
            check(h,CampMarket.baseValue(new ItemStack(item))==.05,"Food, leather or pot: "+item);
        for (var item : List.of(ModItems.STONE_AXE,ModItems.STONE_HAMMER,ModItems.STONE_KNIFE,
            ModItems.STONE_SPEAR,Items.STONE_PICKAXE))
            check(h,CampMarket.baseValue(new ItemStack(item))==.03,"Stone tool: "+item);
        check(h,CampMarket.baseValue(new ItemStack(ModItems.RESIN))==.06,"Resin");
        for (var item : List.of(Items.SADDLE,Items.BOW)) check(h,CampMarket.baseValue(new ItemStack(item))==.15,"Bow and saddle");
        check(h,CampMarket.baseValue(new ItemStack(Items.DIAMOND))==40 && CampMarket.baseValue(new ItemStack(Items.EMERALD))==20
            && CampMarket.baseValue(new ItemStack(Minerals.ROUGH_RUBY))==12 && CampMarket.baseValue(new ItemStack(Minerals.ROUGH_GARNET))==8
            && CampMarket.baseValue(new ItemStack(Minerals.RUBY))==CampMarket.baseValue(new ItemStack(Minerals.SAPPHIRE)),"Gem scarcity tiers");
        h.succeed();
    }
    @GameTest public void consumedMetalAndGenuineEtchedComponentsDetermineNewEquipmentPrices(GameTestHelper h){
        var items=dev.primitivesurvival.metallurgy.MeteoricIron.ITEMS;for(var row:Map.of("meteoric_iron_knife",100D,"meteoric_iron_helmet",500D,"meteoric_iron_chestplate",800D).entrySet()){var s=new ItemStack(items.get(row.getKey()));check(h,CampMarket.baseValue(s)==row.getValue()&&CampMarket.baseValue(dev.primitivesurvival.metallurgy.MeteoricFinish.finish(s))==row.getValue()+50,"Actual raw/etched meteoric equipment cost "+row.getKey());}
        var sword=new ItemStack(dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("meteoric_iron_longsword"));check(h,CampMarket.baseValue(sword)==200&&CampMarket.baseValue(dev.primitivesurvival.metallurgy.MeteoricFinish.finish(sword))==250,"Meteoric sword consumes two chunks");var falseEtch=new ItemStack(ModItems.STONE_KNIFE);falseEtch.set(ModComponents.METEORIC_ETCHED,true);check(h,CampMarket.baseValue(falseEtch)==.03,"Etched flag on a non-meteoric item cannot add50");
        var p=player(h);var n=EntityTypes.WANDERING_TRADER.create(h.getLevel(),EntitySpawnReason.COMMAND);n.setPos(p.position());h.getLevel().addFreshEntity(n);var worn=dev.primitivesurvival.metallurgy.MeteoricFinish.finish(sword);worn.setDamageValue(worn.getMaxDamage()/2);check(h,Math.abs(CampMarket.value((TradePartner)n,worn,false)-250D*(worn.getMaxDamage()-worn.getDamageValue())/worn.getMaxDamage()*(.92-Math.floorMod(n.getUUID().hashCode(),13)/200D))<1e-6,"Durability still scales the entire etched value");n.discard();check(h,CampMarket.baseValue(new ItemStack(Minerals.ITEMS.get("bronze_ingot")))==.55&&Math.abs(CampMarket.baseValue(new ItemStack(dev.primitivesurvival.fire.Lanterns.ITEM))-313D/750)<1e-9,"Lantern uses six bronze nuggets, a glass bottle and rope");check(h,CampMarket.baseValue(new ItemStack(Items.IRON_HELMET))==3&&CampMarket.baseValue(new ItemStack(Items.IRON_CHESTPLATE))==4.8&&CampMarket.baseValue(new ItemStack(dev.primitivesurvival.crafting.RecipeCatalog.item("primitive_survival:iron_greaves")))==2.4,"Iron armor costs five, eight and four plates at two per ingot");
        double nail=CampMarket.baseValue(new ItemStack(ModItems.METAL_NAIL));check(h,Math.abs(nail-CampMarket.baseValue(new ItemStack(ModItems.IRON_PIECE))/4)<1e-12,"A nail has one quarter of the iron fragment value");int products=0;
        for(var row:dev.primitivesurvival.crafting.RecipeCatalog.all().values())if(!row.has("operation")&&row.getAsJsonArray("materials").asList().stream().anyMatch(m->m.getAsJsonObject().has("item")&&m.getAsJsonObject().get("item").getAsString().equals("primitive_survival:metal_nail"))){var result=row.getAsJsonObject("result");var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(result.get("item").getAsString()));int used=row.getAsJsonArray("materials").asList().stream().filter(m->m.getAsJsonObject().has("item")&&m.getAsJsonObject().get("item").getAsString().equals("primitive_survival:metal_nail")).mapToInt(m->m.getAsJsonObject().get("count").getAsInt()).sum();int boards = result.get("item").getAsString().endsWith("_shield") ? 3 : 6;
            double expected=(nail*used+boards*.01)/result.get("count").getAsInt();check(h,Math.abs(CampMarket.baseValue(new ItemStack(item))-expected)<1e-12,"Nail product "+result+" actualPrice="+CampMarket.baseValue(new ItemStack(item))+" expected="+expected);products++;}
        check(h,products==29,"Eleven doors, the tagged-wood shield and seventeen shelf recipes include the nails and planks");
        var oldShelf = dev.primitivesurvival.records.RecordShelves.BLOCKS.get("pale_oak").asItem();
        check(h, Math.abs(CampMarket.baseValue(new ItemStack(Items.PALE_OAK_DOOR)) - 4*nail) < 1e-12
            && Math.abs(CampMarket.baseValue(new ItemStack(oldShelf)) - 2*nail) < 1e-12,
            "Previously made pale oak doors and shelves still trade at the value of their nails");
        h.succeed();
    }
    @GameTest public void counterfeitDetectionIsOneThirtyFivePercentRollForAnyOfferedQuantity(GameTestHelper h){
        var p=player(h);for(int count:new int[]{1,2,8,64,128})for(double roll:new double[]{.349,.35,.5}){p.getInventory().clearContent();dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();var n=EntityTypes.WANDERING_TRADER.create(h.getLevel(),EntitySpawnReason.COMMAND);n.setPos(p.position().add(1,0,0));n.setNoAi(true);h.getLevel().addFreshEntity(n);var a=(TradePartner)n;a.stock().clearContent();var give=new SimpleContainer(10);for(int i=0,left=count;left>0;i++,left-=64)give.setItem(i,new ItemStack(Minerals.COUNTERFEIT_GOLD_COIN,Math.min(64,left)));var take=new SimpleContainer(new ItemStack(Items.DIRT));var calls=new AtomicInteger();int result=CampMarket.exchange(p,a,give,take,()->{calls.incrementAndGet();return roll;});check(h,result==(roll<.35?3:6)&&calls.get()==1,"Quantity "+count+" uses exactly one35percent threshold, roll="+roll+" result="+result);n.discard();}h.succeed();
    }
    @GameTest(maxTicks=90) public void eggSpawnReceivesTheNaturalProfileAndExactlyTwoPersistentLeashedLlamas(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,190,2));for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++)w.setBlock(at.offset(x,-1,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);var n=EntityTypes.WANDERING_TRADER.spawn(w,at,EntitySpawnReason.SPAWN_ITEM_USE);n.setNoAi(true);
        h.runAfterDelay(4,()->{var llamas=w.getEntitiesOfClass(TraderLlama.class,n.getBoundingBox().inflate(16),l->l.getLeashHolder()==n);check(h,llamas.size()==2&&n.getDespawnDelay()>47000&&n.getHomePosition().equals(at),"A real egg spawn has the natural lifespan/home and two native leashed companions");check(h,!((RoamingTraderAccess)n).roaming().companionsPending(),"Companion provisioning is marked complete");var out=TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,n.registryAccess());n.saveWithoutId(out);var copy=EntityTypes.WANDERING_TRADER.create(w,EntitySpawnReason.LOAD);copy.load(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,w.registryAccess(),out.buildResult()));check(h,!((RoamingTraderAccess)copy).roaming().companionsPending(),"Completed companion state survives native save/load without a refill request");});
        h.runAfterDelay(35,()->{check(h,w.getEntitiesOfClass(TraderLlama.class,n.getBoundingBox().inflate(20),l->l.getLeashHolder()==n).size()==2,"Normal ticks never duplicate or instantly despawn egg companions");w.getEntitiesOfClass(TraderLlama.class,n.getBoundingBox().inflate(20),l->l.getLeashHolder()==n).forEach(l->l.discard());n.discard();h.succeed();});
    }
    @GameTest(maxTicks=60) public void naturalSpawnerLlamasAreAdoptedInsteadOfDuplicated(GameTestHelper h){var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,190,2));for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++)w.setBlock(at.offset(x,-1,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);var n=EntityTypes.WANDERING_TRADER.spawn(w,at,EntitySpawnReason.EVENT);n.setNoAi(true);n.setDespawnDelay(48000);n.setWanderTarget(at);n.setHomeTo(at,16);for(int i=0;i<2;i++){var l=EntityTypes.TRADER_LLAMA.spawn(w,at.offset(i==0?-2:2,0,0),EntitySpawnReason.EVENT);l.setNoAi(true);l.setLeashedTo(n,true);}h.runAfterDelay(25,()->{var llamas=w.getEntitiesOfClass(TraderLlama.class,n.getBoundingBox().inflate(20),l->l.getLeashHolder()==n);check(h,llamas.size()==2,"The actual native spawner's two companions never become four");llamas.forEach(l->l.discard());n.discard();h.succeed();});}
    @GameTest public void potProgressUsesNativeNoSwapComparisonButRealItemChangesStillSwap(GameTestHelper h){var before=PotBrews.create("beer");var after=before.copy();PotBrews.set(after,PotBrews.content(after).sour(10,80,1200));check(h,ItemStack.matchesIgnoringComponents(before,after,DataComponentType::ignoreSwapAnimation),"Actual native hand comparison ignores live fermentation progress");after.set(DataComponents.CUSTOM_NAME,Component.literal("a different pot"));check(h,!ItemStack.matchesIgnoringComponents(before,after,DataComponentType::ignoreSwapAnimation),"A genuinely changed pot still uses native equip animation");check(h,!ItemStack.matchesIgnoringComponents(before,new ItemStack(ModItems.FIRED_POT),DataComponentType::ignoreSwapAnimation),"Different items retain real equip changes");h.succeed();}
}
