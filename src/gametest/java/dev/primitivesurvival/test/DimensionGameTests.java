package dev.primitivesurvival.test;

import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.carcass.CarcassEntity;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.dimensions.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.piglin.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.phys.*;

public final class DimensionGameTests {
    private static void check(GameTestHelper h,boolean ok,String reason){h.assertTrue(ok,Component.literal(reason));}

    @GameTest public void paleLessonAndGrid(GameTestHelper h) {
        var p=Molar2812GameTests.player(h);
        var lesson=RecipeLessons.NETHER_FLASK;
        var id="primitive_survival:nether_flask";
        int sellers=0;
        for (int i=1;i<=40;i++) {
            var seller=Tribes.TYPES.get("pale_tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);
            seller.setUUID(new UUID(0,i));
            seller.configure(UUID.randomUUID(),"pale",p.blockPosition(),false);
            if (IntStream.range(0,18).anyMatch(slot->RecipeLessons.onTablet(seller.stock().getItem(slot))==lesson)) sellers++;
            seller.discard();
        }
        check(h,sellers==2 && CampMarket.baseValue(lesson.tablet())==30,"One pale seller per 20 buckets, base 30");
        check(h,!RecipeKnowledge.permits(p,id),"Recipe requires reading");
        RecipeLessons.read(p,lesson.tablet());
        var grid=p.inventoryMenu.getCraftSlots();
        grid.setItem(1,new ItemStack(Items.SULFUR));
        grid.setItem(4,new ItemStack(Items.DIAMOND));
        grid.setItem(7,new ItemStack(Minerals.MERCURY_BOTTLE));
        HandCrafting.refresh(p);
        check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"No ordinary sulfur");
        grid.setItem(1,new ItemStack(Items.POTENT_SULFUR));
        HandCrafting.refresh(p);
        check(h,HandCrafting.craft(p,id,1,Map.of(),false).equals("crafted:1") && grid.isEmpty()
            && p.inventoryMenu.getCarried().is(NetherFlask.BOTTLE),"Exact learned recipe");
        p.discard();
        h.succeed();
    }

