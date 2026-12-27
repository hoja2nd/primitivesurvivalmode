package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.furnace.PrimitiveFurnaces;
import dev.primitivesurvival.world.Geology;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.*;
public final class ProgressionGameTests {
    private void check(GameTestHelper h,boolean value,String message){h.assertTrue(value,Component.literal(message));}
    private void craft(GameTestHelper h,ServerPlayer p,String id,int n){p.containerMenu=p.inventoryMenu;for(int i=0;i<n;i++){String selected=HandCrafting.select(p,"primitive_survival:"+id);check(h,selected.isEmpty(),id+" selection: "+selected);String result=HandCrafting.craft(p,"primitive_survival:"+id,1,Map.of());check(h,result.equals("crafted:1"),id+" craft #"+i+": "+result+" inventory="+p.getInventory().getNonEquipmentItems()+" grid="+p.inventoryMenu.getCraftSlots().getItems());}}
    private ItemStack take(GameTestHelper h,ServerPlayer p,Item item,int count){var out=new ItemStack(item,count);int left=count;for(int i=0;i<36&&left>0;i++){var s=p.getInventory().getItem(i);if(s.is(item)){int n=Math.min(left,s.getCount());s.shrink(n);left-=n;}}check(h,left==0,"Owned progression material "+item+" x"+count);return out;}
    private void collect(GameTestHelper h,ServerPlayer p,FacilityBlockEntity tile){var result=tile.getItem(9);check(h,!result.isEmpty(),"Facility produces a real output");check(h,p.getInventory().add(result),"Output fits ordinary inventory");tile.setItem(9,ItemStack.EMPTY);}
    private void select(GameTestHelper h,ServerPlayer p,FacilityBlockEntity be,String id,int n){var menu=new FacilityMenu(1,p.getInventory(),be);p.containerMenu=menu;for(int i=0;i<n;i++)check(h,FacilityCrafting.select(p,menu,"primitive_survival:"+id).isEmpty(),"Facility auto-fills "+id);}
    private void ticks(GameTestHelper h,FacilityBlockEntity be,int count){for(int i=0;i<count;i++)FacilityBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    @GameTest public void legacyZeroWearMaterialsNormalizeAndNewOutputsMerge(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var legacy=new ItemStack(Items.OAK_PLANKS,4);legacy.set(net.minecraft.core.component.DataComponents.DAMAGE,0);Embers.tick(legacy,h.getLevel());check(h,ItemStack.isSameItemSameComponents(legacy,new ItemStack(Items.OAK_PLANKS)),"Legacy ordinary materials recover native merge components");
        p.getInventory().add(new ItemStack(ModItems.PLANT_FIBER,6));craft(h,p,"rope",2);var ropes=p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.ROPE)).toList();check(h,ropes.size()==1&&ropes.getFirst().getCount()==2&&!ropes.getFirst().has(net.minecraft.core.component.DataComponents.DAMAGE),"Repeated real crafting merges into one undamaged ordinary stack");h.succeed();
    }
    @GameTest public void grassyCampSitePlacesAndNpcHomeSurvivesSave(GameTestHelper h){
        var origin=h.absolutePos(new BlockPos(0,16,0));var center=new BlockPos(Math.floorDiv(origin.getX(),16)*16+8,origin.getY(),Math.floorDiv(origin.getZ(),16)*16+8);var world=h.getLevel();
        for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++){world.setBlock(center.offset(x,-1,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);for(int y=0;y<8;y++)world.setBlock(center.offset(x,y,z),y==0?Blocks.SHORT_GRASS.defaultBlockState():Blocks.AIR.defaultBlockState(),2);}
        check(h,!new dev.primitivesurvival.tribes.Tribes.CampFeature().place(world,world.getChunkSource().getGenerator(),net.minecraft.util.RandomSource.create(0),center),"Retired hostile-camp generator is inert");
        check(h,dev.primitivesurvival.tribes.BetaCampFeature.placeCamp(world,center,"woodland",net.minecraft.util.RandomSource.create(0)),"New neutral camp accepts replaceable grass");
        var npc=world.getEntitiesOfClass(dev.primitivesurvival.tribes.TribeNpc.class,new AABB(center).inflate(8)).stream().filter(n->n.role().equals("tribesman")).findFirst().orElseThrow();var saved=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,world.registryAccess());npc.saveWithoutId(saved);var loaded=dev.primitivesurvival.tribes.Tribes.TYPES.get("tribesman").create(world,net.minecraft.world.entity.EntitySpawnReason.LOAD);loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,world.registryAccess(),saved.buildResult()));check(h,loaded.getHomePosition().equals(npc.getHomePosition())&&loaded.getHomeRadius()==npc.getHomeRadius()&&loaded.campId().equals(npc.campId())&&loaded.appearance().equals(npc.appearance()),"Camp ID, appearance and home persist after reload");h.succeed();
    }
    @GameTest(maxTicks=300) public void gatheredMaterialsReachIronPickaxeThroughActualRecipes(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var world=h.getLevel();var pos=h.absolutePos(new BlockPos(2,2,2));p.setPos(Vec3.atCenterOf(pos));
        for(var stack:new ItemStack[]{new ItemStack(ModItems.CHERT_PEBBLE,4),new ItemStack(ModItems.GRANITE_PEBBLE,2),new ItemStack(ModItems.BRANCH,32),new ItemStack(ModItems.PLANT_FIBER,64),new ItemStack(Items.OAK_LOG,16),new ItemStack(Items.CLAY_BALL,64),new ItemStack(Items.SAND,108),new ItemStack(ModItems.THICK_BRANCH,8),new ItemStack(Items.LEATHER,4)})p.getInventory().add(stack);
        craft(h,p,"rope",10);craft(h,p,"chert_flakes",2);craft(h,p,"stone_knife",1);craft(h,p,"stone_axe",1);craft(h,p,"stone_hammer",1);craft(h,p,"oak_planks",12);craft(h,p,"bow_drill",1);craft(h,p,"ember",3);craft(h,p,"clay_furnace",1);craft(h,p,"sand_separator",2);craft(h,p,"bellows",1);
        var hammer=p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.STONE_HAMMER)).findFirst().orElseThrow();int held=-1;for(int i=0;i<36;i++)if(p.getInventory().getItem(i)==hammer)held=i;
        // Native mining and actual drops supply facility masonry; no stone is granted initially.
        var old=p.getMainHandItem();p.getInventory().setItem(held,old);p.getInventory().setItem(0,hammer);var quarry=pos.offset(3,0,0);
        for(int i=0;i<24;i++){world.setBlock(quarry,Geology.ROCKS.get("chert").defaultBlockState(),3);check(h,SurvivalRules.canBreak(p,world.getBlockState(quarry))&&p.gameMode.destroyBlock(quarry),"Crafted stone hammer mines natural rock");}
        for(var drop:world.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(quarry).inflate(2))){check(h,p.getInventory().add(drop.getItem()),"Mined rock fits inventory");drop.discard();}
        var smallPos=pos.offset(0,0,3);take(h,p,Facilities.BLOCKS[Facilities.SMALL].asItem(),1);world.setBlock(smallPos,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),3);
        var small=(FacilityBlockEntity)world.getBlockEntity(smallPos);small.setItem(4,take(h,p,ModItems.UNFIRED_SAND_SEPARATOR,2));small.setItem(10,take(h,p,ModItems.EMBER,1));small.setItem(11,take(h,p,Items.OAK_PLANKS,12));for(int i=0;i<2;i++){ticks(h,small,200);collect(h,p,small);}
        int panSlot=0;while(!p.getInventory().getItem(panSlot).is(ModItems.SAND_SEPARATOR))panSlot++;
        var pan=p.getInventory().getItem(panSlot);p.getInventory().setItem(panSlot,p.getMainHandItem());p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,pan);
        world.setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);world.setBlock(pos,Blocks.WATER.defaultBlockState(),3);world.setBlock(pos.above(),Blocks.AIR.defaultBlockState(),3);p.setPos(pos.getX()+.5,pos.getY()+.1,pos.getZ()+.5);p.baseTick();p.baseTick();
        for(int i=0;i<108;i++){if(!p.getMainHandItem().is(ModItems.SAND_SEPARATOR)){int next=0;while(!p.getInventory().getItem(next).is(ModItems.SAND_SEPARATOR))next++;p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,p.getInventory().removeItemNoUpdate(next));}ModItems.SAND_SEPARATOR.use(world,p,net.minecraft.world.InteractionHand.MAIN_HAND);PanningRevisionGameTests.useTicks(p,39);p.getRandom().setSeed(PanningRevisionGameTests.ironSeed());PanningRevisionGameTests.useTicks(p,1);}
        for(var drop:world.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,p.getBoundingBox().inflate(3))){p.getInventory().add(drop.getItem());drop.discard();}
        check(h,p.getInventory().getNonEquipmentItems().stream().filter(t->t.is(ModItems.IRON_SAND)).mapToInt(ItemStack::getCount).sum()==108,"Completed panning supplies physical iron sand drops");world.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
        small.setItem(4,take(h,p,Items.CLAY_BALL,6));ticks(h,small,1200);
        check(h,small.getItem(9).is(Items.BRICK)&&small.getItem(9).getCount()==6,"Manual clay firing makes six bricks");collect(h,p,small);small.setItem(4,take(h,p,ModItems.THICK_BRANCH,8));ticks(h,small,1600);check(h,small.getItem(9).is(Items.CHARCOAL)&&small.getItem(9).getCount()==16,"Gathered branches supply smelting charcoal");collect(h,p,small);craft(h,p,"large_hearth",1);
        var largePos=pos.offset(3,0,3);take(h,p,Facilities.BLOCKS[Facilities.LARGE].asItem(),1);world.setBlock(largePos,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);var large=(FacilityBlockEntity)world.getBlockEntity(largePos);
        large.setItem(20,take(h,p,ModItems.BELLOWS,1));large.setItem(10,take(h,p,ModItems.EMBER,1));large.setItem(11,take(h,p,Items.CHARCOAL,16));
        p.setPos(Vec3.atCenterOf(largePos));p.containerMenu=new FacilityMenu(1,p.getInventory(),large);
        for(int amount:new int[]{64,44}){large.setItem(4,take(h,p,ModItems.IRON_SAND,amount));ticks(h,large,amount*100);check(h,large.getItem(9).is(ModItems.IRON_PIECE)&&large.getItem(9).getCount()==amount,"Actual sand smelting supplies one fragment per sand");collect(h,p,large);}
        select(h,p,large,"refine_iron_pieces",12);ticks(h,large,1800);check(h,large.getItem(9).is(ModItems.IRON_BLOOM)&&large.getItem(9).getCount()==12,"Nine fragments per bloom");collect(h,p,large);
        select(h,p,large,"refine_bloom",3);ticks(h,large,450);check(h,p.getInventory().getNonEquipmentItems().stream().filter(v->v.is(ModItems.IRON_BLOOM)).mapToInt(ItemStack::getCount).sum()==9,"Nine spare blooms stay in inventory");check(h,large.getItem(9).is(Items.IRON_INGOT)&&large.getItem(9).getCount()==3,"Three blooms produce three ingots");collect(h,p,large);
        select(h,p,large,"iron_pickaxe_head",1);ticks(h,large,150);check(h,large.getItem(9).is(ModItems.IRON_PICKAXE_HEAD),"Large hearth forges a real pickaxe head from three ingots");collect(h,p,large);
        craft(h,p,"forged_iron_pickaxe",1);check(h,p.getInventory().contains(s->s.is(Items.IRON_PICKAXE)),"Actual gathering, water separation, two hearths, forged head and one medium branch reach iron pickaxe");h.succeed();
    }
}
