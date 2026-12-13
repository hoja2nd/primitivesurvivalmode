package dev.primitivesurvival.test;

import com.mojang.serialization.JsonOps;
import dev.primitivesurvival.*;
import dev.primitivesurvival.bees.Honey;
import dev.primitivesurvival.brewing.BrewingItems;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.food.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.storage.MaterialPouch;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;

public final class Bread2851GameTests {
    static final String MILL="primitive_survival:food/mill_emmer",DOUGH="primitive_survival:food/bread_dough",MIX="primitive_survival:food/bread_mix",BAKE="primitive_survival:food/bread_bake";
    static final int[] AROUND={0,1,2,3,5,6,7,8};
    static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,why);}
    static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);if(p.connection==null)new net.minecraft.server.network.ServerGamePacketListenerImpl(p.level().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    static void clear(ServerPlayer p){p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.inventoryMenu.getCraftSlots().clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);}
    static ItemStack mixed(ServerPlayer p,Item... items){var g=p.inventoryMenu.getCraftSlots();g.clearContent();g.setItem(4,new ItemStack(Bread.DOUGH));for(int i=0;i<items.length;i++)g.setItem(AROUND[i],new ItemStack(items[i]));HandCrafting.refresh(p);return RecipeCatalog.output(RecipeCatalog.all().get(MIX),g);}
    static int count(ServerPlayer p,Item item){return p.getInventory().countItem(item)+MaterialPouch.get(p).items.stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    static void ticks(GameTestHelper h,FacilityBlockEntity be,int n){for(int i=0;i<n;i++)FacilityBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    @GameTest public void flourNeedsAHammerAndChargesOneWearAtEveryGridPosition(GameTestHelper h){
        var p=player(h);for(int slot=0;slot<9;slot++){
            clear(p);p.inventoryMenu.getCraftSlots().setItem(slot,new ItemStack(BrewingItems.EMMER,2));HandCrafting.refresh(p);
            check(h,!HandCrafting.craft(p,MILL,1,Map.of(),false).startsWith("crafted"),"Missing hammer never produces flour or consumes grain");check(h,p.inventoryMenu.getCraftSlots().getItem(slot).getCount()==2,"Rejected milling preserves grain");
            p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));HandCrafting.refresh(p);check(h,HandCrafting.craft(p,MILL,1,Map.of(),false).equals("crafted:1"),"Milling is free-position hand crafting with a functional hammer");
            check(h,p.inventoryMenu.getCarried().is(Bread.FLOUR)&&p.inventoryMenu.getCarried().getCount()==1&&p.inventoryMenu.getCraftSlots().getItem(slot).getCount()==1&&p.getInventory().getItem(0).getDamageValue()==1,"One emmer becomes one flour and one native tool wear");
        }h.succeed();
    }
    @GameTest public void flourAndWaterAreShapelessAndReturnEveryBowlAtomically(GameTestHelper h){
        var p=player(h);for(int a=0;a<9;a++)for(int b=0;b<9;b++)if(a!=b){clear(p);var g=p.inventoryMenu.getCraftSlots();g.setItem(a,new ItemStack(Bread.FLOUR));g.setItem(b,new ItemStack(Stews.WATER_BOWL));HandCrafting.refresh(p);
            check(h,HandCrafting.craft(p,DOUGH,1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCarried().is(Bread.DOUGH),"Flour and water work at all72 distinct positions");check(h,g.getItem(b).isEmpty()&&count(p,ModItems.FIRED_BOWL)==1,"The empty bowl goes directly to inventory and leaves the crafting cell empty");}
        clear(p);var g=p.inventoryMenu.getCraftSlots();g.setItem(0,new ItemStack(Bread.FLOUR,3));g.setItem(8,new ItemStack(Stews.WATER_BOWL,3));HandCrafting.refresh(p);check(h,HandCrafting.craft(p,DOUGH,3,Map.of(),false).equals("crafted:3")&&p.inventoryMenu.getCarried().getCount()==3&&g.getItem(8).isEmpty()&&count(p,ModItems.FIRED_BOWL)==3,"Batch dough returns all three bowls");
        clear(p);for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));for(int i=0;i<54;i++)MaterialPouch.get(p).setItem(i,new ItemStack(Items.STONE,64));g.setItem(0,new ItemStack(Bread.FLOUR,2));g.setItem(8,new ItemStack(Stews.WATER_BOWL,2));HandCrafting.refresh(p);
        check(h,!HandCrafting.craft(p,DOUGH,1,Map.of(),false).startsWith("crafted")&&g.getItem(0).getCount()==2&&g.getItem(8).is(Stews.WATER_BOWL)&&g.getItem(8).getCount()==2&&p.inventoryMenu.getCarried().isEmpty(),"No space for the bowl rolls back flour, water and output");h.succeed();
    }
    @GameTest public void onlyRequestedIngredientsFitTheEightCellsAndCannotBeAddedRepeatedly(GameTestHelper h){
        var p=player(h);int allowed=0;var resource=Objects.requireNonNull(Bread.class.getResourceAsStream("/data/primitive_survival/food/bread.json"));var rows=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(resource,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("ingredients");
        for(var id:rows){var item=RecipeCatalog.item(id.getAsString());for(int slot:AROUND){clear(p);var g=p.inventoryMenu.getCraftSlots();g.setItem(4,new ItemStack(Bread.DOUGH));g.setItem(slot,new ItemStack(item,2));HandCrafting.refresh(p);check(h,HandCrafting.selected(p).equals(MIX)&&g.getItem(slot).getCount()==2&&p.inventoryMenu.getResultSlot().getItem().get(ModComponents.BREAD).portions()==1,"All ingredients work in every surrounding cell without preview consumption");}allowed++;}
        check(h,allowed==23,"Exact ingredient list with sugar");for(int n=1;n<=8;n++){clear(p);var items=new Item[n];Arrays.fill(items,BrewingItems.EMMER);var s=mixed(p,items);check(h,s.is(Bread.DOUGH)&&Bread.contents(s).portions()==n,"One to eight occupied cells can repeat a material");check(h,HandCrafting.craft(p,MIX,1,Map.of(),false).equals("crafted:1"),"A mixture consumes precisely one of each occupied cell");var g=p.inventoryMenu.getCraftSlots();g.setItem(4,s);g.setItem(0,new ItemStack(Minerals.HALITE));HandCrafting.refresh(p);check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"Filled dough cannot receive another eight additions");}
        for(var item:List.of(Items.BEEF,Items.SUGAR_CANE,Items.RED_MUSHROOM,Items.STONE,BrewingItems.TEA,BrewingItems.WILLOW,BrewingItems.MALT,Items.BREAD,Stews.STEW,Stews.WATER_BOWL)){clear(p);mixed(p,item);check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"Unlisted ingredient rejected: "+item);}
        clear(p);mixed(p,Minerals.HALITE);var g=p.inventoryMenu.getCraftSlots();g.setItem(0,new ItemStack(Bread.DOUGH));g.setItem(4,new ItemStack(Minerals.HALITE));HandCrafting.refresh(p);check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"The dough occupies the exact center");h.succeed();
    }
    @GameTest public void saltNutritionWaxAndFoodEffectsArePreserved(GameTestHelper h){
        var p=player(h);clear(p);var salt=mixed(p,Minerals.HALITE);check(h,Bread.contents(salt).nutrition()==5&&Bread.contents(salt).saturation()==8,"Salt adds hunger0 and saturation2 to the native5/6 bread base");var g=p.inventoryMenu.getCraftSlots();g.setItem(4,new ItemStack(Stews.WATER_BOWL));var soup=FoodRules.contents(g);check(h,soup.nutrition()==0&&soup.saturation()==2,"The same salt values apply to new stew");
        clear(p);mixed(p,Honey.COMB);check(h,HandCrafting.craft(p,MIX,1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCraftSlots().getItem(0).is(Honey.WAX),"Honey additions return their real wax remainder");
        clear(p);var raw=mixed(p,BrewingItems.GINSENG,Minerals.HALITE);check(h,!raw.has(DataComponents.FOOD)&&!raw.has(DataComponents.CONSUMABLE),"Dough is not edible");var bread=Bread.baked(raw);check(h,bread.is(Items.BREAD)&&bread.get(ModComponents.BREAD).equals(Bread.contents(raw)),"Baking uses the native bread ID and retains its exact snapshot");p.getFoodData().setFoodLevel(0);p.getFoodData().setSaturation(0);p.setItemInHand(InteractionHand.MAIN_HAND,bread);var eaten=bread.finishUsingItem(h.getLevel(),p);check(h,eaten.isEmpty()&&p.getFoodData().getFoodLevel()==6&&Math.abs(p.getFoodData().getSaturationLevel()-6)<.001&&p.hasEffect(MobEffects.REGENERATION),"Real eating consumes bread, clamps saturation to current hunger, applies weak ginseng and leaves no bowl");
        check(h,p.getEffect(MobEffects.REGENERATION).getDuration()==240,"Ginseng in bread uses the same twelve-second cooking dose as stew");h.succeed();
    }
    @GameTest public void bothHearthsBakePlainAndFilledDoughAndBlockDifferentOutputs(GameTestHelper h){
        var p=player(h);var raw=mixed(p,Items.GLOW_BERRIES,Minerals.HALITE);for(int station:List.of(Facilities.SMALL,Facilities.LARGE)){
            var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);be.selected=BAKE;be.setItem(4,raw.copy());ticks(h,be,210);check(h,be.getItem(9).isEmpty(),"Real fuel and ignition are required");be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,4));ticks(h,be,199);check(h,be.getItem(9).isEmpty(),"Bread takes200 actual heated ticks");ticks(h,be,1);var done=be.getItem(9).copy();check(h,ItemStack.matches(done,Bread.baked(raw)),"Both hearths preserve all filling data");be.setItem(4,new ItemStack(Bread.DOUGH));ticks(h,be,210);check(h,be.getItem(4).is(Bread.DOUGH)&&ItemStack.matches(done,be.getItem(9)),"Different bread never merges or overwrites a blocked output");be.setItem(9,ItemStack.EMPTY);ticks(h,be,210);check(h,ItemStack.matches(be.getItem(9),new ItemStack(Items.BREAD)),"Plain dough becomes ordinary stack-compatible native bread");
        }h.succeed();
    }
    @GameTest public void foodSnapshotsSurviveSaveAndNetworkAndRejectNineAdditions(GameTestHelper h){
        var p=player(h);var raw=mixed(p,Items.EGG,Stews.GRILLED.get("roasted_cocoa_beans"),BrewingItems.GINSENG,Minerals.HALITE);var ops=h.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for(var s:List.of(new ItemStack(Bread.DOUGH),raw,Bread.baked(raw))){var saved=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,s).getOrThrow()).getOrThrow();check(h,ItemStack.matches(s,saved),"Persistent item codec preserves plain/filled dough and finished bread");var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),h.getLevel().registryAccess());try{ItemStack.STREAM_CODEC.encode(buf,s);check(h,ItemStack.matches(s,ItemStack.STREAM_CODEC.decode(buf)),"Native registry-aware packet preserves nutrition and ingredients");}finally{buf.release();}}
        var invalid=BreadContents.CODEC.encodeStart(JsonOps.INSTANCE,Bread.contents(raw)).getOrThrow().getAsJsonObject();var parts=invalid.getAsJsonArray("ingredients");parts.get(0).getAsJsonObject().addProperty("count",8);check(h,BreadContents.CODEC.parse(JsonOps.INSTANCE,invalid).error().isPresent(),"More than eight physical additions are rejected at the component boundary");
        var full=mixed(p,Stews.GRILLED.get("roasted_emmer"),Stews.GRILLED.get("roasted_emmer"),Stews.GRILLED.get("roasted_emmer"),Stews.GRILLED.get("roasted_emmer"),Stews.GRILLED.get("roasted_emmer"),Stews.GRILLED.get("roasted_emmer"),Stews.GRILLED.get("roasted_emmer"),Stews.GRILLED.get("roasted_emmer"));check(h,Bread.contents(full).nutrition()==20&&Bread.contents(full).saturation()==20,"Native20/20 caps apply after adding the base and eight ingredients");
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("BREAD2851_SERVER_OK ingredients21=true eightSlots=true salt0plus2=true persistent=true nativeBread=true");h.succeed();
    }
}
