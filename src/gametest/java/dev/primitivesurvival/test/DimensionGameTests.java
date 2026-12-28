package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.fire.FireBottle;
import dev.primitivesurvival.fire.HeldFireWater;
import dev.primitivesurvival.world.*;
import dev.primitivesurvival.fire.ThrownBottle;
import dev.primitivesurvival.fire.LightingClock;
import dev.primitivesurvival.fire.Torches;
import static dev.primitivesurvival.ModComponents.BOTTLE_DEADLINE;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.carcass.CarcassEntity;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.combat.MetalWeapons;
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

    @GameTest(maxTicks=630) public void overworldSoulFireNaturallyExpires(GameTestHelper h) {
        var w=h.getLevel();
        var sand=h.absolutePos(new BlockPos(1,3,1));
        var soil=sand.east(2);
        w.setBlockAndUpdate(sand.below(),Blocks.SOUL_SAND.defaultBlockState());
        w.setBlockAndUpdate(soil.below(),Blocks.SOUL_SOIL.defaultBlockState());
        for(var pos:List.of(sand,soil)) w.setBlockAndUpdate(pos,Blocks.SOUL_FIRE.defaultBlockState());
        h.runAtTickTime(590,()->{
            for(var pos:List.of(sand,soil)) check(h,w.getBlockState(pos).is(Blocks.SOUL_FIRE),"Soul fire lasts until deadline");
        });
        h.runAtTickTime(610,()->{
            for(var pos:List.of(sand,soil)) check(h,w.isEmptyBlock(pos),"Scheduled expiry without intervention");
            h.succeed();
        });
    }

    @GameTest public void survivalRedstonePlacementAndInventory(GameTestHelper h) {
        var p=Molar2812GameTests.player(h);
        var w=h.getLevel();
        var base=h.absolutePos(new BlockPos(2,3,2));
        w.setBlockAndUpdate(base,Blocks.STONE.defaultBlockState());
        var hit=new BlockHitResult(Vec3.atCenterOf(base).add(0,.5,0),Direction.UP,base,false);
        p.setGameMode(GameType.SURVIVAL);
        for(var hand:InteractionHand.values()) for(var item:List.of(Items.REDSTONE,Items.REDSTONE_BLOCK,
                Items.REDSTONE_TORCH,Items.REPEATER,Items.COMPARATOR,Items.PISTON,Items.STICKY_PISTON,
                Items.OBSERVER,Items.DROPPER,Items.DISPENSER,Items.REDSTONE_LAMP,Items.LEVER,
                Items.OAK_BUTTON,Items.STONE_PRESSURE_PLATE,Items.LIGHT_WEIGHTED_PRESSURE_PLATE,
                Items.IRON_DOOR,Items.IRON_TRAPDOOR,Items.HOPPER,Items.CRAFTER)) {
            p.setItemInHand(hand,new ItemStack(item,2));
            var result=p.gameMode.useItemOn(p,w,p.getItemInHand(hand),hand,hit);
            check(h,result==InteractionResult.FAIL && w.isEmptyBlock(base.above())
                && p.getItemInHand(hand).is(item) && p.getItemInHand(hand).getCount()==2,"Blocked without consumption "+item+" "+hand);
        }
        check(h,RecipeCatalog.all().values().stream().noneMatch(row->EraTechnology.deviceOutput(
            RecipeCatalog.item(row.getAsJsonObject("result").get("item").getAsString()))),"No circuit recipes");
        var hand=InteractionHand.MAIN_HAND;
        p.setItemInHand(hand,new ItemStack(Items.OAK_DOOR));
        p.gameMode.useItemOn(p,w,p.getItemInHand(hand),hand,hit);
        check(h,w.getBlockState(base.above()).is(Blocks.OAK_DOOR),"Manual wooden doors still work");
        w.removeBlock(base.above(),false);
        // GameTest players report the game type passed at creation for their entire lifetime.
        var creative=(net.minecraft.server.level.ServerPlayer)h.makeMockServerPlayer(GameType.CREATIVE);
        new net.minecraft.server.network.ServerGamePacketListenerImpl(w.getServer(),
            new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),creative,
            net.minecraft.server.network.CommonListenerCookie.createInitial(creative.getGameProfile(),false));
        creative.setItemInHand(hand,new ItemStack(Items.REDSTONE));
        creative.getItemInHand(hand).useOn(new net.minecraft.world.item.context.UseOnContext(creative,hand,hit));
        check(h,w.getBlockState(base.above()).is(Blocks.REDSTONE_WIRE),"Creative circuits still work");
        h.succeed();
    }

    @GameTest public void flaskFinishAndGoldTrade(GameTestHelper h) {
        for(var item:List.of(NetherFlask.BOTTLE,NetherFlask.LIT)){
            var stack=new ItemStack(item);
            check(h,stack.getRarity()==Rarity.EPIC && stack.hasFoil() && stack.getMaxStackSize()==1,"Both bottle finishes");
        }
        for(var entry:Map.of(MetalWeapons.goldAxe(),27,MetalWeapons.goldSword(),27,MetalWeapons.goldSpear(),9).entrySet()){
            var stack=new ItemStack(entry.getKey());
            check(h,CampMarket.baseValue(stack)==entry.getValue() && PiglinMarket.price(stack)==entry.getValue(),"Gold tool payment "+stack);
            check(h,!PiglinMarket.candidates().contains(entry.getKey()),"No new stock "+stack);
        }
        h.succeed();
    }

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

    @GameTest public void carriedFlaskIgnition(GameTestHelper h) {
        var p=Molar2812GameTests.player(h);
        var w=h.getLevel();
        var bag=p.getInventory();
        var pouch=dev.primitivesurvival.storage.MaterialPouch.get(p);
        var main=InteractionHand.MAIN_HAND;
        var off=InteractionHand.OFF_HAND;
        var spent=new ItemStack(dev.primitivesurvival.ModItems.EMBER);
        spent.set(dev.primitivesurvival.ModComponents.EMBER_DEADLINE,w.getGameTime());
        bag.setItem(9,spent);
        bag.setItem(10,new ItemStack(dev.primitivesurvival.fire.Lanterns.ITEM));
        check(h,dev.primitivesurvival.fire.Campfires.ignitionSource(p,main).isEmpty(),"Cold lamp and expired ember ignored");
        bag.setItem(35,new ItemStack(Items.TORCH,3));
        p.setItemInHand(main,new ItemStack(NetherFlask.BOTTLE));
        p.getMainHandItem().use(w,p,main);
        check(h,p.getMainHandItem().is(NetherFlask.LIT) && bag.getItem(35).getCount()==3 && spent.getCount()==1,"Last inventory slot lights without consuming torch");
        check(h,w.getEntitiesOfClass(NetherFlask.class,p.getBoundingBox().inflate(2)).isEmpty(),"First use only lights");
        p.getMainHandItem().use(w,p,main);
        var thrown=w.getEntitiesOfClass(NetherFlask.class,p.getBoundingBox().inflate(2));
        check(h,thrown.size()==1 && thrown.getFirst().getItem().is(NetherFlask.LIT) && p.getMainHandItem().isEmpty(),"Second use throws with ignition still carried");
        thrown.getFirst().discard();
        bag.setItem(35,ItemStack.EMPTY);
        var ember=new ItemStack(dev.primitivesurvival.ModItems.EMBER);
        dev.primitivesurvival.Embers.resume(ember,w);
        bag.setItem(17,ember);
        p.setItemInHand(off,new ItemStack(NetherFlask.BOTTLE));
        p.getOffhandItem().use(w,p,off);
        check(h,p.getOffhandItem().is(NetherFlask.LIT) && bag.getItem(17).isEmpty() && !spent.isEmpty(),"Offhand bottle consumes only the live inventory ember");
        p.setItemInHand(off,ItemStack.EMPTY);
        long now=dev.primitivesurvival.fire.LightingClock.now();
        var lamp=dev.primitivesurvival.fire.Lanterns.ignite(dev.primitivesurvival.fire.Lanterns.refill(bag.getItem(10),now),now);
        bag.setItem(5,lamp);
        p.setItemInHand(main,new ItemStack(NetherFlask.BOTTLE));
        p.getMainHandItem().use(w,p,main);
        check(h,p.getMainHandItem().is(NetherFlask.LIT) && dev.primitivesurvival.fire.Lanterns.burning(bag.getItem(5),now),"Hotbar lamp remains lit");
        bag.setItem(5,ItemStack.EMPTY);
        var reserve=new ItemStack(dev.primitivesurvival.ModItems.EMBER);
        dev.primitivesurvival.Embers.resume(reserve,w);
        pouch.setItem(1,reserve);
        p.setItemInHand(main,new ItemStack(NetherFlask.BOTTLE));
        p.getMainHandItem().use(w,p,main);
        check(h,p.getMainHandItem().is(NetherFlask.LIT) && pouch.getItem(1).isEmpty(),"Pouch source charged once");
        p.discard();
        h.succeed();
    }

    @GameTest public void bottleBurnTime(GameTestHelper h) {
        var w=h.getLevel();
        var p=Molar2812GameTests.player(h);
        var hand=InteractionHand.MAIN_HAND;
        var now=LightingClock.now();
        var pad=p.blockPosition().east(4);
        w.setBlockAndUpdate(pad.below(),Blocks.OBSIDIAN.defaultBlockState());
        for(boolean soul:List.of(false,true)) {
            Item cold=soul ? NetherFlask.BOTTLE : FireBottle.BOTTLE;
            Item lit=soul ? NetherFlask.LIT : FireBottle.LIT;
            var stack=new ItemStack(cold);
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Test"));
            p.setItemInHand(hand,stack);
            ThrownBottle.light(w,p,hand);
            var burning=p.getMainHandItem();
            check(h,burning.is(lit) && burning.get(BOTTLE_DEADLINE)==now+120000,"Two minutes from ignition");
            var moved=burning.copy();
            check(h,Torches.tick(moved,now+119950)==moved && moved.is(lit),"Still lit at tick 2399");
            var out=Torches.tick(moved,now+120000);
            check(h,out.is(cold) && !out.has(BOTTLE_DEADLINE) && out.getHoverName().getString().equals("Test"),"Expires at tick 2400, preserves name");
            var legacy=Torches.tick(new ItemStack(lit),now);
            check(h,Torches.tick(legacy,now+5000).get(BOTTLE_DEADLINE)==now+120000,"Legacy bottle starts once");
            p.setItemInHand(hand,out);
            ThrownBottle.light(w,p,hand);
            check(h,p.getMainHandItem().is(lit) && p.getMainHandItem().get(BOTTLE_DEADLINE)==now+120000,"Relight expired bottle");
            moved.set(BOTTLE_DEADLINE,now);
            ThrownBottle shot=soul ? new NetherFlask(w,p,moved) : new FireBottle(w,p,moved);
            shot.setPos(Vec3.atCenterOf(pad));
            shot.setDeltaMovement(0,-1,0);
            shot.tick();
            check(h,shot.isRemoved() && w.isEmptyBlock(pad),"No ignition from expired projectile");
            p.setItemInHand(hand,moved);
            moved.use(w,p,hand);
            check(h,p.getMainHandItem().is(cold),"Expired stack cannot throw as lit");
        }
        p.discard();
        h.succeed();
    }

    @GameTest public void fireBottleRecipes(GameTestHelper h) {
        var p=Molar2812GameTests.player(h);
        var grid=p.inventoryMenu.getCraftSlots();
        for (boolean fat:List.of(false,true)) {
            var id=fat ? "primitive_survival:fire_bottle_fat" : "primitive_survival:fire_bottle";
            grid.setItem(1,new ItemStack(ModItems.ROPE));
            grid.setItem(4,new ItemStack(fat ? Items.GLASS_BOTTLE : BrewingItems.SPIRIT));
            if (fat) for(int i:List.of(0,2,3,5,6,7)) grid.setItem(i,new ItemStack(ModItems.ANIMAL_FAT));
            else grid.setItem(8,new ItemStack(ModItems.ANIMAL_FAT));
            HandCrafting.refresh(p);
            check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"Reject mismatched grid "+id);
            grid.setItem(8,fat ? new ItemStack(ModItems.ANIMAL_FAT) : ItemStack.EMPTY);
            HandCrafting.refresh(p);
            check(h,HandCrafting.craft(p,id,1,Map.of(),false).equals("crafted:1") && grid.isEmpty()
                && p.inventoryMenu.getCarried().is(FireBottle.BOTTLE),"Ordinary grid "+id);
            p.inventoryMenu.setCarried(ItemStack.EMPTY);
        }
        p.discard();
        h.succeed();
    }

    @GameTest public void nativeFireOnModTrees(GameTestHelper h) {
        var w=h.getLevel();
        var wood=h.absolutePos(new BlockPos(1,160,1));
        var furnacePos=wood.west(2);
        w.setBlockAndUpdate(furnacePos,Blocks.FURNACE.defaultBlockState());
        var furnace=(dev.primitivesurvival.furnace.FurnaceAccess)w.getBlockEntity(furnacePos);
        var fire=net.fabricmc.fabric.api.registry.FlammableBlockRegistry.getDefaultInstance();
        var logs=List.of(Yews.LOG,Pines.LOG,HerbPlants.WILLOW_LOG,HerbTrees.COCA_LOG,HerbTrees.TEA_LOG);
        var leaves=List.of(Yews.LEAVES,Pines.LEAVES,HerbPlants.WILLOW_LEAVES,HerbTrees.COCA_LEAVES,HerbTrees.TEA_LEAVES);
        var planks=List.of(Yews.PLANKS,Pines.PLANKS,Yews.WILLOW_PLANKS,HerbTrees.TEA_PLANKS,HerbTrees.COCA_PLANKS);
        var materials=new ArrayList<Block>(logs);
        materials.addAll(WoodStripping.STRIPPED.values());
        materials.addAll(planks);
        materials.addAll(leaves);
        check(h,materials.size()==19,"Five logs, four stripped logs, five planks and five leaves");
        for(var block:materials){
            var nativeBlock=leaves.contains(block)?Blocks.OAK_LEAVES:planks.contains(block)?Blocks.OAK_PLANKS:Blocks.OAK_LOG;
            var odds=fire.get(block);
            var expected=fire.get(nativeBlock);
            check(h,odds!=null && odds.getIgniteOdds()==expected.getIgniteOdds()
                && odds.getBurnOdds()==expected.getBurnOdds(),"Vanilla fire behavior for "+block);
            if(!leaves.contains(block))check(h,furnace.primitive$duration(w,new ItemStack(block))==300,"300 ticks for "+block);
            w.setBlockAndUpdate(wood,block.defaultBlockState());
            var side=wood.east();
            var flame=BaseFireBlock.getState(w,side);
            check(h,flame.canSurvive(w,side)&&flame.getValue(FireBlock.PROPERTY_BY_DIRECTION.get(Direction.WEST)),
                "Side flame has actual support from "+block);
        }
        w.removeBlock(wood,false);
        w.removeBlock(furnacePos,false);
        h.succeed();
    }

    @GameTest public void bottleWaterExtinguishes(GameTestHelper h) {
        var w=h.getLevel();
        var p=Molar2812GameTests.player(h);
        var water=p.blockPosition().east();
        w.setBlockAndUpdate(water,Blocks.WATER.defaultBlockState());
        for(boolean nether:List.of(false,true)){
            var cold=nether?NetherFlask.BOTTLE:FireBottle.BOTTLE;
            var lit=nether?NetherFlask.LIT:FireBottle.LIT;
            var hot=new ItemStack(lit);
            hot.set(BOTTLE_DEADLINE,LightingClock.now()+8000);
            hot.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Wick"));
            for(var hand:InteractionHand.values()){
                p.setItemInHand(hand,hot.copy());
                check(h,HeldFireWater.douse(p,hand,Vec3.atCenterOf(water)),"Wet wick, "+hand);
                var out=p.getItemInHand(hand);
                check(h,out.is(cold)&&!out.has(BOTTLE_DEADLINE)&&out.getHoverName().getString().equals("Wick"),"Doused without loss");
            }
            var at=Vec3.atCenterOf(water);
            var drop=new net.minecraft.world.entity.item.ItemEntity(w,at.x,at.y,at.z,hot.copy());
            drop.tick();
            check(h,drop.getItem().is(cold),"Dropped bottle goes out");
            drop.discard();
            ThrownBottle shot=nether?new NetherFlask(w,p,hot):new FireBottle(w,p,hot);
            shot.setPos(at.add(0,1,0));
            shot.setDeltaMovement(0,-2,0);
            shot.tick();
            check(h,shot.getItem().is(cold)&&!shot.isRemoved(),"Crossing water in one tick douses the projectile");
            var floor=water.below(3);
            w.setBlockAndUpdate(floor,Blocks.OBSIDIAN.defaultBlockState());
            shot.tick();
            check(h,shot.isRemoved()&&w.isEmptyBlock(floor.above()),"No ignition on dry obsidian after water");
            w.removeBlock(floor,false);
        }
        w.removeBlock(water,false);
        p.discard();
        h.succeed();
    }

    @GameTest(maxTicks=130) public void bottleBurnsThroughGroundCover(GameTestHelper h) {
        var w=h.getLevel();
        var p=Molar2812GameTests.player(h);
        var center=p.blockPosition().east(4);
        var stone=SurfaceResources.GRANITE.defaultBlockState().setValue(PebbleBlock.ROTATION,5);
        var layers=Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS,6);
        var cover=List.of(stone,SurfaceResources.DRY_PLANT.defaultBlockState(),SurfaceResources.LARGE_BRANCH.defaultBlockState(),
            SurfaceResources.MEDIUM_BRANCH.defaultBlockState(),layers,Blocks.SHORT_DRY_GRASS.defaultBlockState(),
            SurfaceResources.SMALL_BRANCH.defaultBlockState(),Yews.BRANCHES.defaultBlockState(),
            Yews.BRANCHES.defaultBlockState().setValue(YewBranchBlock.PART,net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        var cells=new ArrayList<BlockPos>();
        for(int i=0;i<9;i++){
            var pos=center.offset(i/3-1,0,i%3-1);
            cells.add(pos);
            w.setBlockAndUpdate(pos.below(),Blocks.DIRT.defaultBlockState());
            w.setBlockAndUpdate(pos,cover.get(i));
        }
        var shot=new FireBottle(w,p,new ItemStack(FireBottle.LIT));
        shot.setPos(Vec3.atCenterOf(center).add(0,1,0));
        shot.setDeltaMovement(0,-1.25,0);
        shot.tick();
        for(int i=0;i<9;i++){
            var state=w.getBlockState(cells.get(i));
            check(h,i==1||i==4||i==5 ? state.is(Blocks.FIRE) : SurfaceCoverBlock.burning(state)
                && state.setValue(SurfaceCoverBlock.FLAME,0)==cover.get(i),"Nine flames on snow and ground cover: "+i+" "+state);
        }
        var head=center.north(4);
        var foot=head.north();
        for(var at:List.of(head,foot))w.setBlockAndUpdate(at.below(),Blocks.DIRT.defaultBlockState());
        w.setBlockAndUpdate(foot,cover.get(7));
        w.setBlockAndUpdate(head,cover.get(8).setValue(SurfaceCoverBlock.FLAME,1));
        w.scheduleTick(head,Yews.BRANCHES,SurfaceCoverBlock.BURN_TICKS);
        p.discard();
        h.runAfterDelay(SurfaceCoverBlock.BURN_TICKS+2,()->{
            check(h,w.isEmptyBlock(foot)&&w.getBlockState(head).is(Blocks.FIRE),"A single burning head consumes both halves");
            check(h,w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(head).inflate(2)).isEmpty(),"No partial branch drop");
            check(h,w.getBlockState(cells.getFirst())==stone,"Same pebble and orientation after fire");
            for(int i:List.of(2,3,6,7,8))check(h,w.getBlockState(cells.get(i)).is(Blocks.FIRE),"Branch consumed "+i);
            check(h,w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(center).inflate(2)).isEmpty(),"No drops from burned cover");
            h.succeed();
        });
    }

    @GameTest(maxTicks=60) public void woodFuelAndWetTrough(GameTestHelper h) throws ReflectiveOperationException {
        var w=h.getLevel();
        var at=h.absolutePos(new BlockPos(2,188,2));
        var burn=FireBlock.class.getDeclaredMethod("checkBurnOut",Level.class,BlockPos.class,int.class,net.minecraft.util.RandomSource.class,int.class);
        burn.setAccessible(true);
        var wood=new ArrayList<Block>(dev.primitivesurvival.records.RecordShelves.BLOCKS.values());
        wood.addAll(LogTroughs.BY_LOG.values());
        wood.add(CampStandard.BLOCK);
        wood.add(dev.primitivesurvival.equipment.FiberBed.BLOCK);
        wood.addAll(List.of(SurfaceResources.SMALL_BRANCH,SurfaceResources.MEDIUM_BRANCH,SurfaceResources.LARGE_BRANCH,Yews.BRANCHES));
        for(var block:wood)check(h,TreeFire.canIgnite(block.defaultBlockState()),"Wood needs fire registration: "+block);
        for(var block:List.of(dev.primitivesurvival.records.RecordShelves.BLOCKS.get("oak"),LogTroughs.BY_LOG.get(Blocks.OAK_LOG))){
            w.setBlockAndUpdate(at,block.defaultBlockState());
            burn.invoke(Blocks.FIRE,w,at,1,net.minecraft.util.RandomSource.create(0),15);
            check(h,!w.getBlockState(at).is(block),"Native fire can consume "+block);
            w.removeBlock(at,false);
        }
        for(int level=1;level<=3;level++){
            var pos=at.east(level*2);
            var filled=LogTroughs.BY_LOG.get(Blocks.OAK_LOG).defaultBlockState().setValue(LogTroughs.LEVEL,level);
            w.setBlockAndUpdate(pos,filled);
            check(h,w.getBlockState(pos)==filled,"Filled fixture "+w.getBlockState(pos));
            burn.invoke(Blocks.FIRE,w,pos,1,net.minecraft.util.RandomSource.create(0),15);
            check(h,w.getBlockState(pos)==filled,"Water prevents wood loss at level "+level);
            w.setBlockAndUpdate(pos.above(),BaseFireBlock.getState(w,pos.above()));
            check(h,w.getBlockState(pos.above()).is(Blocks.FIRE),"Initial flame over the water");
            var side=dev.primitivesurvival.fire.BottleWallFire.attached(Direction.NORTH,false);
            w.setBlockAndUpdate(pos.south(),side);
            check(h,w.getBlockState(pos.south())==side,"Initial flame on the wet side");
        }
        h.runAfterDelay(43,()->{
            for(int level=1;level<=3;level++){
                var pos=at.east(level*2);
                check(h,w.isEmptyBlock(pos.above()) && w.isEmptyBlock(pos.south()) && w.getBlockState(pos).getValue(LogTroughs.LEVEL)==level,"Fire goes out without draining water "+level);
            }
            h.succeed();
        });
    }

    @GameTest public void fireBottleOnWoodenStairs(GameTestHelper h){
        var w=h.getLevel();
        var p=Molar2812GameTests.player(h);
        var at=p.blockPosition().east(4);
        for(int layout=0;layout<3;layout++){
            boolean wall=layout==1;
            var stair=Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH);
            for(int u=-1;u<=1;u++)for(int v=-1;v<=1;v++){
                var pos=wall?at.offset(u,v,0):at.offset(u,layout==2?-v:0,v);
                w.setBlockAndUpdate(pos,stair);
            }
            var shot=new FireBottle(w,p,new ItemStack(FireBottle.LIT));
            shot.setPos(Vec3.atCenterOf(at).add(0,wall?-.16:1,wall?1:.25));
            shot.setDeltaMovement(0,wall?0:-1.4,wall?-1.3:0);
            shot.tick();
            check(h,shot.isRemoved(),"Bottle hit wooden stairs");
            for(int u=-1;u<=1;u++)for(int v=-1;v<=1;v++){
                var pos=wall?at.offset(u,v,0):at.offset(u,layout==2?-v:0,v);
                var fire=wall?pos.south():pos.above();
                check(h,w.getBlockState(fire).is(wall?dev.primitivesurvival.fire.BottleWallFire.BLOCK:Blocks.FIRE),
                    "All nine incomplete faces ignite: layout="+layout+" cell="+u+","+v+" got "+w.getBlockState(fire));
                w.removeBlock(fire,false);
                w.removeBlock(pos,false);
            }
        }
        for(var stair:List.of(Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.WATERLOGGED,true),Blocks.STONE_STAIRS.defaultBlockState())){
            w.setBlockAndUpdate(at,stair);
            var shot=new FireBottle(w,p,new ItemStack(FireBottle.LIT));
            shot.setPos(Vec3.atCenterOf(at).add(0,1,.25));
            shot.setDeltaMovement(0,-1.4,0);
            shot.tick();
            check(h,shot.isRemoved() && w.isEmptyBlock(at.above()),"No flame over wet or non-flammable open stair "+stair);
            w.removeBlock(at,false);
        }
        p.discard();
        h.succeed();
    }

    @GameTest public void tribeFireDetour(GameTestHelper h){
        var w=h.getLevel();
        var at=h.absolutePos(new BlockPos(2,202,2));
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)
            w.setBlock(at.offset(dx,-1,dz),Blocks.DIRT.defaultBlockState(),2);
        for(String role:List.of("pale_tribesman","tribesman","neanderthal")){
            var npc=Tribes.TYPES.get(role).create(w,EntitySpawnReason.COMMAND);
            npc.setPos(Vec3.atBottomCenterOf(at.west(3)));
            npc.setOnGround(true);
            for(var fire:List.of(Blocks.FIRE.defaultBlockState(),SurfaceResources.SMALL_BRANCH.defaultBlockState().setValue(SurfaceCoverBlock.FLAME,1),
                dev.primitivesurvival.fire.BottleWallFire.attached(Direction.NORTH,false),Blocks.CAMPFIRE.defaultBlockState())){
                boolean wall=fire.is(dev.primitivesurvival.fire.BottleWallFire.BLOCK);
                if(wall)w.setBlockAndUpdate(at.north(),Blocks.STONE.defaultBlockState());
                w.setBlock(at,fire,2);
                check(h,w.getBlockState(at).is(fire.getBlock()),"Hazard is present "+fire);
                var route=npc.getNavigation().createPath(at.east(3),0);
                check(h,route!=null && route.canReach(),"Detour available for "+role+" "+fire);
                for(int i=0;i<route.getNodeCount();i++){
                    var node=route.getNodePos(i);
                    check(h,node.getX()!=at.getX()||node.getZ()!=at.getZ(),"Crosses fire "+role+" "+fire);
                }
                w.removeBlock(at,false);
                if(wall)w.removeBlock(at.north(),false);
            }
            npc.discard();
        }
        h.succeed();
    }

    @GameTest(maxTicks=45) public void tribesEscapeSpreadingFire(GameTestHelper h){
        var w=h.getLevel();
        var p=Molar2812GameTests.player(h);
        var start=h.absolutePos(new BlockPos(2,216,2));
        // The six pads extend 22 blocks east of the origin, outside the test structure.
        // Keep each pad ticking regardless of where the batch lands on the chunk grid.
        var tickets=new ArrayList<net.minecraft.world.level.ChunkPos>();
        for(int x=(start.getX()-4)>>4;x<=((start.getX()+22)>>4);x++)
            for(int z=(start.getZ()-4)>>4;z<=((start.getZ()+13)>>4);z++)
                if(w.setChunkForced(x,z,true))tickets.add(new net.minecraft.world.level.ChunkPos(x,z));
        var types=List.of("pale_tribesman","tribesman","neanderthal","tribesman","tribesman","neanderthal");
        var jobs=List.of("merchant","resident","warrior","guard","hunter","warrior");
        var actors=new ArrayList<TribeNpc>();
        var cells=new ArrayList<BlockPos>();
        for(int i=0;i<types.size();i++){
            var pos=start.offset(i%3*9,0,i/3*9);
            for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)w.setBlock(pos.offset(dx,-1,dz),Blocks.DIRT.defaultBlockState(),2);
            var npc=Tribes.TYPES.get(types.get(i)).create(w,EntitySpawnReason.COMMAND);
            npc.configure(UUID.randomUUID(),npc.pale()?"pale":npc.barbarian()?"neanderthal":"woodland",pos,false);
            npc.job(jobs.get(i));
            npc.setPos(Vec3.atBottomCenterOf(pos));
            npc.nextActivity=npc.nextWork=Long.MAX_VALUE;
            check(h,w.addFreshEntity(npc) && !npc.isRemoved(),"Live fixture "+jobs.get(i));
            if(i<2)npc.acquireTrader(p);
            actors.add(npc);
            cells.add(pos);
        }
        h.runAfterDelay(5,()->{
            for(int i=0;i<actors.size();i++){
                var pos=actors.get(i).blockPosition();
                cells.set(i,pos);
                if(i==1)w.setBlockAndUpdate(pos.below(),Blocks.SOUL_SOIL.defaultBlockState());
                if(i==4)w.setBlockAndUpdate(pos.north(),Blocks.STONE.defaultBlockState());
                var fire=switch(i){
                    case 1 -> Blocks.SOUL_FIRE.defaultBlockState();
                    case 2 -> SurfaceResources.MEDIUM_BRANCH.defaultBlockState().setValue(SurfaceCoverBlock.FLAME,1);
                    case 3 -> Blocks.CAMPFIRE.defaultBlockState();
                    case 4 -> dev.primitivesurvival.fire.BottleWallFire.attached(Direction.NORTH,false);
                    default -> Blocks.FIRE.defaultBlockState();
                };
                w.setBlockAndUpdate(pos,fire);
                if(i==3)actors.get(i).setPos(Vec3.atBottomCenterOf(pos).add(0,7/16D,0));
            }
        });
        h.runAfterDelay(25,()->{
            try{
                for(int i=0;i<actors.size();i++){
                    var n=actors.get(i);
                    check(h,n.isAlive() && !new EscapeCampfireGoal(n).canUse()
                        && !n.getBoundingBox().intersects(new AABB(cells.get(i))),"Escape "+types.get(i)+" "+jobs.get(i)+" "+n.position()+" from "+cells.get(i)+" age="+n.tickCount);
                }
            }finally{
                actors.forEach(TribeNpc::discard);
                p.discard();
                for(var chunk:tickets)w.setChunkForced(chunk.x(),chunk.z(),false);
            }
            h.succeed();
        });
    }

    @GameTest public void fireBottleImpacts(GameTestHelper h) {
        var w=h.getLevel();
        var p=Molar2812GameTests.player(h);
        var center=p.blockPosition().east(4);
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) w.setBlockAndUpdate(center.offset(x,-1,z),Blocks.STONE.defaultBlockState());
        var cold=new FireBottle(w,p,new ItemStack(FireBottle.BOTTLE));
        cold.setPos(Vec3.atCenterOf(center));
        cold.setDeltaMovement(0,-1,0);
        cold.tick();
        check(h,cold.isRemoved() && w.isEmptyBlock(center),"Unlit impact");
        var cow=EntityTypes.COW.create(w,EntitySpawnReason.COMMAND);
        cow.setNoAi(true);
        cow.setPos(Vec3.atBottomCenterOf(center));
        w.addFreshEntity(cow);
        for(boolean mob:List.of(true,false)) {
            p.getInventory().setItem(35,new ItemStack(Items.TORCH));
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(FireBottle.BOTTLE));
            p.getMainHandItem().use(w,p,InteractionHand.MAIN_HAND);
            check(h,p.getMainHandItem().is(FireBottle.LIT),"Ordinary bottle lights from inventory");
            p.getMainHandItem().use(w,p,InteractionHand.MAIN_HAND);
            var shot=w.getEntitiesOfClass(FireBottle.class,p.getBoundingBox().inflate(2)).getFirst();
            shot.setPos(Vec3.atBottomCenterOf(center).add(0,mob?2:.6,0));
            shot.setDeltaMovement(0,-1,0);
            shot.tick();
            check(h,shot.isRemoved() && (!mob || cow.isOnFire()),"Impact with mob="+mob);
            int count=0;
            for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
                var cell=center.offset(x,0,z);
                if(!w.getBlockState(cell).is(Blocks.FIRE)) continue;
                check(h,x>=-1 && z>=-1,"Outside 4x4 footprint");
                count++;
                w.removeBlock(cell,false);
            }
            check(h,count==9,"Nine distinct fires on open ground, mob="+mob+" got="+count);
            if (mob) cow.discard();
        }
        w.setBlockAndUpdate(center,Blocks.WATER.defaultBlockState());
        var wet=new FireBottle(w,p,new ItemStack(FireBottle.LIT));
        wet.setPos(Vec3.atCenterOf(center));
        wet.setDeltaMovement(0,-1,0);
        wet.tick();
        check(h,wet.isRemoved() && w.getBlockState(center).is(Blocks.WATER) && w.isEmptyBlock(center.west()),"Water blocks ignition");
        p.discard();
        h.succeed();
    }

    @GameTest public void bottleWallAndSoulSurfaces(GameTestHelper h) {
        var p=Molar2812GameTests.player(h);
        var w=h.getLevel();
        var center=p.blockPosition().east(4);
        for(boolean wall:List.of(false,true)) {
            var points=new ArrayList<BlockPos>();
            for(int x=-1;x<=2;x++) for(int v=-1;v<=2;v++) {
                var pos=wall ? center.offset(x,v,0) : center.offset(x,0,v);
                points.add(pos);
                var base=wall ? pos.north() : pos.below();
                w.setBlockAndUpdate(base,(wall ? Blocks.STONE : (x%2==0 ? Blocks.SOUL_SAND : Blocks.SOUL_SOIL)).defaultBlockState());
            }
            var patterns=new HashSet<Set<BlockPos>>();
            int near=0,far=0;
            for(int trial=0;trial<96;trial++) {
                var shot=new FireBottle(w,p,new ItemStack(FireBottle.LIT));
                // Aim inside the positive half on both axes so gravity cannot shift the
                // window away from the far corner used as our control.
                shot.setPos(Vec3.atCenterOf(center).add(.1,wall?.18:0,wall?0:.1));
                shot.setDeltaMovement(0,wall?0:-1,wall?-1:0);
                shot.tick();
                var fires=new HashSet<BlockPos>();
                for(var pos:points) {
                    var state=w.getBlockState(pos);
                    if(state.isAir()) continue;
                    check(h,state.is(wall ? dev.primitivesurvival.fire.BottleWallFire.BLOCK : Blocks.SOUL_FIRE),"Correct flame at "+pos+" got "+state);
                    if(wall)check(h,state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)==Direction.NORTH,"Wall attachment");
                    fires.add(pos);
                    w.removeBlock(pos,false);
                }
                check(h,fires.size()==9,"Expected nine distinct ignitions, got "+fires.size()+" wall="+wall);
                if(fires.contains(center))near++;
                if(fires.contains(points.getLast()))far++;
                patterns.add(fires);
            }
            check(h,far>0 && near>far+18,"Closer cells favored "+near+" vs "+far);
            dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("BOTTLE_WEIGHT_OK wall={} trials=96 near={} far={}",wall,near,far);
            check(h,patterns.size()>1,"Randomized positions on the same surface");
            for(var pos:points)w.removeBlock(wall ? pos.north() : pos.below(),false);
        }
        p.discard();
        h.succeed();
    }

    @GameTest public void flaskFaces(GameTestHelper h) {
        var w=h.getLevel();
        var p=Molar2812GameTests.player(h);
        var frame=p.blockPosition().east(4);
        w.setBlockAndUpdate(frame,Blocks.OBSIDIAN.defaultBlockState());
        for (var dir:Direction.values()) {
            var pos=frame.relative(dir);
            var shot=new NetherFlask(w,p,new ItemStack(NetherFlask.LIT));
            shot.setPos(Vec3.atCenterOf(pos));
            shot.setDeltaMovement(Vec3.atCenterOf(frame).subtract(shot.position()));
            shot.tick();
            var state=w.getBlockState(pos);
            check(h,shot.isRemoved() && state.is(NetherFlask.FLAME)
                && state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING)==dir.getOpposite(),"Attached "+dir);
        }
        h.runAfterDelay(13,()->{
            for(var dir:Direction.values()) check(h,w.isEmptyBlock(frame.relative(dir)),"Flash expired "+dir);
            p.discard();
            h.succeed();
        });
    }

    @GameTest public void flaskImpactAndRevalidation(GameTestHelper h) {
        var w=h.getLevel();
        var p=Molar2812GameTests.player(h);
        var origin=p.blockPosition().east(3);
        for(int i=0;i<5;i++) {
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
            if(i==4) {
                hit=base.above(2).south();
                projectile.setPos(Vec3.atCenterOf(hit));
                projectile.setDeltaMovement(0,0,-1);
            }
            projectile.tick();
            check(h,projectile.isRemoved() && w.getBlockState(hit).is(NetherFlask.FLAME)==(i==0||i==3||i==4),"Impact "+i);
            if (i==3) w.removeBlock(base.above(2),false);
        }
        h.runAfterDelay(13,()->{
            check(h,w.getBlockState(origin.offset(1,1,0)).is(Blocks.NETHER_PORTAL),"Complete frame");
            check(h,w.isEmptyBlock(origin.offset(0,2,21)) && w.getBlockState(origin.offset(1,1,20)).is(Blocks.NETHER_PORTAL),"Outside flash opens interior");
            for (int i=1;i<4;i++) check(h,w.isEmptyBlock(origin.offset(1,1,5*i)),"No flame after invalid impact "+i);
            p.discard();
            h.succeed();
        });
    }

    @GameTest public void babyCarcassesAndPiglinNuggets(GameTestHelper h) {
        var w=h.getLevel();
        for(var type:List.of(EntityTypes.COW,EntityTypes.CHICKEN,EntityTypes.PIG,EntityTypes.TURTLE,EntityTypes.SHEEP,EntityTypes.PIGLIN)) {
            var mob=(Mob)type.create(w,EntitySpawnReason.COMMAND);
            mob.setBaby(true);
            mob.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,2,2))));
            w.addFreshEntity(mob);
            mob.hurtServer(w,mob.damageSources().genericKill(),10000);
            var bodies=w.getEntitiesOfClass(CarcassEntity.class,mob.getBoundingBox().inflate(3),e->mob.getUUID().equals(e.source()));
            check(h,bodies.size()==1,"One real baby body "+type);
            var body=bodies.getFirst();
            var loaded=Mercenary288Cases.reload(body);
            check(h,loaded.baby() && loaded.clientVisual() instanceof LivingEntity visual && visual.isBaby(),"Baby visual persists "+type);
            if(mob instanceof Piglin) {
                int gold=loaded.countItem(Items.GOLD_NUGGET);
                check(h,loaded.getBbWidth()<1.3F && gold>=1 && gold<=3 && body.countItem(Items.GOLD_NUGGET)==gold,"Small piglin body and saved gold roll");
                for(int i=0;i<loaded.getContainerSize();i++)
                    check(h,loaded.getItem(i).isEmpty() || loaded.getItem(i).is(Items.GOLD_NUGGET),"No adult trade stock");
            } else {
                var adult=(Mob)type.create(w,EntitySpawnReason.COMMAND);
                var full=dev.primitivesurvival.carcass.Carcasses.create(w,adult);
                check(h,!loaded.getItem(0).isEmpty() && portions(loaded)<portions(full),"Reduced young animal loot "+type);
                adult.discard();full.discard();
            }
            loaded.discard();body.discard();mob.discard();
        }
        h.succeed();
    }

    private static int portions(CarcassEntity body){
        return IntStream.range(0,body.getContainerSize()).map(i->body.getItem(i).getCount()).sum();
    }

    @GameTest public void piglinLimitedStoneArrowsAndGoldLoot(GameTestHelper h) {
        var w=h.getLevel();
        for(String kind:List.of("axe","longsword","spear")) {
            var item=new ItemStack(MetalWeapons.ITEMS.get("gold_"+kind));
            var bronze=new ItemStack(MetalWeapons.ITEMS.get("bronze_"+kind));
            check(h,dev.primitivesurvival.CombatRules.damage(item)==dev.primitivesurvival.CombatRules.damage(bronze)-1 && item.getMaxDamage()==Map.of("axe",96,"longsword",64,"spear",32).get(kind),"Loot stats "+kind);
        }
        var archer=EntityTypes.PIGLIN.create(w,EntitySpawnReason.COMMAND);
        archer.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,3,2))));
        archer.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.CROSSBOW));
        PiglinArchery.equip(archer);
        var bag=archer.getInventory();
        check(h,bag.countItem(Archery.ARROW)>=6 && bag.countItem(Archery.ARROW)<=16 && bag.countItem(MetalWeapons.goldSword())==1,"One finite kit");
        bag.removeItemType(Archery.ARROW,bag.countItem(Archery.ARROW)-2);
        var target=EntityTypes.COW.create(w,EntitySpawnReason.COMMAND);
        target.setPos(archer.position().add(0,0,4));
        for(int shot=1;shot<=2;shot++) {
            var bow=archer.getMainHandItem();
            bow.getItem().onUseTick(w,archer,bow,0);
            check(h,CrossbowItem.isCharged(bow) && archer.getInventory().countItem(Archery.ARROW)==2-shot,"One real arrow moved to chamber");
            var next=Mercenary288Cases.reload(archer);
            archer.discard();archer=next;
            check(h,archer.getInventory().countItem(Archery.ARROW)==2-shot && archer.getMainHandItem().is(Items.CROSSBOW),"Loaded last arrow survives reload");
            archer.performRangedAttack(target,1);
            var shooter=archer;
            var arrows=w.getEntitiesOfClass(net.minecraft.world.entity.projectile.arrow.AbstractArrow.class,archer.getBoundingBox().inflate(3),e->e.getOwner()==shooter);
            check(h,arrows.size()==1 && arrows.getFirst() instanceof Archery.StoneArrow,"Exactly one mod arrow");
            arrows.forEach(Entity::discard);
        }
        check(h,archer.getMainHandItem().is(MetalWeapons.goldSword()) && archer.getInventory().countItem(Items.CROSSBOW)==1,"Sword immediately after final shot");
        w.addFreshEntity(archer);
        archer.hurtServer(w,archer.damageSources().genericKill(),10000);
        var id=archer.getUUID();
        var body=w.getEntitiesOfClass(CarcassEntity.class,archer.getBoundingBox().inflate(3),e->id.equals(e.source())).getFirst();
        check(h,body.countItem(MetalWeapons.goldSword())==1 && body.countItem(Items.CROSSBOW)==1 && body.countItem(Archery.ARROW)==0,"Spent ammunition stays spent in loot");
        body.discard();target.discard();h.succeed();
    }

    @GameTest public void piglinEscrowDeathAndReload(GameTestHelper h) {
        var w=h.getLevel();
        var p=Molar2812GameTests.player(h);
        for(var type:List.of(EntityTypes.PIGLIN,EntityTypes.PIGLIN_BRUTE)) {
            var pig=type.create(w,EntitySpawnReason.COMMAND);
            pig.setBaby(false);
            pig.setPos(p.position().add(1,0,0));
            w.addFreshEntity(pig);
            var npc=(PiglinMarket.Partner)pig;
            p.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
            check(h,!npc.tradeAllowed(p),"Unarmored player");
            p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.GOLDEN_HELMET));
            check(h,npc.tradeAllowed(p),"Neutral gold wearer");
            var stock=npc.stock();
            int n=0, tablets=0;
            for (int i=0;i<18;i++) if(!stock.getItem(i).isEmpty()) {
                if(RecipeLessons.onTablet(stock.getItem(i))==RecipeLessons.NETHERITE){
                    tablets+=stock.getItem(i).getCount();
                    continue;
                }
                n++;
                check(h,PiglinMarket.candidates().contains(stock.getItem(i).getItem()),"Exclusive goods");
            }
            check(h,n>=5 && n<=9 && tablets<=1,"Individual stock bounds plus optional casting tablet");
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
            var held=new ItemStack(pig instanceof PiglinBrute ? MetalWeapons.goldAxe() : MetalWeapons.goldSword());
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

    @GameTest public void endermenOnlySpawnNaturallyInEnd(GameTestHelper h){
        var s=h.getLevel().getServer();
        var nether=s.getLevel(Level.NETHER);
        var end=s.getLevel(Level.END);
        // GameTest's flat dimension does not advertise the complete Nether biome palette.
        var biomes=new HashSet<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>>();
        nether.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME)
            .getTagOrEmpty(net.minecraft.tags.BiomeTags.IS_NETHER).forEach(biomes::add);
        check(h,biomes.stream().anyMatch(b->b.is(net.minecraft.world.level.biome.Biomes.WARPED_FOREST)),"Include warped forest");
        for(var biome:biomes)for(var group:MobCategory.values()){
            var entries=biome.value().getAttributes().applyModifier(
                net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS,
                net.minecraft.world.level.biome.MobSpawnSettings.EMPTY).getMobsToSpawn(group).unwrap();
            check(h,entries.stream().noneMatch(e->e.value().type()==EntityTypes.ENDERMAN),"Enderman in "+biome);
        }
        for(var reason:List.of(EntitySpawnReason.NATURAL,EntitySpawnReason.CHUNK_GENERATION)){
            check(h,EntityTypes.ENDERMAN.create(nether,reason)==null&&EntityTypes.ENDERMAN.create(s.overworld(),reason)==null,"No natural spawn "+reason);
            check(h,EntityTypes.ENDERMAN.create(end,reason)!=null&&EntityTypes.PIGLIN.create(nether,reason)!=null,"Native species retained");
        }
        for(var reason:List.of(EntitySpawnReason.COMMAND,EntitySpawnReason.LOAD,EntitySpawnReason.SPAWN_ITEM_USE))
            check(h,EntityTypes.ENDERMAN.create(nether,reason)!=null,"Retain "+reason);
        System.out.println("ENDERMAN329 netherBiomes="+biomes.size()+" "+biomes.stream().map(b->b.unwrapKey().orElseThrow().identifier()).toList());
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
        check(h,!HandCrafting.craft(p,"primitive_survival:ender_eye",1,Map.of(),false).equals("crafted:1")
            && p.inventoryMenu.getCarried().isEmpty()&&grid.getItem(5).is(Items.ENDER_PEARL)
            &&grid.getItem(1).is(Items.BLAZE_POWDER),"No survival eye, both ingredients preserved");
        p.discard();
        h.succeed();
    }

    @GameTest public void piglinSpawnArmor(GameTestHelper h) {
        var level=h.getLevel();
        var pos=h.absolutePos(new BlockPos(1,2,1));
        int upper=0;
        for(var reason:List.of(EntitySpawnReason.STRUCTURE,EntitySpawnReason.NATURAL)) for(int i=0;i<96;i++){
            var pig=EntityTypes.PIGLIN.create(level,reason);
            pig.setPos(Vec3.atBottomCenterOf(pos));
            pig.finalizeSpawn(level,level.getCurrentDifficultyAt(pos),reason,null);
            if(reason==EntitySpawnReason.NATURAL && pig.isAdult()) {
                var hand=pig.getMainHandItem();
                check(h,hand.is(MetalWeapons.goldSpear()) || hand.is(MetalWeapons.goldSword()) || hand.is(MetalWeapons.ITEMS.get("netherite_longsword")) ||
                    (hand.is(Items.CROSSBOW) && pig.getInventory().countItem(Archery.ARROW)>=6),"Natural adult loadout");
            }
            var legs=pig.getItemBySlot(EquipmentSlot.LEGS);
            check(h,(legs.isEmpty() || pig.isAdult() && (legs.is(Items.NETHERITE_LEGGINGS) ||
                legs.is(dev.primitivesurvival.equipment.PlateArmor.ITEMS.get("gold_greaves")))) && pig.getItemBySlot(EquipmentSlot.FEET).isEmpty(),
                "No gold leggings or boots at spawn");
            check(h,pig.getItemBySlot(EquipmentSlot.HEAD).isEmpty(),"No helmet at spawn");
            if(pig.getItemBySlot(EquipmentSlot.CHEST).is(Items.GOLDEN_CHESTPLATE)) upper++;
            if(i==0){
                pig.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.GOLDEN_HELMET));
                pig.setItemSlot(EquipmentSlot.FEET,new ItemStack(Items.GOLDEN_BOOTS));
                var loaded=Mercenary288Cases.reload(pig);
                check(h,loaded.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && loaded.getInventory().countItem(Items.GOLDEN_HELMET)==1,"Old helmet stored once");
                check(h,loaded.getItemBySlot(EquipmentSlot.FEET).is(Items.GOLDEN_BOOTS),"Previously saved gear is preserved");
                loaded.discard();
            }
            pig.discard();
        }
        check(h,upper>0,"Native upper armor remains");
        h.succeed();
    }

    @GameTest public void goldBlockHandBreakdown(GameTestHelper h) {
        var p=Molar2812GameTests.player(h);
        var grid=p.inventoryMenu.getCraftSlots();
        String id="primitive_survival:gold_block_to_ingots";
        for(var item:List.of(Items.STONE_AXE,Items.GOLDEN_AXE,Items.IRON_AXE,Items.DIAMOND_AXE,Items.NETHERITE_AXE)){
            var axe=new ItemStack(item);
            p.getInventory().setItem(0,axe);
            grid.setItem(4,new ItemStack(Items.GOLD_BLOCK));
            HandCrafting.refresh(p);
            boolean crafted=HandCrafting.craft(p,id,1,Map.of(),false).equals("crafted:1");
            var result=p.inventoryMenu.getCarried();
            if(item==Items.STONE_AXE || item==Items.GOLDEN_AXE)
                check(h,!crafted && !grid.isEmpty() && result.isEmpty(),"Lower tool rejected "+item);
            else check(h,crafted && grid.isEmpty() && result.is(Items.GOLD_INGOT) && result.getCount()==9
                && p.getInventory().getItem(0).getDamageValue()==1,"One iron-or-better axe use "+item);
            p.inventoryMenu.setCarried(ItemStack.EMPTY);
        }
        check(h,RecipeCatalog.all().values().stream().noneMatch(r->r.getAsJsonObject("result").get("item").getAsString().equals("minecraft:gold_block")),"No gold compression");
        h.succeed();
    }

    @GameTest public void piglinCustomsAndArmor(GameTestHelper h) {
        var p=Molar2812GameTests.player(h);
        var w=h.getLevel();
        p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.GOLDEN_HELMET));
        for(var type:List.of(EntityTypes.PIGLIN,EntityTypes.PIGLIN_BRUTE)) {
            var pig=type.create(w,EntitySpawnReason.COMMAND);
            pig.setPos(p.position().add(1,0,0));
            w.addFreshEntity(pig);
            for(String role:List.of("tribesman","pale_tribesman","neanderthal")){
                var npc=Tribes.TYPES.get(role).create(w,EntitySpawnReason.COMMAND);
                npc.setPos(pig.position().add(1,0,0));
                w.addFreshEntity(npc);
                // This test compares an unarmored target with gold boots. Do not inherit random spawn gear.
                for(var slot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET))
                    npc.setItemSlot(slot,ItemStack.EMPTY);
                pig.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
                    new net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities(w,pig,List.of(npc)));
                check(h,PiglinMarket.unarmoredTribesperson(pig).orElse(null)==npc,"Target visible "+role);
                npc.setItemSlot(EquipmentSlot.FEET,new ItemStack(Items.GOLDEN_BOOTS));
                check(h,PiglinMarket.unarmoredTribesperson(pig).isEmpty(),"Gold protects "+role);
                npc.discard();
            }
            var trader=(PiglinMarket.Partner)pig;
            var offer=new SimpleContainer(new ItemStack(Minerals.COUNTERFEIT_GOLD_COIN),new ItemStack(Items.DIAMOND));
            var request=new SimpleContainer(new ItemStack(Items.LEATHER));
            check(h,CampMarket.judgement(trader,offer,request,p)==1,"Can present a mixed payment");
            check(h,CampMarket.exchange(p,trader,offer,request,()->1.0)==3 && !PiglinMarket.safe(pig,p)
                && offer.countItem(Items.DIAMOND)==1 && request.countItem(Items.LEATHER)==1,"Guaranteed detection before settlement");
            pig.discard();
        }
        h.succeed();
    }

    @GameTest public void citadelStairLandings(GameTestHelper h) {
        int steps=0;
        for(int x=-32;x<=32;x++) for(int z=-32;z<=32;z++) for(int y=1;y<=28;y++){
            var state=PiglinCitadel.masonry(x,y,z);
            if(state==null) continue;
            check(h,!state.is(Blocks.SPAWNER) && !state.is(Blocks.LANTERN),"No spawner or lantern");
            if(!state.is(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS)) continue;
            steps++;
            var at=new BlockPos(x,y,z);
            var dir=state.getValue(StairBlock.FACING);
            check(h,Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState().equals(PiglinCitadel.masonry(x,y-1,z)),"Supported step "+at);
            for(int i=1;i<=4;i++) check(h,PiglinCitadel.masonry(x,y+i,z)==null,"Clear headroom "+at);
            var before=at.relative(dir.getOpposite());
            var after=at.relative(dir);
            check(h,PiglinCitadel.masonry(before.getX(),y-1,before.getZ())!=null
                && PiglinCitadel.masonry(before.getX(),y,before.getZ())==null
                && PiglinCitadel.masonry(before.getX(),y+1,before.getZ())==null,"Entry "+at);
            var next=PiglinCitadel.masonry(after.getX(),y+1,after.getZ());
            check(h,PiglinCitadel.masonry(after.getX(),y,after.getZ())!=null
                && (next==null || next.is(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS) && next.getValue(StairBlock.FACING)==dir)
                && PiglinCitadel.masonry(after.getX(),y+2,after.getZ())==null,"Exit "+at);
        }
        check(h,steps==4*2*15+2*2*16,"All multi-lane stair runs "+steps);
        h.succeed();
    }

    @GameTest public void ghastCooldownAndCitadelRoutes(GameTestHelper h) {
        var ghast=EntityTypes.GHAST.create(h.getLevel(),EntitySpawnReason.COMMAND);
        check(h,ghast.ambientSoundTime<=-400 && ghast.ambientSoundTime>=-600,"No immediate call after load");
        for(int i=0;i<100;i++) {
            int wait=ghast.getAmbientSoundInterval();
            check(h,wait>=400 && wait<=600,"Staggered ghast ambient calls");
        }
        ghast.discard();
        for(int z=-4;z<=3;z++) for(int clear=1;clear<=4;clear++) {
            check(h,PiglinCitadel.masonry(7,z+5+clear,z)==null,"Lower flight clearance");
            check(h,PiglinCitadel.masonry(8,12-z+clear,z)==null,"Upper flight clearance");
        }
        for(int side:new int[]{-1,1}) {
            for(int d=6;d<=32;d++) for(int y=1;y<=3;y++) {
                check(h,PiglinCitadel.masonry(side*d,y,0)==null && PiglinCitadel.masonry(0,y,side*d)==null,
                    "All four gates lead to the keep");
            }
            for(int d=12;d<=19;d++)for(int t=9;t<=11;t++)for(int y=1;y<=8;y++)
                check(h,(PiglinCitadel.masonry(t,y,side*d)==null || y==1 && PiglinCitadel.masonry(t,y,side*d).is(Blocks.NETHER_WART))
                    && PiglinCitadel.masonry(side*d,y,t)==null,"Open courtyard and crops");
            for(int lane=21;lane<=22;lane++)for(int offset=-lane;offset<=lane;offset++)
                for(var pos:List.of(new BlockPos(lane*side,8,offset),new BlockPos(offset,8,lane*side))) {
                    var floor=PiglinCitadel.masonry(pos.getX(),8,pos.getZ());
                    check(h,floor!=null && !(floor.getBlock() instanceof StairBlock)
                        && PiglinCitadel.masonry(pos.getX(),9,pos.getZ())==null
                        && PiglinCitadel.masonry(pos.getX(),10,pos.getZ())==null,"Continuous wall circuit "+pos);
                }
        }
        h.succeed();
    }

    @GameTest public void dimensionRulesAndProperty(GameTestHelper h) {
        var w=h.getLevel();
        check(h,DimensionStructures.allowed(BuiltinStructures.STRONGHOLD,Level.OVERWORLD) &&
            !DimensionStructures.allowed(BuiltinStructures.VILLAGE_PLAINS,Level.OVERWORLD),"Only ruins");
        for(var torch:List.of(Blocks.TORCH,Blocks.WALL_TORCH,Blocks.SOUL_TORCH,Blocks.SOUL_WALL_TORCH,
                Torches.STANDING,Torches.WALL,Blocks.REDSTONE_TORCH,Blocks.REDSTONE_WALL_TORCH)) {
            var state=torch.defaultBlockState();
            DimensionStructures.place(BuiltinStructures.STRONGHOLD,()->check(h,
                DimensionStructures.prepare(state).isAir(),"No generated stronghold torch "+torch));
            check(h,DimensionStructures.prepare(state).isAir(),"No torch in other generated terrain "+torch);
        }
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
