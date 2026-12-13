package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;

public final class LightingGameTests {
    private static final String P="primitive_survival:";
    private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);p.getInventory().clearContent();return p;}
    private static int count(ServerPlayer p,Item item){return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    private static boolean layout(String id,net.minecraft.world.Container grid){var row=RecipeCatalog.all().get(P+id);return RecipeLayout.forGrid(row,RecipeCatalog.resolve(P+id,row,true),grid)!=null;}
    @GameTest public void bookTorchChoosesAvailableMethodsInExplicitPriority(GameTestHelper h){
        check(h,RecipeCatalog.bookVariants(P+"torch").equals(List.of(P+"light_torch_torch",P+"light_torch_ember",P+"torch")),"Data owns the requested three-method order");
        for(int option=0;option<3;option++){
            var p=player(h);var source=new ItemStack(Torches.ITEM);Torches.start(source);long deadline=source.get(ModComponents.TORCH_DEADLINE);
            p.getInventory().setItem(0,new ItemStack(ModItems.BRANCH));p.getInventory().setItem(1,new ItemStack(ModItems.ROPE));p.getInventory().setItem(2,new ItemStack(ModItems.RESIN));p.getInventory().setItem(3,new ItemStack(ModItems.EMBER));
            if(option<2)p.getInventory().setItem(4,new ItemStack(ModItems.UNLIT_TORCH));if(option==0)p.getInventory().setItem(5,source);
            check(h,HandCrafting.select(p,P+"torch").isEmpty(),"Grouped icon auto-fills the available method "+option);
            String expected=P+(option==0?"light_torch_torch":option==1?"light_torch_ember":"torch");
            check(h,HandCrafting.selected(p).equals(expected)&&RecipeCatalog.bookGroup(expected).equals(P+"torch"),"Actual server selection uses priority "+option);
            check(h,HandCrafting.craft(p,expected,1,Map.of()).equals("crafted:1"),"Selected method actually crafts "+option);
            check(h,count(p,Torches.ITEM)==(option==0?2:1),"Exactly one lit torch is added");
            check(h,count(p,ModItems.EMBER)==(option==0?1:0),"Ember is spent only by the ember/new methods");
            check(h,count(p,ModItems.BRANCH)==(option<2?1:0)&&count(p,ModItems.ROPE)==(option<2?1:0)&&count(p,ModItems.RESIN)==(option<2?1:0),"Fresh materials are used only for new manufacture");
            if(option==0)check(h,p.getInventory().getItem(5).get(ModComponents.TORCH_DEADLINE)==deadline&&p.getInventory().getItem(5).getDamageValue()==0,"Source torch keeps deadline and receives no crafting wear");
        }
        long icons=RecipeCatalog.bookEntries().filter(e->e.getValue().getAsJsonObject("result").get("item").getAsString().equals(P+"torch")&&RecipeCatalog.bookGroup(e.getKey()).equals(e.getKey())).count();
        check(h,icons==1,"Only one lit primitive torch icon survives grouping");h.succeed();
    }
    @GameTest public void lanternRecipeAcceptsBothRopeSidesAndBedUsesTopCorners(GameTestHelper h){
        for(int side:new int[]{3,5}){var grid=new SimpleContainer(9);for(int i:new int[]{0,1,2,6,7,8})grid.setItem(i,new ItemStack(Minerals.BRONZE_NUGGET));grid.setItem(4,new ItemStack(Items.GLASS_BOTTLE));grid.setItem(side,new ItemStack(ModItems.ROPE));check(h,layout("bronze_lantern",grid),"Six bronze, protected bottle center, rope on either side");grid.setItem(4,ItemStack.EMPTY);check(h,!layout("bronze_lantern",grid),"Protective glass is mandatory");}
        var row=RecipeCatalog.all().get(P+"bed");var recipe=RecipeCatalog.resolve(P+"bed",row,true);var grid=new SimpleContainer(9);
        for(var cell:RecipeLayout.cells(row,0,recipe.materials()))grid.setItem(cell.slot(),new ItemStack(RecipeCatalog.item(recipe.materials().get(cell.ingredient()).items().stream().sorted().findFirst().orElseThrow()),cell.count()));
        check(h,grid.getItem(0).is(ModItems.ROPE)&&grid.getItem(2).is(ModItems.ROPE)&&layout("bed",grid),"Bed ropes occupy human slots1 and3");grid.setItem(1,grid.removeItemNoUpdate(0));check(h,!layout("bed",grid),"Old rope position is no longer a bed pattern");h.succeed();
    }
    @GameTest public void lanternPartialRefillAndIgnitionPreserveBodyAndState(GameTestHelper h){
        var p=player(h);long now=dev.primitivesurvival.fire.LightingClock.now();var original=new ItemStack(Lanterns.ITEM);original.set(DataComponents.CUSTOM_NAME,Component.literal("Reusable lamp"));original.set(ModComponents.LANTERN_FUEL,LightingRules.lanternLifetime()-1);
        check(h,RecipeCatalog.bookEntries().noneMatch(e->e.getKey().equals(P+"lantern_refuel"))
            && !RecipeCatalog.bookVariants(P+"bronze_lantern").contains(P+"lantern_refuel")
            && RecipeCatalog.bookVariants(P+"stone_lamp").contains(P+"stone_lamp_refuel"),
            "Bronze refill is hidden from all book cards and the stone lamp refill remains listed");
        p.inventoryMenu.getCraftSlots().setItem(8,original);p.inventoryMenu.getCraftSlots().setItem(0,new ItemStack(ModItems.RESIN,2));HandCrafting.refresh(p);
        check(h,HandCrafting.selected(p).equals(P+"lantern_refuel")&&HandCrafting.craft(p,P+"lantern_refuel",1,Map.of(),false).equals("crafted:1"),"Owning the lantern is sufficient to refill it even without a tablet lesson");
        var full=p.inventoryMenu.getCarried();check(h,Lanterns.remaining(full,now)==LightingRules.lanternLifetime()&&!Lanterns.burning(full,now)&&full.getHoverName().getString().equals("Reusable lamp")&&p.inventoryMenu.getCraftSlots().getItem(0).getCount()==1,"One resin fills an unlit lamp and preserves its name");
        p.inventoryMenu.setCarried(ItemStack.EMPTY);p.inventoryMenu.getCraftSlots().setItem(8,full);HandCrafting.refresh(p);check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"A full lamp cannot consume another resin");
        RecipeKnowledge.learn(p,RecipeLessons.LANTERN);
        p.inventoryMenu.getCraftSlots().setItem(0,new ItemStack(ModItems.EMBER));HandCrafting.refresh(p);check(h,HandCrafting.craft(p,P+"light_lantern_ember",1,Map.of(),false).equals("crafted:1"),"A filled lamp lights with one ember");
        var lit=p.inventoryMenu.getCarried();long litNow=dev.primitivesurvival.fire.LightingClock.now();check(h,Lanterns.burning(lit,litNow)&&lit.getHoverName().getString().equals("Reusable lamp"),"Ignition preserves reusable body and its components");
        var topped=Lanterns.refill(lit,litNow);check(h,topped.get(ModComponents.LANTERN_DEADLINE)==litNow+LightingRules.lanternLifetime()&&Lanterns.percent(topped,litNow)==100,"Refilling a lit lamp renews full fuel without extinguishing");
        Lanterns.tick(topped,litNow+LightingRules.lanternLifetime());check(h,topped.is(Lanterns.ITEM)&&Lanterns.remaining(topped,litNow+LightingRules.lanternLifetime())==0&&!topped.has(ModComponents.LANTERN_DEADLINE),"Expired lamp body remains reusable");
        check(h,LightingRules.lanternLifetime()==2*Torches.LIFETIME_MILLIS&&LightingRules.lanternLight()>LightingRules.torchLight(),"Forty minutes and brighter held light are data-driven");h.succeed();
    }
    @GameTest public void placedLanternSavesLoadsDropsAndExpiresWithoutLosingBody(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);
        long now=dev.primitivesurvival.fire.LightingClock.now();var lit=Lanterns.ignite(Lanterns.refill(new ItemStack(Lanterns.ITEM),now),now);p.setItemInHand(InteractionHand.MAIN_HAND,lit);
        var hit=new BlockHitResult(Vec3.atCenterOf(at.below()),Direction.UP,at.below(),false);check(h,((BlockItem)Lanterns.ITEM).useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,hit)).consumesAction(),"Native block-item placement succeeds");
        var be=(Lanterns.LanternEntity)h.getLevel().getBlockEntity(at);check(h,be!=null&&be.getBlockState().getValue(Lanterns.LIT)&&be.deadline==now+LightingRules.lanternLifetime(),"Placement copies exact persistent fuel components and lights state");
        var tag=be.saveWithFullMetadata(h.getLevel().registryAccess());var loaded=(Lanterns.LanternEntity)BlockEntity.loadStatic(at,be.getBlockState(),tag,h.getLevel().registryAccess());loaded.setLevel(h.getLevel());
        check(h,loaded.deadline==be.deadline&&loaded.fuel==be.fuel,"Native block-entity save/load retains deadline and stored fuel");
        var drops=Block.getDrops(be.getBlockState(),h.getLevel(),at,be);check(h,drops.size()==1&&drops.getFirst().is(Lanterns.ITEM)&&drops.getFirst().get(ModComponents.LANTERN_DEADLINE)==be.deadline,"Native loot returns one body with exact remaining lifetime");
        be.deadline=now-1;be.updateLight();check(h,h.getLevel().getBlockState(at).is(Lanterns.BLOCK)&&!h.getLevel().getBlockState(at).getValue(Lanterns.LIT)&&be.fuel==0,"Placed body survives exhaustion and ceases emitting light");h.succeed();
    }
    @GameTest public void torchesCannotPlaceAndBronzeFragmentsConserveMetal(GameTestHelper h){
        check(h,!(Torches.ITEM instanceof BlockItem),"Primitive torch is a held item and cannot place a block");
        var p=player(h);var at=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Torches.ITEM));
        Torches.ITEM.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at.below()),Direction.UP,at.below(),false)));check(h,h.getLevel().getBlockState(at).isAir(),"Actual primitive torch use places nothing");
        p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Minerals.BRONZE_INGOT));p.getInventory().setItem(1,new ItemStack(ModItems.STONE_HAMMER));p.getInventory().setItem(2,new ItemStack(Items.IRON_AXE));check(h,HandCrafting.select(p,P+"bronze_nuggets").isEmpty()&&HandCrafting.craft(p,P+"bronze_nuggets",1,Map.of()).equals("crafted:1"),"Bronze ingot can be cut with iron axe and hammered into fragments");check(h,count(p,Minerals.BRONZE_NUGGET)==9&&count(p,Minerals.BRONZE_INGOT)==0&&p.getInventory().getItem(1).getDamageValue()==1&&p.getInventory().getItem(2).getDamageValue()==1,"One ingot produces nine fragments and wears both tools");h.succeed();
    }
    @GameTest public void naturalGeologyRemovesRawStorageButDoesNotMigratePlacedStorage(GameTestHelper h){
        var world=h.getLevel();var origin=h.absolutePos(new BlockPos(1,5,1));int x0=Math.floorDiv(origin.getX(),16)*16,z0=Math.floorDiv(origin.getZ(),16)*16,y=origin.getY();
        var types=List.of(Blocks.RAW_IRON_BLOCK,Blocks.RAW_COPPER_BLOCK,Blocks.RAW_GOLD_BLOCK);var positions=new ArrayList<BlockPos>();
        for(int x=x0;x<x0+16;x++)for(int z=z0;z<z0+16;z++)world.setBlock(new BlockPos(x,y+3,z),Blocks.STONE.defaultBlockState(),2);
        for(int i=0;i<types.size();i++){var at=new BlockPos(x0+3+i,y,z0+3);positions.add(at);world.setBlock(at,types.get(i).defaultBlockState(),2);}
        new dev.primitivesurvival.world.Geology.GeologyFeature().place(world,world.getChunkSource().getGenerator(),net.minecraft.util.RandomSource.create(1),new BlockPos(x0,y,z0));
        for(var at:positions)check(h,types.stream().noneMatch(b->world.getBlockState(at).is(b)),"Natural feature replaces raw-metal storage with its existing host rock");
        for(int i=0;i<types.size();i++)world.setBlock(positions.get(i),types.get(i).defaultBlockState(),3);
        h.runAfterDelay(3,()->{for(int i=0;i<types.size();i++)check(h,world.getBlockState(positions.get(i)).is(types.get(i)),"Placed storage is untouched by normal ticks or block migration");h.succeed();});
    }
}
