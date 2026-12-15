package dev.primitivesurvival.test;

import java.util.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;

public final class BrewingGameTests {
    private static final String P="primitive_survival:brewing/";
    private static void check(GameTestHelper h,boolean yes,String message){h.assertTrue(yes,Component.literal(message));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    private static BrewingBlockEntity vessel(GameTestHelper h,boolean still){
        var pos=h.absolutePos(new BlockPos(still?3:1,3,1));h.getLevel().setBlock(pos,(still?Brewing.STILL:Brewing.VAT).defaultBlockState(),3);
        return (BrewingBlockEntity)h.getLevel().getBlockEntity(pos);
    }
    private static void heat(GameTestHelper h,BrewingBlockEntity be){h.getLevel().setBlock(be.getBlockPos().below(),Blocks.CAMPFIRE.defaultBlockState(),3);}
    private static void ticks(GameTestHelper h,BrewingBlockEntity be,int count){for(int i=0;i<count;i++)BrewingBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    public static ItemStack water(){var s=new ItemStack(Items.POTION);s.set(DataComponents.POTION_CONTENTS,new PotionContents(Potions.WATER));return s;}
    public static void fill(BrewingBlockEntity be,String id){
        be.clearContent();var row=RecipeCatalog.all().get(P+id);var recipe=RecipeCatalog.resolve(P+id,row,true);
        for(var cell:RecipeLayout.cells(row,0,recipe.materials())){
            var ingredient=recipe.materials().get(cell.ingredient());var stack=new ItemStack(RecipeCatalog.item(ingredient.items().iterator().next()),cell.count());
            if(stack.is(Items.POTION))stack=water();be.setItem(cell.slot(),stack);
        }
    }
    private static ItemStack process(GameTestHelper h,BrewingBlockEntity be,String id){fill(be,id);var row=RecipeCatalog.all().get(P+id);int duration=row.get("duration").getAsInt();ticks(h,be,duration-1);check(h,be.getItem(9).isEmpty(),id+" cannot finish early");ticks(h,be,1);check(h,!be.getItem(9).isEmpty(),id+" completes at its data-defined tick");return be.removeItemNoUpdate(9);}
    @GameTest public void realHandGridAndBookCraftBothNewDevices(GameTestHelper h){
        var p=player(h);p.getInventory().setItem(0,new ItemStack(Items.CLAY_BALL,6));p.getInventory().setItem(1,new ItemStack(ModItems.ROPE));p.getInventory().setItem(2,new ItemStack(ModItems.FIRED_POT));
        check(h,HandCrafting.select(p,P+"fermentation_vat").equals("missing_station"),"Retired vat is unavailable in the hand book");
        p.getInventory().setItem(3,new ItemStack(RecipeCatalog.item("primitive_survival:copper_plate"),6));p.getInventory().setItem(4,new ItemStack(ModItems.FIRED_POT));
        check(h,HandCrafting.select(p,P+"copper_still").equals("missing_tools")
            && p.inventoryMenu.getResultSlot().getItem().isEmpty(), "The still requires a hammer");
        var hammer = new ItemStack(ModItems.STONE_HAMMER);
        p.getInventory().setItem(5, hammer);
        check(h,HandCrafting.select(p,P+"copper_still").isEmpty(),"A hammer lets the copper still book prepare six copper plates");
        check(h,HandCrafting.craft(p,P+"copper_still",1,Map.of()).equals("crafted:1")
            && p.getInventory().getItem(5).getDamageValue()==1, "Crafting the still spends one use of the hammer");h.succeed();
    }
    @GameTest public void fullMaltingBrewingDistillingInfusionChainAndSavedProgress(GameTestHelper h){
        var vat=vessel(h,false);heat(h,vat);fill(vat,"germinate");ticks(h,vat,333);
        var saved=vat.saveWithFullMetadata(h.getLevel().registryAccess());var loaded=(BrewingBlockEntity)BlockEntity.loadStatic(vat.getBlockPos(),vat.getBlockState(),saved,h.getLevel().registryAccess());loaded.setLevel(h.getLevel());
        check(h,loaded.progress==333&&loaded.getItem(3).is(BrewingItems.EMMER),"Actual block codec preserves in-progress grain and water");ticks(h,loaded,866);check(h,loaded.getItem(9).isEmpty(),"Reload cannot complete one tick early");ticks(h,loaded,1);
        check(h,loaded.getItem(9).is(BrewingItems.SPROUTED)&&loaded.getItem(10).is(Items.GLASS_BOTTLE)&&loaded.getItem(3).isEmpty()&&loaded.getItem(5).isEmpty(),"Sprouting atomically returns one bottle");
        check(h,dev.primitivesurvival.world.VanillaReplacements.convert(loaded.removeItemNoUpdate(9)).is(BrewingItems.MALT),"Saved sprouted grain migrates directly into malt");
        var wort=process(h,vat,"mash");check(h,wort.is(BrewingItems.WORT),"Malt saccharifies only with heat");var beer=process(h,vat,"beer");check(h,beer.is(BrewingItems.BEER),"Wort ferments to beer");
        var mead=process(h,vat,"mead");check(h,mead.is(BrewingItems.MEAD)&&vat.getItem(10).getCount()==1,"Honey comb and water produce mead and exactly one wax remainder");
        var still=vessel(h,true);heat(h,still);check(h,process(h,still,"distill_emmer_beer").is(BrewingItems.SPIRIT),"Separate copper still distills beer");check(h,process(h,still,"distill_mead").is(BrewingItems.SPIRIT),"Copper still also distills mead");
        var infused=process(h,vat,"infuse_chili_tea");check(h,infused.get(ModComponents.HERBAL_DOSE).herbs().equals(List.of("chili","tea")),"Actual infusion stores both herbs");h.succeed();
    }
    @GameTest public void heatOutputBackpressureAndInvalidWaterNeverConsumeInputs(GameTestHelper h){
        var vat=vessel(h,false);fill(vat,"mash");ticks(h,vat,700);check(h,vat.progress==0&&vat.getItem(3).is(BrewingItems.MALT),"Cold mash waits without consumption");heat(h,vat);ticks(h,vat,200);h.getLevel().setBlock(vat.getBlockPos().below(),Blocks.STONE.defaultBlockState(),3);ticks(h,vat,100);check(h,vat.progress==200,"Lost heat pauses completed work");heat(h,vat);
        vat.setItem(9,new ItemStack(Items.DIRT,64));ticks(h,vat,700);check(h,vat.progress==200&&vat.getItem(3).getCount()==1,"Full/incompatible product stops the whole batch");vat.setItem(9,ItemStack.EMPTY);ticks(h,vat,400);check(h,vat.getItem(9).is(BrewingItems.WORT),"Clearing output resumes once");
        fill(vat,"mead");vat.setItem(10,new ItemStack(Items.GLASS_BOTTLE,64));ticks(h,vat,2500);check(h,vat.getItem(9).isEmpty()&&vat.getItem(3).is(dev.primitivesurvival.bees.Honey.COMB),"Incompatible full remainder slot cannot lose honey comb or water");
        vat.setItem(10,ItemStack.EMPTY);var poison=new ItemStack(Items.POTION);poison.set(DataComponents.POTION_CONTENTS,new PotionContents(Potions.POISON));vat.setItem(5,poison);ticks(h,vat,2500);check(h,vat.progress==0&&vat.getItem(9).isEmpty(),"Poison potion is not water despite sharing its item ID");
        var row=RecipeCatalog.all().get(P+"mead");check(h,!HandCrafting.canPrepare(player(h),RecipeCatalog.resolve(P+"mead",row,true),vat,Set.of(0,1,2,3,4,5,6,7,8),Set.of()),"Recipe-book availability also rejects a loaded non-water potion");h.succeed();
    }
    @GameTest public void allRawHerbalSubsetsHaveNamesAndMixedFamilyEffects(GameTestHelper h){
        var vat=vessel(h,false);int count=0;
        for(var e:RecipeCatalog.all().entrySet())if(e.getKey().startsWith(P+"infuse_")){
            var stack=process(h,vat,e.getKey().substring(P.length()));var dose=stack.get(ModComponents.HERBAL_DOSE);
            check(h,dose!=null&&dose.herbs().size()>=1&&dose.herbs().size()<=6&&!dose.effects().isEmpty(),"Every one-to-six-herb recipe stores its snapshot");
            check(h,stack.getHoverName().getString().contains("("),"Actual item names contain ingredient parentheses");
            check(h,dose.effects().stream().map(HerbalDose.Effect::id).distinct().count()==dose.effects().size(),"Effect IDs never repeat");count++;
        }
        check(h,count==63,"All nonempty subsets of the six herbs are craftable");var mixed=process(h,vat,"infuse_chili_ginseng");check(h,mixed.is(BrewingItems.STIMULANT)&&mixed.get(ModComponents.HERBAL_DOSE).herbs().equals(List.of("chili","ginseng")),"Former stimulant/restorative herbs directly infuse together");h.succeed();
    }
    @GameTest public void ultimateRequiresNetherWartAndPreservesItemSnapshot(GameTestHelper h){
        var p=player(h);var grid=p.inventoryMenu.getCraftSlots();var row=RecipeCatalog.all().get(P+"ultimate");var recipe=RecipeCatalog.resolve(P+"ultimate",row,true);
        for(var cell:RecipeLayout.cells(row,0,recipe.materials()))grid.setItem(cell.slot(),new ItemStack(RecipeCatalog.item(recipe.materials().get(cell.ingredient()).items().iterator().next()),cell.count()));HandCrafting.refresh(p);
        int wart=java.util.stream.IntStream.range(0,9).filter(i->grid.getItem(i).is(Items.NETHER_WART)).findFirst().orElseThrow();
        grid.setItem(wart,ItemStack.EMPTY);
        HandCrafting.refresh(p);
        check(h,p.inventoryMenu.getResultSlot().getItem().is(BrewingItems.STIMULANT)
            && !HandCrafting.craft(p,P+"ultimate",1,Map.of(),false).startsWith("crafted:"),"Six ordinary herbs cannot produce the ultimate potion");
        grid.setItem(wart,new ItemStack(Items.NETHER_WART));
        HandCrafting.refresh(p);
        check(h,HandCrafting.craft(p,P+"ultimate",1,Map.of(),false).equals("crafted:1"),"One spirit and all seven raw herbs directly make the ultimate potion");var ultimate=p.inventoryMenu.getCarried();var dose=ultimate.get(ModComponents.HERBAL_DOSE);check(h,dose!=null&&dose.herbs().equals(BrewingData.ULTIMATE_HERBS)&&dose.effects().size()==7&&dose.effects().stream().anyMatch(e->e.id().equals("minecraft:fire_resistance")&&e.ticks()==1200),"Ultimate retains all seven herbs including Nether wart and its effect");
        var ops=h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);var copy=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,ultimate).getOrThrow()).getOrThrow();check(h,copy.get(ModComponents.HERBAL_DOSE).equals(dose),"Native item codec preserves exact herbs, levels and durations");
        p.inventoryMenu.setCarried(ItemStack.EMPTY);grid.clearContent();var a=new ItemStack(BrewingItems.STIMULANT);a.set(ModComponents.HERBAL_DOSE,BrewingData.dose(List.of("chili","tea","coca")));var b=new ItemStack(BrewingItems.RESTORATIVE);b.set(ModComponents.HERBAL_DOSE,BrewingData.dose(List.of("ginseng","willow","reishi")));grid.setItem(3,a);grid.setItem(5,b);HandCrafting.refresh(p);check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty()&&!HandCrafting.craft(p,P+"ultimate",1,Map.of(),false).startsWith("crafted"),"Even two complete old blends can never be merged into a new medicine");check(h,grid.getItem(3)==a&&grid.getItem(5)==b,"Rejected mixing preserves both stored doses");h.succeed();
    }
    @GameTest public void drinksApplyActualAttributesNativeHealingAndDoNotStack(GameTestHelper h){
        var p=player(h);p.setHealth(10);var drink=new ItemStack(BrewingItems.ULTIMATE);drink.set(ModComponents.HERBAL_DOSE,BrewingData.dose(BrewingData.ULTIMATE_HERBS));
        double speed=p.getAttributeValue(Attributes.MOVEMENT_SPEED),attack=p.getAttributeValue(Attributes.ATTACK_SPEED),damage=p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        var bottle=drink.finishUsingItem(h.getLevel(),p);check(h,bottle.is(Items.GLASS_BOTTLE),"Survival drinking returns the same single empty bottle");
        check(h,Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)-speed*1.15)<.0001&&Math.abs(p.getAttributeValue(Attributes.ATTACK_SPEED)-attack*1.15)<.0001&&p.getAttributeValue(Attributes.ATTACK_DAMAGE)==damage+1,"Ultimate capped bonuses are speed15%, attack speed15%, damage+1");
        check(h,p.hasEffect(MobEffects.FIRE_RESISTANCE),"Nether wart adds fire resistance to the complete dose");
        check(h,p.hasEffect(MobEffects.REGENERATION)&&p.hasEffect(MobEffects.ABSORPTION)&&p.getAbsorptionAmount()==4&&p.hasEffect(BrewingEffects.DELAY),"Native regeneration/absorption and willow apply together");
        var another=new ItemStack(BrewingItems.ULTIMATE);another.set(ModComponents.HERBAL_DOSE,BrewingData.dose(BrewingData.ULTIMATE_HERBS));another.finishUsingItem(h.getLevel(),p);
        check(h,p.getAttributeValue(Attributes.ATTACK_DAMAGE)==damage+1&&p.getAbsorptionAmount()<=4,"Repeated drinks neither duplicate modifiers nor inflate absorption");h.succeed();
    }
    @GameTest public void willowDefersFinalDamageAndMilkReloadReapplicationCannotEraseDebt(GameTestHelper h){
        var p=h.makeMockPlayer(GameType.SURVIVAL);p.addEffect(new MobEffectInstance(BrewingEffects.DELAY,1200));p.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(4);p.setAbsorptionAmount(2);p.hurtServer(h.getLevel(),p.damageSources().magic(),6);
        check(h,p.getHealth()==20&&p.getAbsorptionAmount()==0,"Absorption pays first while exactly four health damage is deferred");
        var debts=p.getAttached(DelayedDamage.DEBTS);check(h,debts!=null&&debts.size()==1&&Math.abs(debts.getFirst().amount()-4)<.001,"Final health damage, not raw incoming damage, is recorded");
        var encoded=DelayedDamage.Debt.CODEC.listOf().encodeStart(net.minecraft.nbt.NbtOps.INSTANCE,debts).getOrThrow();var restored=DelayedDamage.Debt.CODEC.listOf().parse(net.minecraft.nbt.NbtOps.INSTANCE,encoded).getOrThrow();
        p.removeAllEffects();p.setAbsorptionAmount(4);var reload=h.makeMockPlayer(GameType.SURVIVAL);reload.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(4);reload.setAttached(DelayedDamage.DEBTS,restored);reload.setAbsorptionAmount(4);DelayedDamage.tick(reload);check(h,reload.getHealth()==20,"Saved pending debt does not mature early");
        reload.addEffect(new MobEffectInstance(BrewingEffects.DELAY,1200));long now=h.getLevel().getServer().overworld().getGameTime();reload.setAttached(DelayedDamage.DEBTS,List.of(new DelayedDamage.Debt(now,restored.getFirst().amount())));DelayedDamage.tick(reload);
        check(h,reload.getHealth()==16&&reload.getAbsorptionAmount()==4&&reload.getAttached(DelayedDamage.DEBTS).isEmpty(),"Mature debt bypasses new absorption, pays once and cannot be deferred again");DelayedDamage.tick(reload);check(h,reload.getHealth()==16,"Repeated ticks never repay debt twice");
        reload.setAttached(DelayedDamage.DEBTS,List.of(new DelayedDamage.Debt(now,100)));DelayedDamage.tick(reload);check(h,reload.isDeadOrDying(),"Delayed damage can kill; it is never silently forgiven");h.succeed();
    }
    @GameTest public void cultivationHarvestAndNativeReishiIdentity(GameTestHelper h){
        var pos=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(pos.below(),Blocks.DIRT.defaultBlockState(),3);
        var seeds=new ItemStack(BrewingItems.EMMER);var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,seeds);
        var result=seeds.useOn(new net.minecraft.world.item.context.UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos.below()),Direction.UP,pos.below(),false)));
        check(h,result.consumesAction()&&h.getLevel().getBlockState(pos).is(HerbPlants.CROP),"Actual seed BlockItem plants on farmland");
        h.getLevel().setBlock(pos,HerbPlants.CROP.getStateForAge(7),3);var drops=Block.getDrops(h.getLevel().getBlockState(pos),h.getLevel(),pos,null,p,ItemStack.EMPTY);
        check(h,drops.stream().filter(s->s.is(ModItems.PLANT_FIBER)).mapToInt(ItemStack::getCount).sum()==1&&drops.stream().noneMatch(s->s.is(HerbPlants.SEEDS)),"Mature crop guarantees fiber and uses grain for reseeding");
        check(h,BrewingData.data().getAsJsonObject("herbs").getAsJsonObject("reishi").get("item").getAsString().equals("minecraft:shelf_mushroom"),"Reishi uses the existing native block/item ID");h.succeed();
    }
}
