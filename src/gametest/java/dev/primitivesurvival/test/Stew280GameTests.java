package dev.primitivesurvival.test;

import com.mojang.serialization.JsonOps;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.food.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.storage.MaterialPouch;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.phys.*;

public final class Stew280GameTests {
    private static final String MIX="primitive_survival:food/stew_mix",COOK="primitive_survival:food/stew_cook";
    private static final int[] AROUND={0,1,2,3,5,6,7,8};
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){return player(h,GameType.SURVIVAL);}
    private static ServerPlayer player(GameTestHelper h,GameType mode){
        var p=(ServerPlayer)h.makeMockServerPlayer(mode);p.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,3,2))));
        if(p.connection==null)new net.minecraft.server.network.ServerGamePacketListenerImpl(p.level().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;
    }
    private static void grid(ServerPlayer p,Item... ingredients){var g=p.inventoryMenu.getCraftSlots();g.clearContent();g.setItem(4,new ItemStack(Stews.WATER_BOWL));for(int i=0;i<ingredients.length;i++)g.setItem(AROUND[i],new ItemStack(ingredients[i]));HandCrafting.refresh(p);}
    private static ItemStack prepared(ServerPlayer p,Item... ingredients){grid(p,ingredients);return RecipeCatalog.output(RecipeCatalog.all().get(MIX),p.inventoryMenu.getCraftSlots());}
    private static List<ItemStack> inventory(ServerPlayer p){var all=new ArrayList<ItemStack>();for(int i=0;i<9;i++)all.add(p.inventoryMenu.getCraftSlots().getItem(i).copy());for(int i=0;i<36;i++)all.add(p.getInventory().getItem(i).copy());for(var s:MaterialPouch.get(p).items)all.add(s.copy());all.add(p.inventoryMenu.getCarried().copy());return all;}
    private static boolean same(List<ItemStack> a,List<ItemStack> b){for(int i=0;i<a.size();i++)if(!ItemStack.matches(a.get(i),b.get(i)))return false;return true;}
    private static FacilityBlockEntity hearth(GameTestHelper h,int station){var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);be.selected=COOK;return be;}
    private static void ticks(GameTestHelper h,FacilityBlockEntity be,int n){for(int i=0;i<n;i++)FacilityBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}

    @GameTest public void campfireHeatsOnlyRawStewAndKeepsItsIngredientsAndEffects(GameTestHelper h) {
        var level = h.getLevel();
        var p = player(h);
        var raw = prepared(p, Items.COOKED_BEEF, Items.RED_MUSHROOM, BrewingItems.GINSENG).copyWithCount(2);
        raw.set(DataComponents.CUSTOM_NAME, Component.literal("Campfire serving"));
        var contents = raw.get(ModComponents.STEW);
        var pos = h.absolutePos(new BlockPos(1, 2, 1));
        var state = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true);
        level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(pos, state, 3);
        var campfire = (CampfireBlockEntity) level.getBlockEntity(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var hand = InteractionHand.MAIN_HAND;
        p.setItemInHand(hand, raw);
        check(h, state.useItemOn(raw, level, p, hand, hit) == InteractionResult.SUCCESS_SERVER
            && raw.getCount() == 1 && ItemStack.matches(campfire.getItems().getFirst(), raw), "Native campfire accepts one raw serving");
        var cache = RecipeManager.createCheck(RecipeType.CAMPFIRE_COOKING);
        for (int tick = 0; tick < 599; tick++) CampfireBlockEntity.cookTick(level, pos, state, campfire, cache);
        var nearby = new AABB(pos).inflate(2);
        check(h, !campfire.getItems().getFirst().isEmpty() && level.getEntitiesOfClass(ItemEntity.class, nearby, e -> e.getItem().is(Stews.STEW)).isEmpty(),
            "Campfire stew does not finish early");
        CampfireBlockEntity.cookTick(level, pos, state, campfire, cache);
        var drops = level.getEntitiesOfClass(ItemEntity.class, nearby, e -> e.getItem().is(Stews.STEW));
        check(h, drops.size() == 1 && campfire.getItems().getFirst().isEmpty(), "One cooked serving drops at 600 ticks");
        var cooked = drops.getFirst().getItem();
        check(h, cooked.getCount() == 1 && contents.heated().equals(cooked.get(ModComponents.STEW))
            && cooked.has(DataComponents.FOOD) && cooked.has(DataComponents.CONSUMABLE)
            && Objects.equals(raw.get(DataComponents.CUSTOM_NAME), cooked.get(DataComponents.CUSTOM_NAME)),
            "Cooking keeps the name, ingredients, nutrition, herb effects and mushroom risks intact");
        for (var invalid : List.of(cooked.copy(), new ItemStack(Stews.STEW))) {
            p.setItemInHand(hand, invalid);
            check(h, !campfire.placeFood(level, p, invalid) && state.useItemOn(invalid, level, p, hand, hit) == InteractionResult.TRY_WITH_EMPTY_HAND
                && invalid.getCount() == 1 && campfire.getItems().getFirst().isEmpty(), "Cooked and unconfigured stew are not placed or consumed");
        }
        h.succeed();
    }

    @GameTest public void centralWaterAndOneToEightOccupiedCellsAreAuthoritative(GameTestHelper h){
        var p=player(h);grid(p);check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"Water alone never makes stew");
        for(int n=1;n<=8;n++){
            var foods=new Item[n];Arrays.fill(foods,Items.BEEF);grid(p,foods);var preview=p.inventoryMenu.getResultSlot().getItem();check(h,HandCrafting.selected(p).equals(MIX)&&preview.is(Stews.STEW)&&preview.get(ModComponents.STEW).portions()==n,"Every count1..8 produces one common stew item through native preview");
            check(h,preview.get(ModComponents.STEW).ingredients().equals(List.of(new StewContents.Part("minecraft:beef",n))),"Duplicate cells aggregate into a saved count");
        }
        grid(p,Items.BEEF);p.inventoryMenu.getCraftSlots().setItem(4,ItemStack.EMPTY);p.inventoryMenu.getCraftSlots().setItem(1,new ItemStack(Stews.WATER_BOWL));HandCrafting.refresh(p);check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"The water bowl must occupy the exact center");
        for(var forbidden:List.of(Items.COCOA_BEANS,Items.SUGAR_CANE,Stews.GRILLED.get("roasted_cocoa_beans"),Items.POTION,Items.STONE,ModItems.CLAY_BOWL,ModItems.FIRED_BOWL,Stews.STEW,Stews.WATER_BOWL)){
            grid(p,forbidden);check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"Invalid, recursive or extra water ingredient rejected: "+forbidden);
        }
        grid(p,Items.BEEF);p.inventoryMenu.getCraftSlots().setItem(4,new ItemStack(ModItems.CLAY_BOWL));HandCrafting.refresh(p);check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"Unfired pottery cannot replace a filled fired bowl");h.succeed();
    }
    @GameTest public void arbitraryPermutationAndRawCookedMixHaveExactlyEqualComponents(GameTestHelper h){
        var p=player(h);var foods=new ArrayList<Item>(List.of(Items.BEEF,Items.COOKED_BEEF,Items.BROWN_MUSHROOM,Items.PUFFERFISH,BrewingItems.CHILI,Stews.GRILLED.get("roasted_chili"),BrewingItems.EMMER,Minerals.HALITE));
        var reference=prepared(p,foods.toArray(Item[]::new));int registrySize=BuiltInRegistries.ITEM.size();var random=new Random(280);
        for(int i=0;i<200;i++){Collections.shuffle(foods,random);var other=prepared(p,foods.toArray(Item[]::new));check(h,ItemStack.isSameItemSameComponents(reference,other),"Ingredient permutation cannot change any data, nutrition, effect or model component");}
        check(h,BuiltInRegistries.ITEM.size()==registrySize,"Combinations never register new item types");h.succeed();
    }
    @GameTest public void repeatedCraftsConsumeOneUnitPerCellAndMergeOnlyTheSameRecipe(GameTestHelper h){
        var p=player(h);grid(p,Items.BEEF,Items.COOKED_BEEF);p.inventoryMenu.getCraftSlots().setItem(4,new ItemStack(Stews.WATER_BOWL,2));for(int slot:new int[]{0,1})p.inventoryMenu.getCraftSlots().getItem(slot).setCount(2);HandCrafting.refresh(p);
        var before=inventory(p);for(int i=0;i<20;i++)HandCrafting.refresh(p);check(h,same(before,inventory(p)),"Repeated preview never consumes or rerolls anything");
        check(h,HandCrafting.craft(p,MIX,1,Map.of(),false).equals("crafted:1"),"Existing cursor crafting transaction succeeds");var cursor=p.inventoryMenu.getCarried();check(h,cursor.is(Stews.STEW)&&cursor.get(ModComponents.STEW).portions()==2&&cursor.get(ModComponents.STEW).nutrition()==11,"Raw3 and cooked8 nutrition remain distinct in their sum");
        check(h,HandCrafting.craft(p,MIX,1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCarried().getCount()==2&&p.inventoryMenu.getCraftSlots().isEmpty(),"Same-component soups merge and two crafts consume exactly two from every occupied cell");
        grid(p,Items.BEEF);before=inventory(p);check(h,!HandCrafting.craft(p,MIX,1,Map.of(),false).startsWith("crafted")&&same(before,inventory(p)),"Different recipe cannot merge into the occupied stew cursor or consume inputs");h.succeed();
    }
    @GameTest public void honeyBottlesAndThreeUseVinegarRetainTheirRealContainers(GameTestHelper h){
        var p=player(h);grid(p,Items.HONEY_BOTTLE);check(h,HandCrafting.craft(p,MIX,1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCraftSlots().getItem(0).is(Items.GLASS_BOTTLE),"Honey consumes one filling and returns the actual native glass bottle");p.inventoryMenu.setCarried(ItemStack.EMPTY);
        var vinegar=PotBrews.create("vinegar");grid(p);p.inventoryMenu.getCraftSlots().setItem(4,new ItemStack(Stews.WATER_BOWL,3));p.inventoryMenu.getCraftSlots().setItem(0,vinegar);
        for(int left=2;left>=0;left--){HandCrafting.refresh(p);check(h,HandCrafting.craft(p,MIX,1,Map.of(),false).equals("crafted:1"),"One real vinegar use can season one stew");var after=p.inventoryMenu.getCraftSlots().getItem(0);check(h,left==0?after.is(ModItems.FIRED_POT):PotBrews.content(after).vinegarUses()==left,"Vinegar retains its exact existing three-use counter and then returns fired pottery");}
        check(h,p.inventoryMenu.getCarried().getCount()==3&&p.inventoryMenu.getCarried().get(ModComponents.STEW).ingredients().equals(List.of(new StewContents.Part("primitive_survival:vinegar",1))),"Vinegar is a canonical ingredient without duplicating the water base");
        for(String stage:List.of("water","mash","ferment_beer","beer","mead")){grid(p);p.inventoryMenu.getCraftSlots().setItem(0,PotBrews.create(stage));HandCrafting.refresh(p);check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"Unready liquid or optional alcohol is not accepted as vinegar: "+stage);}h.succeed();
    }
    @GameTest public void noSpaceForRemainderRollsBackEveryInventoryAndInput(GameTestHelper h){
        var p=player(h);var foods=new Item[8];Arrays.fill(foods,Items.BEEF);foods[0]=Items.HONEY_BOTTLE;grid(p,foods);for(int i=0;i<9;i++)p.inventoryMenu.getCraftSlots().getItem(i).setCount(2);
        for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));p.getInventory().setItem(35,ItemStack.EMPTY);for(int i=0;i<54;i++)MaterialPouch.get(p).setItem(i,new ItemStack(Items.STONE,64));HandCrafting.refresh(p);var before=inventory(p);
        check(h,HandCrafting.craft(p,MIX,1,Map.of(),true).equals("missing_materials_tools_or_space")&&same(before,inventory(p)),"Even with space for stew, inability to return the glass bottle rejects the entire atomic transaction");h.succeed();
    }
    @GameTest public void bothHearthsKeepTheExactRecipeAndRefuseDifferentOutputOrReheating(GameTestHelper h){
        var p=player(h);var a=prepared(p,Items.BEEF,Items.BROWN_MUSHROOM,BrewingItems.CHILI);var b=prepared(p,Items.COOKED_SALMON);
        for(int station:new int[]{Facilities.SMALL,Facilities.LARGE}){
            var be=hearth(h,station);be.setItem(4,a.copy());ticks(h,be,220);check(h,be.getItem(4).is(Stews.STEW)&&be.getItem(9).isEmpty(),"A raw stew needs actual fuel and ignition");be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,4));ticks(h,be,199);check(h,be.getItem(9).isEmpty(),"Stew cannot finish before200 heat ticks");ticks(h,be,1);
            var cooked=be.getItem(9).copy();check(h,cooked.get(ModComponents.STEW).equals(a.get(ModComponents.STEW).heated())&&cooked.has(DataComponents.FOOD)&&cooked.has(DataComponents.CONSUMABLE),"Heating preserves every ingredient, risk and weak herb effect and adds native eating components");
            be.setItem(4,b.copy());ticks(h,be,220);check(h,ItemStack.matches(cooked,be.getItem(9))&&be.getItem(4).get(ModComponents.STEW).equals(b.get(ModComponents.STEW)),"A different soup cannot overwrite or merge into the output");
            be.setItem(4,a.copy());ticks(h,be,200);check(h,be.getItem(9).getCount()==2&&be.getItem(4).isEmpty(),"The same saved recipe stacks after a second normal heating cycle");
            be.setItem(9,ItemStack.EMPTY);be.setItem(4,cooked.copy());ticks(h,be,220);check(h,be.getItem(9).isEmpty()&&be.getItem(4).get(ModComponents.STEW).cooked(),"Cooked stew cannot be repeatedly reheated for extra effects or food");
        }h.succeed();
    }
    @GameTest public void eatingUsesNativeNutritionWeakenedHerbsAndReturnsAnEmptyFiredBowl(GameTestHelper h){
        var p=player(h);var raw=prepared(p,Items.COOKED_BEEF,BrewingItems.GINSENG,BrewingItems.CHILI);var data=raw.get(ModComponents.STEW);p.setItemInHand(InteractionHand.MAIN_HAND,raw);check(h,raw.getItem().use(h.getLevel(),p,InteractionHand.MAIN_HAND)!=InteractionResult.CONSUME&&!raw.has(DataComponents.FOOD),"Uncooked mixture has no edible food component");
        var full=BrewingData.dose(List.of("ginseng","chili"));for(var e:full.effects())check(h,data.herbs().effects().contains(new HerbalDose.Effect(e.id(),e.ticks()/5,Math.max(0,e.amplifier()-1))),"Stew reuses the original medicine dose with shorter duration and reduced intensity");
        var soup=Stews.prepared(data.heated());p.getFoodData().setFoodLevel(0);p.getFoodData().setSaturation(0);p.setItemInHand(InteractionHand.MAIN_HAND,soup);var result=soup.finishUsingItem(h.getLevel(),p);
        check(h,result.is(ModItems.FIRED_BOWL)&&p.getFoodData().getFoodLevel()==data.nutrition()&&Math.abs(p.getFoodData().getSaturationLevel()-Math.min(data.nutrition(),data.saturation()))<1e-5,"Native eating restores the stored nutrition, clamps saturation to current hunger and returns fired pottery");
        for(var e:data.herbs().effects()){var effect=p.getEffect(BrewingEffects.effect(e.id()));check(h,effect!=null&&effect.getDuration()==e.ticks()&&effect.getAmplifier()==e.amplifier(),"Actual native consumption applies only the weaker stored herbal effect");}
        var many=prepared(p,Items.COOKED_BEEF,Items.COOKED_BEEF,Items.COOKED_BEEF,Items.COOKED_BEEF,Items.COOKED_BEEF,Items.COOKED_BEEF,Items.COOKED_BEEF,Items.COOKED_BEEF).get(ModComponents.STEW);check(h,many.nutrition()==20&&many.saturation()==20,"Both recovery values stay within the game's food caps");h.succeed();
    }
    @GameTest public void mushroomsAndPufferKeepNativeToxicityAfterGrillingAndInStew(GameTestHelper h){
        var p=player(h);
        for(var pair:List.of(Map.entry(Items.BROWN_MUSHROOM,.2F),Map.entry(Items.RED_MUSHROOM,.8F),Map.entry(Stews.GRILLED.get("cooked_brown_mushroom"),.2F),Map.entry(Stews.GRILLED.get("cooked_red_mushroom"),.8F))){
            var c=new ItemStack(pair.getKey()).get(DataComponents.CONSUMABLE);var action=(ApplyStatusEffectsConsumeEffect)c.onConsumeEffects().getFirst();check(h,action.probability()==pair.getValue(),"Mushroom probability stays exactly20/80percent raw and cooked");
            var soup=prepared(p,pair.getKey()).get(ModComponents.STEW).heated();check(h,soup.risks().size()==1&&soup.risks().getFirst().probability()==pair.getValue(),"Heating the stew retains the same independent mushroom probability");
            p.removeAllEffects();p.getRandom().setSeed(0);float draw=RandomSource.create(0).nextFloat();action.apply(h.getLevel(),new ItemStack(pair.getKey()),p);check(h,p.hasEffect(MobEffects.POISON)==(draw<pair.getValue()),"Actual native consume-effect random roll agrees with the exact configured probability");
        }
        var fish=new ItemStack(Stews.GRILLED.get("cooked_pufferfish"));check(h,fish.get(DataComponents.CONSUMABLE).equals(Consumables.PUFFERFISH),"Ordinary grilling keeps the complete original pufferfish consumable");
        var toxic=Stews.prepared(prepared(p,Items.PUFFERFISH,Items.HONEY_BOTTLE).get(ModComponents.STEW).heated());p.removeAllEffects();p.getFoodData().setFoodLevel(0);toxic.finishUsingItem(h.getLevel(),p);check(h,p.hasEffect(MobEffects.POISON)&&p.hasEffect(MobEffects.HUNGER)&&p.hasEffect(MobEffects.NAUSEA),"Pufferfish stew remains toxic, even with honey, after actual native eating");
        grid(p,Items.SUSPICIOUS_STEW);p.inventoryMenu.getCraftSlots().getItem(0).set(DataComponents.SUSPICIOUS_STEW_EFFECTS,new SuspiciousStewEffects(List.of(new SuspiciousStewEffects.Entry(MobEffects.WITHER,160))));
        var suspicious=Stews.prepared(FoodRules.contents(p.inventoryMenu.getCraftSlots()).heated());p.removeAllEffects();p.getFoodData().setFoodLevel(0);suspicious.finishUsingItem(h.getLevel(),p);check(h,p.hasEffect(MobEffects.WITHER),"Existing item-specific suspicious-stew toxins survive mixing and heating");h.succeed();
    }
    @GameTest public void newGrillsCookThroughNativeCampfireAndRawMatrixIsEnforced(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(1,3,1));
        for(var profile:FoodRules.profiles())if(profile.cooked()){
            var raw=BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(profile.raw()));var cooked=Stews.GRILLED.get(net.minecraft.resources.Identifier.parse(profile.item()).getPath());
            h.getLevel().removeBlock(at,false);var state=Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT,true);h.getLevel().setBlock(at,state,3);var input=new ItemStack(raw,2);p.setItemInHand(InteractionHand.MAIN_HAND,input);
            var result=state.useItemOn(input,h.getLevel(),p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));var be=(CampfireBlockEntity)h.getLevel().getBlockEntity(at);check(h,result.consumesAction()&&input.getCount()==1,"All required○grills accept the actual raw item on the native campfire: "+raw);
            int before=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(2)).stream().filter(e->e.getItem().is(cooked)).mapToInt(e->e.getItem().getCount()).sum();var cache=RecipeManager.createCheck(RecipeType.CAMPFIRE_COOKING);for(int i=0;i<600;i++)CampfireBlockEntity.cookTick(h.getLevel(),at,state,be,cache);
            int after=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(2)).stream().filter(e->e.getItem().is(cooked)).mapToInt(e->e.getItem().getCount()).sum();check(h,after==before+(cooked==Stews.GRILLED.get("roasted_pumpkin")?9:1),"Native600tick campfire yields nine pumpkin slices, otherwise one cooked item: "+cooked);
        }
        for(var item:List.of(Items.BROWN_MUSHROOM,Items.RED_MUSHROOM,Items.SUGAR_CANE,Items.SEAGRASS,Items.EGG,Items.BLUE_EGG,Items.BROWN_EGG))check(h,new ItemStack(item).has(DataComponents.FOOD),"Required○ raw foods really have native edible components: "+item);
        for(var item:List.of(BrewingItems.EMMER,BrewingItems.MALT,Items.PUMPKIN,Items.SEA_PICKLE,Items.COCOA_BEANS))check(h,!new ItemStack(item).has(DataComponents.FOOD),"× and optional raw foods are not newly made freely edible: "+item);h.succeed();
    }
    @GameTest public void nativeItemCodecAndNetworkCodecPreserveAllDataAndRejectInvalidRecipes(GameTestHelper h){
        var p=player(h);var raw=prepared(p,Items.BEEF,Items.COOKED_BEEF,Items.RED_MUSHROOM,BrewingItems.GINSENG);var ops=h.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for(var stack:List.of(raw,Stews.prepared(raw.get(ModComponents.STEW).heated()))){
            var json=ItemStack.CODEC.encodeStart(ops,stack).getOrThrow();var saved=ItemStack.CODEC.parse(ops,json).getOrThrow();check(h,ItemStack.matches(stack,saved),"Actual item save codec retains raw/cooked state, native consumable, list and effects");
            var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),h.getLevel().registryAccess());try{ItemStack.STREAM_CODEC.encode(buffer,stack);var packet=ItemStack.STREAM_CODEC.decode(buffer);check(h,ItemStack.matches(stack,packet),"The real registry-aware item network codec preserves all stew components");}finally{buffer.release();}
        }
        var json=StewContents.CODEC.encodeStart(JsonOps.INSTANCE,raw.get(ModComponents.STEW)).getOrThrow().getAsJsonObject();json.add("ingredients",new com.google.gson.JsonArray());check(h,StewContents.CODEC.parse(JsonOps.INSTANCE,json).error().isPresent(),"Malformed empty soups cannot enter through saved/network component decoding");h.succeed();
    }
    @GameTest public void stackedServingsReturnBowlsEvenWhenInventoryIsFullAndCreativeDoesNotDuplicate(GameTestHelper h){
        var p=player(h);var data=prepared(p,Items.COOKED_BEEF).get(ModComponents.STEW).heated();var stack=Stews.prepared(data).copyWithCount(2);
        for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));p.setItemInHand(InteractionHand.MAIN_HAND,stack);p.getFoodData().setFoodLevel(0);
        var result=stack.finishUsingItem(h.getLevel(),p);check(h,result.is(Stews.STEW)&&result.getCount()==1,"One serving is consumed from a shared-component stack");
        check(h,h.getLevel().getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(3)).stream().filter(e->e.getItem().is(ModItems.FIRED_BOWL)).mapToInt(e->e.getItem().getCount()).sum()==1,"Native extra-container handling drops exactly one bowl when inventory is full");
        // Native mock players capture their GameType in gameMode(); setGameMode cannot change it.
        p=player(h,GameType.CREATIVE);stack=Stews.prepared(data).copyWithCount(2);int before=h.getLevel().getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(3)).size();p.setItemInHand(InteractionHand.MAIN_HAND,stack);stack.finishUsingItem(h.getLevel(),p);
        check(h,stack.getCount()==2&&h.getLevel().getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(3)).size()==before,"Creative eating keeps native infinite materials without manufacturing extra bowls");h.succeed();
    }
}
