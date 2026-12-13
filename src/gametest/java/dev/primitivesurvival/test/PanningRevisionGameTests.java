package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class PanningRevisionGameTests {
    private static final String PAN="primitive_survival:iron_sand";
    private static void check(GameTestHelper h,boolean value,String message){h.assertTrue(value,Component.literal(message));}
    private static ServerPlayer player(GameTestHelper h){return (ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);}
    private static int count(ServerPlayer p,Item item){
        int total=p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();
        total+=MaterialPouch.get(p).items.stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();
        for(int i=0;i<9;i++)if(p.inventoryMenu.getCraftSlots().getItem(i).is(item))total+=p.inventoryMenu.getCraftSlots().getItem(i).getCount();
        return total;
    }
    private static void shallow(GameTestHelper h,ServerPlayer p){
        var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at.below(),Blocks.DIRT.defaultBlockState(),2);
        h.getLevel().setBlock(at,Blocks.WATER.defaultBlockState(),2);h.getLevel().setBlock(at.above(),Blocks.AIR.defaultBlockState(),2);
        p.setPos(at.getX()+.5,at.getY()+.1,at.getZ()+.5);p.baseTick();p.baseTick();
        check(h,p.isInWater()&&!p.isUnderWater(),"Panning fixture is shallow water");
    }
    public static long ironSeed(){
        var random=RandomSource.create(0);for(long seed=0;seed<100000;seed++){random.setSeed(seed);if(random.nextDouble()<.20)return seed;}throw new AssertionError();
    }
    public static long redBonusSeed(){
        var random=RandomSource.create(0);for(long seed=0;seed<100000;seed++){random.setSeed(seed);double first=random.nextDouble();if(first>=.20&&first<.30&&random.nextDouble()>=.04&&random.nextDouble()>=.01)return seed;}throw new AssertionError();
    }
    @GameTest public void actualConsumedSandSelectsTheBonusIncludingTheLastRedUnit(GameTestHelper h){
        var p=player(h);shallow(h,p);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.SAND_SEPARATOR));
        p.getInventory().setItem(5,new ItemStack(Items.SAND));MaterialPouch.get(p).setItem(0,new ItemStack(BlackSand.ITEM));var pan=p.getMainHandItem();
        ModItems.SAND_SEPARATOR.use(h.getLevel(),p,InteractionHand.MAIN_HAND);useTicks(p,39);p.getRandom().setSeed(redBonusSeed());useTicks(p,1);
        check(h,count(p,Items.SAND)==0&&count(p,BlackSand.ITEM)==1&&drops(h,p).isEmpty()&&pan.getDamageValue()==1,"Actual ordinary inventory sand is consumed before pouch black sand and retains20percent iron chance");
        ModItems.SAND_SEPARATOR.use(h.getLevel(),p,InteractionHand.MAIN_HAND);useTicks(p,39);p.getRandom().setSeed(redBonusSeed());useTicks(p,1);
        check(h,count(p,BlackSand.ITEM)==0&&pan.getDamageValue()==2&&drops(h,p).stream().filter(e->e.getItem().is(ModItems.IRON_SAND)).mapToInt(e->e.getItem().getCount()).sum()==1,"The last single black sand uses its30percent table even after its source stack becomes empty");
        pan.finishUsingItem(h.getLevel(),p);check(h,pan.getDamageValue()==2,"A repeated finish cannot grant another bonus or wear");h.succeed();
    }
    @GameTest public void configuredSandTablesRetainIndependentGoldAndSingleItemQuantities(GameTestHelper h){
        var normal=SandPanningItem.loot(new ItemStack(Items.SAND));var red=SandPanningItem.loot(new ItemStack(Items.RED_SAND));var black=SandPanningItem.loot(new ItemStack(BlackSand.ITEM));
        check(h,normal.size()==3&&red.size()==3&&black.size()==3&&normal.getFirst().chance()==.2&&red.getFirst().chance()==.05&&black.getFirst().chance()==.3,"Ordinary20, hematite5, black30percent");
        check(h,red.getFirst().item().equals("primitive_survival:hematite_powder")&&red.get(1).chance()==.01&&red.get(2).chance()==.0025&&black.get(1).chance()==.04&&black.get(2).chance()==.01,"Red substitutes hematite and halves gold, black doubles gold");
        for(var table:java.util.List.of(normal,red,black))check(h,table.stream().allMatch(e->e.count()==1)&&RecipeByproducts.roll(table,1,()->0).size()==3,"Independent draws can award all three single-unit rewards together");h.succeed();
    }
    public static void useTicks(ServerPlayer p,int ticks){
        if(p.connection==null)new net.minecraft.server.network.ServerGamePacketListenerImpl(p.level().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));
        for(int i=0;i<ticks&&p.isUsingItem();i++)((dev.primitivesurvival.test.mixin.PanningUseAccess)p).primitive$updateUsingItem(p.getUseItem());
    }
    private static List<ItemEntity> drops(GameTestHelper h,ServerPlayer p){return h.getLevel().getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(3));}
    @GameTest public void panningWaitsFortyTicksAndCancelsWithoutConsumingOrRolling(GameTestHelper h){
        var p=player(h);var pouch=MaterialPouch.get(p);pouch.setItem(0,new ItemStack(Items.SAND,3));p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.SAND_SEPARATOR));
        var pan=p.getMainHandItem();
        check(h,ModItems.SAND_SEPARATOR.use(h.getLevel(),p,InteractionHand.MAIN_HAND)==net.minecraft.world.InteractionResult.FAIL,"Land use is rejected");
        check(h,!RecipeCatalog.all().containsKey(PAN),"Removed instant inventory recipe cannot bypass timed panning");
        shallow(h,p);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.UNFIRED_SAND_SEPARATOR));
        ModItems.UNFIRED_SAND_SEPARATOR.use(h.getLevel(),p,InteractionHand.MAIN_HAND);check(h,!p.isUsingItem(),"Unfired clay separator has no action");p.setItemInHand(InteractionHand.MAIN_HAND,pan);
        ModItems.SAND_SEPARATOR.use(h.getLevel(),p,InteractionHand.MAIN_HAND);useTicks(p,39);
        pan.finishUsingItem(h.getLevel(),p);check(h,count(p,Items.SAND)==3&&pan.getDamageValue()==0&&drops(h,p).isEmpty(),"Early completion cannot consume sand or roll rewards");
        p.releaseUsingItem();check(h,count(p,Items.SAND)==3,"Cancelled shake costs nothing");
        ModItems.SAND_SEPARATOR.use(h.getLevel(),p,InteractionHand.MAIN_HAND);useTicks(p,39);p.getRandom().setSeed(0);useTicks(p,1);
        check(h,count(p,Items.SAND)==2&&pan.getDamageValue()==1&&!p.isUsingItem(),"Exactly forty ticks consumes one sand and one wear");
        check(h,drops(h,p).isEmpty(),"A valid unlucky action produces no item");
        pan.finishUsingItem(h.getLevel(),p);check(h,count(p,Items.SAND)==2&&pan.getDamageValue()==1,"Repeated finish cannot reroll or charge twice");
        ModItems.SAND_SEPARATOR.use(h.getLevel(),p,InteractionHand.MAIN_HAND);useTicks(p,20);pouch.setItem(0,ItemStack.EMPTY);useTicks(p,1);
        check(h,!p.isUsingItem()&&pan.getDamageValue()==1,"Removing the last sand cancels without a reward");
        pouch.setItem(0,new ItemStack(Items.SAND));ModItems.SAND_SEPARATOR.use(h.getLevel(),p,InteractionHand.MAIN_HAND);p.setPos(p.getX(),p.getY()+4,p.getZ());p.baseTick();useTicks(p,1);
        check(h,!p.isUsingItem()&&count(p,Items.SAND)==1&&pan.getDamageValue()==1,"Leaving shallow water cancels without spending");h.succeed();
    }
    @GameTest public void panningDropsRewardsWithFullInventoryAndWorksInOffhand(GameTestHelper h){
        var p=player(h);shallow(h,p);for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));
        var pouch=MaterialPouch.get(p);pouch.setItem(0,new ItemStack(BlackSand.ITEM,2));var pan=new ItemStack(ModItems.SAND_SEPARATOR);p.setItemInHand(InteractionHand.OFF_HAND,pan);
        ModItems.SAND_SEPARATOR.use(h.getLevel(),p,InteractionHand.OFF_HAND);useTicks(p,39);p.getRandom().setSeed(ironSeed());useTicks(p,1);
        check(h,count(p,BlackSand.ITEM)==1&&pan.getDamageValue()==1,"Offhand action consumes one black sand from the pouch");
        check(h,drops(h,p).stream().filter(e->e.getItem().is(ModItems.IRON_SAND)).mapToInt(e->e.getItem().getCount()).sum()==1,"Earned iron sand is a real dropped item even with full inventory");
        check(h,count(p,ModItems.IRON_SAND)==0,"Panning does not silently insert rewards into inventory");h.succeed();
    }
    @GameTest public void rawSeparatorMustBeFiredInEitherHearth(GameTestHelper h){
        check(h,RecipeCatalog.all().get("primitive_survival:sand_separator").getAsJsonObject("result").get("item").getAsString().equals("primitive_survival:unfired_sand_separator"),"Hand craft makes only the inert unfired clay pan");
        for(int station:new int[]{Facilities.SMALL,Facilities.LARGE}){
            var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);
            be.setItem(4,new ItemStack(ModItems.UNFIRED_SAND_SEPARATOR));be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL));
            for(int i=0;i<199;i++)FacilityBlockEntity.tick(h.getLevel(),at,be.getBlockState(),be);
            check(h,be.getItem(9).isEmpty(),"Firing has not completed early");FacilityBlockEntity.tick(h.getLevel(),at,be.getBlockState(),be);
            check(h,be.getItem(4).isEmpty()&&be.getItem(9).is(ModItems.SAND_SEPARATOR)&&be.getItem(9).getMaxDamage()==64,"Actual hearth firing creates the usable separator");
        }h.succeed();
    }
    @GameTest public void retiredWedgesHaveNoRecipeFunctionOrCreativeEntryAndMigrate(GameTestHelper h){
        check(h,!RecipeCatalog.all().containsKey("primitive_survival:wooden_wedge")&&VanillaReplacements.removed(ModItems.WOODEN_WEDGE),"Retired wedges have no recipe or visible creative entry");
        var wedge=new ItemStack(ModItems.WOODEN_WEDGE);wedge.setDamageValue(7);wedge.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Saved tool"));
        check(h,ToolFunctions.of(wedge).isEmpty(),"Retired wedge has no tool function");
        var migrated=VanillaReplacements.convert(wedge);
        check(h,migrated.is(ModItems.KINDLING)&&migrated.getCount()==1&&!migrated.has(net.minecraft.core.component.DataComponents.DAMAGE)
            &&migrated.getHoverName().getString().equals("Saved tool"),"Legacy stack preserves count and name while becoming undamaged kindling");
        var p=player(h);p.getInventory().setItem(0,wedge);p.getInventory().setItem(1,new ItemStack(ModItems.IRON_HAMMER));p.getInventory().setItem(2,new ItemStack(Items.OAK_LOG));
        HandCrafting.select(p,"primitive_survival:oak_planks");check(h,!HandCrafting.craft(p,"primitive_survival:oak_planks",1,Map.of()).startsWith("crafted"),"Wedge plus hammer cannot replace the axe");
        p.getInventory().setItem(0,new ItemStack(Items.IRON_AXE));HandCrafting.select(p,"primitive_survival:oak_planks");check(h,HandCrafting.craft(p,"primitive_survival:oak_planks",1,Map.of()).equals("crafted:1"),"Axe plus hammer can make planks");h.succeed();
    }
    @GameTest public void placerGoldSmeltsInBothHearthsAndIsAutomaticallyKnown(GameTestHelper h){
        var p=player(h);
        for(int station:new int[]{Facilities.SMALL,Facilities.LARGE}){
            var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);
            var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);be.setItem(4,new ItemStack(ModItems.PLACER_GOLD));
            be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL));
            String id="primitive_survival:hearth/primitive_survival/placer_gold_smelting";
            check(h,RecipeCatalog.all().containsKey(id)&&RecipeKnowledge.known(p).contains(id),"New mod smelting is catalogued and automatically known");
            for(int i=0;i<200;i++)FacilityBlockEntity.tick(h.getLevel(),at,be.getBlockState(),be);
            check(h,be.getItem(4).isEmpty()&&be.getItem(9).is(Items.GOLD_NUGGET)&&be.getItem(9).getCount()==1,"One placer gold smelts into one native gold nugget in either hearth");
        }h.succeed();
    }
    @GameTest public void intendedGoldVeinsAndActualIronPickaxeMining(GameTestHelper h){
        check(h,Geology.rules().stream().anyMatch(r->r.id().equals("minecraft:gold_ore")),"Gold is part of the intended seeded ore list");
        var p=player(h);var at=h.absolutePos(new BlockPos(2,2,2));var ore=Blocks.GOLD_ORE.defaultBlockState();h.getLevel().setBlock(at,ore,3);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.STONE_HAMMER));check(h,SurvivalRules.canBreak(p,ore),"Stone hammer can fracture gold at the slow rate");float stoneProgress=ore.getDestroyProgress(p,h.getLevel(),at);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_PICKAXE));check(h,ore.getDestroyProgress(p,h.getLevel(),at)>stoneProgress&&SurvivalRules.canBreak(p,ore)&&p.gameMode.destroyBlock(at),"Iron pickaxe retains faster actual gold mining");
        check(h,h.getLevel().getEntitiesOfClass(ItemEntity.class,new net.minecraft.world.phys.AABB(at).inflate(2)).stream().anyMatch(e->e.getItem().is(Items.GOLD_NUGGET)),"Gold ore yields a gold nugget");h.succeed();
    }
}