    @GameTest public void flaskImpactAndRevalidation(GameTestHelper h) {
        var w=h.getLevel();
        var p=Molar2812GameTests.player(h);
        var origin=p.blockPosition().east(3);
        for(int i=0;i<4;i++) {
            var base=origin.south(i*5);
            for(int x=0;x<4;x++) for(int y=0;y<5;y++)
                w.setBlock(base.offset(x,y,0),x==0||x==3||y==0||y==4 ? Blocks.OBSIDIAN.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
            if(i==2) w.setBlockAndUpdate(base.east(),Blocks.STONE.defaultBlockState());
            var hit=base.east().above();
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(NetherFlask.BOTTLE));
            p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
            if (i!=1) {
                p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.TORCH));
                p.getMainHandItem().use(w,p,InteractionHand.MAIN_HAND);
                check(h,p.getMainHandItem().is(NetherFlask.LIT),"Offhand ignition");
            }
            p.getMainHandItem().use(w,p,InteractionHand.MAIN_HAND);
            check(h,p.getMainHandItem().isEmpty(),"Thrown flask consumed");
            var projectile=w.getEntitiesOfClass(NetherFlask.class,p.getBoundingBox().inflate(2)).getFirst();
            projectile.setPos(Vec3.atBottomCenterOf(hit).add(0,.6,0));
            projectile.setDeltaMovement(0,-1,0);
            projectile.tick();
            check(h,projectile.isRemoved() && w.getBlockState(hit).is(NetherFlask.FLAME)==(i==0||i==3),"Impact "+i);
            if (i==3) w.removeBlock(base.above(2),false);
        }
        h.runAfterDelay(13,()->{
            check(h,w.getBlockState(origin.offset(1,1,0)).is(Blocks.NETHER_PORTAL),"Complete frame");
            for (int i=1;i<4;i++) check(h,w.isEmptyBlock(origin.offset(1,1,5*i)),"No flame after invalid impact "+i);
            p.discard();
            h.succeed();
        });
    }

    @GameTest public void piglinEscrowDeathAndReload(GameTestHelper h) {
        var w=h.getLevel();
        var p=Molar2812GameTests.player(h);
        for(var type:List.of(EntityTypes.PIGLIN,EntityTypes.PIGLIN_BRUTE)) {
            var pig=type.create(w,EntitySpawnReason.COMMAND);
            pig.setPos(p.position().add(1,0,0));
            w.addFreshEntity(pig);
            var npc=(PiglinMarket.Partner)pig;
            p.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
            check(h,!npc.tradeAllowed(p),"Unarmored player");
            p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.GOLDEN_HELMET));
            check(h,npc.tradeAllowed(p),"Neutral gold wearer");
            var stock=npc.stock();
            int n=0;
            for (int i=0;i<18;i++) if(!stock.getItem(i).isEmpty()) {
                n++;
                check(h,PiglinMarket.candidates().contains(stock.getItem(i).getItem()),"Exclusive goods");
            }
            check(h,n>=5 && n<=9,"Individual stock bounds");
            var menu=new TradeMenu(1,p.getInventory(),npc);
            p.containerMenu=menu;
            var sale=stock.getItem(0).copy();
            menu.quickMoveStack(p,TradeMenu.NPC_START);
            var pending=(PiglinMarket.Partner)Mercenary288Cases.reload(pig);
            check(h,pending.stock().countItem(sale.getItem())==sale.getCount(),"Autosave retains unsold escrow");
            pending.entity().discard();
            menu.give.setItem(0,new ItemStack(Items.DIAMOND,4));
            check(h,menu.clickMenuButton(p,0) && stock.countItem(sale.getItem())==0,"Paid finite sale");
            p.closeContainer();
            var copy=(PiglinMarket.Partner)Mercenary288Cases.reload(pig);
            check(h,IntStream.range(0,18).allMatch(i->ItemStack.matches(stock.getItem(i),copy.stock().getItem(i)))
                && copy.primitive$inventory().savings.countItem(Items.DIAMOND)==4,"NBT preserves exact balance");
            copy.entity().discard();
            var held=new ItemStack(Items.GOLDEN_AXE);
            held.setDamageValue(7);
            pig.setItemSlot(EquipmentSlot.MAINHAND,held.copy());
            var left=stock.getItem(1).copy();
            var paused=new TradeMenu(2,p.getInventory(),npc);
            p.containerMenu=paused;
            paused.quickMoveStack(p,TradeMenu.NPC_START+1);
            PiglinMarket.anger(w,p,pig.getBoundingBox(),false);
            check(h,!npc.tradeAllowed(p),"Crime overrides gold");
            pig.hurtServer(w,pig.damageSources().genericKill(),10000);
            var bodies=w.getEntitiesOfClass(CarcassEntity.class,pig.getBoundingBox().inflate(2),c->pig.getUUID().equals(c.source()));
            check(h,bodies.size()==1,"Exactly one corpse");
            var body=Mercenary288Cases.reload(bodies.getFirst());
            check(h,body.humanoid() && ItemStack.matches(body.getItem(0),held) && body.countItem(sale.getItem())==0
                && body.countItem(left.getItem())==left.getCount() && body.countItem(Items.DIAMOND)==4 && stock.isEmpty(),"Actual remaining property");
            bodies.getFirst().discard();
            pig.discard();
        }
        p.discard();
        h.succeed();
    }

    @GameTest public void nativeWartAndEyes(GameTestHelper h) {
        var p=Molar2812GameTests.player(h);
        var w=h.getLevel();
        check(h,PiglinMarket.candidates().size()==18 && PiglinMarket.candidates().stream().allMatch(i->PiglinMarket.price(new ItemStack(i))>0),"Positive catalog");
        for (var item:List.of(Items.IRON_INGOT,Items.COPPER_INGOT,Minerals.MERCURY_BOTTLE,Minerals.BRONZE_NUGGET,Items.ENDER_PEARL))
            check(h,PiglinMarket.price(new ItemStack(item))==0,"Unpriced "+item);
        check(h,PiglinMarket.price(new ItemStack(Items.NETHER_WART))==CampMarket.baseValue(new ItemStack(BrewingItems.CHILI)),"Herb parity");
        var farm=p.blockPosition().east(2);
        w.setBlockAndUpdate(farm.below(),Blocks.SOUL_SAND.defaultBlockState());
        check(h,Blocks.NETHER_WART.defaultBlockState().canSurvive(w,farm),"Native soil");
        var grid=p.inventoryMenu.getCraftSlots();
        grid.setItem(3,new ItemStack(BrewingItems.SPIRIT));
        grid.setItem(6,new ItemStack(Items.NETHER_WART));
        HandCrafting.refresh(p);
        check(h,HandCrafting.craft(p,"primitive_survival:brewing/nether_wart",1,Map.of(),false).equals("crafted:1"),"Spirit and wart");
        p.inventoryMenu.getCarried().finishUsingItem(w,p);
        check(h,p.hasEffect(MobEffects.FIRE_RESISTANCE) && p.getEffect(MobEffects.FIRE_RESISTANCE).getDuration()==1200,"Actual drink");
        p.inventoryMenu.setCarried(ItemStack.EMPTY);
        grid.setItem(4,new ItemStack(Items.BLAZE_ROD));
        HandCrafting.refresh(p);
        check(h,HandCrafting.craft(p,"primitive_survival:blaze_powder",1,Map.of(),false).equals("crafted:1") && p.inventoryMenu.getCarried().getCount()==2,"Two powder");
        grid.setItem(1,p.inventoryMenu.getCarried().split(1));
        p.inventoryMenu.setCarried(ItemStack.EMPTY);
        grid.setItem(5,new ItemStack(Items.ENDER_PEARL));
        HandCrafting.refresh(p);
        check(h,HandCrafting.craft(p,"primitive_survival:ender_eye",1,Map.of(),false).equals("crafted:1")
            && p.inventoryMenu.getCarried().is(Items.ENDER_EYE),"Native eye");
        p.discard();
        h.succeed();
    }

    @GameTest public void dimensionRulesAndProperty(GameTestHelper h) {
        var w=h.getLevel();
        check(h,DimensionStructures.allowed(BuiltinStructures.STRONGHOLD,Level.OVERWORLD) &&
            !DimensionStructures.allowed(BuiltinStructures.VILLAGE_PLAINS,Level.OVERWORLD),"Only ruins");
        var pos=h.absolutePos(new BlockPos(3,200,2));
        DimensionStructures.place(BuiltinStructures.FORTRESS,()->DimensionStructures.record(w,pos,Blocks.NETHER_BRICKS.defaultBlockState()));
        check(h,DimensionStructures.owned(w.getChunkAt(pos),pos) && !DimensionStructures.owned(w.getChunkAt(pos),pos.above()),"Only actual writes");
        DimensionStructures.forget(w.getChunkAt(pos),pos);
        check(h,!DimensionStructures.owned(w.getChunkAt(pos),pos),"Unowned replacement");
        for(var type:List.of(EntityTypes.ZOMBIFIED_PIGLIN,EntityTypes.ZOGLIN,EntityTypes.WITHER,EntityTypes.SNIFFER,EntityTypes.SHULKER,EntityTypes.ENDER_DRAGON,EntityTypes.HAPPY_GHAST))
            check(h,type.create(w,EntitySpawnReason.STRUCTURE)==null && type.create(w,EntitySpawnReason.SPAWNER)==null,"Special spawn blocked "+type);
        h.succeed();
    }
}
