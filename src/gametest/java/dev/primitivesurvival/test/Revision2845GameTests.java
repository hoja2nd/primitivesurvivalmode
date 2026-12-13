package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.furnace.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.*;

public final class Revision2845GameTests {
    static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,why);}
    @GameTest public void charcoalSingleBookEntryCyclesAllInputsAndServerChoosesRealYields(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        for(String station:List.of("hearth","furnace")){
            String main="primitive_survival:"+station+"/minecraft/charcoal";
            check(h,RecipeCatalog.bookEntries().filter(e->e.getValue().get("station").getAsString().equals(station)&&e.getValue().getAsJsonObject("result").get("item").getAsString().equals("minecraft:charcoal")).count()==1,"One charcoal entry per station");
            var row=RecipeCatalog.bookRow(main,main);var choices=RecipeBookPresentation.ingredientChoices(row,4);var seen=new HashSet<String>();for(int i=0;i<choices.size();i++)seen.add(RecipeBookPresentation.ingredientItem(row,4,i*20L));
            check(h,seen.equals(Set.copyOf(choices))&&seen.contains("primitive_survival:branch")&&seen.contains("primitive_survival:thick_branch"),"Carousel visits every valid log/medium/thick branch");
            for(var input:List.of(Items.OAK_LOG,ModItems.BRANCH,ModItems.THICK_BRANCH)){
                p.getInventory().clearContent();dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();p.getInventory().setItem(0,new ItemStack(input,3));
                var at=h.absolutePos(new BlockPos(2,180,2));String actual;
                if(station.equals("hearth")){h.getLevel().setBlock(at,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),2);var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);var menu=new FacilityMenu(1,p.getInventory(),be);p.containerMenu=menu;check(h,FacilityCrafting.select(p,menu,main).isEmpty(),"Unified hearth click prepares actual owned input");actual=be.selected;}
                else{h.getLevel().setBlock(at,Blocks.FURNACE.defaultBlockState(),2);var be=(FurnaceBlockEntity)h.getLevel().getBlockEntity(at);var menu=new PrimitiveFurnaceMenu(1,p.getInventory(),be);p.containerMenu=menu;check(h,PrimitiveFurnaces.select(p,menu,main).isEmpty(),"Unified furnace click prepares actual owned input");actual=((FurnaceAccess)be).primitive$recipe();}
                var selected=RecipeCatalog.all().get(actual);check(h,RecipeCatalog.bookGroup(actual).equals(main)&&selected.get("cooking_time").getAsInt()==200&&selected.getAsJsonObject("result").get("count").getAsInt()==(input==ModItems.THICK_BRANCH?2:1),"Real recipe ID/time and one-versus-two yield are preserved");h.getLevel().removeBlock(at,false);
            }
        }h.succeed();
    }
    @GameTest public void polarBearActualArrowsAndJavelinsHitHeadAtEveryHeadingAgeAndStandingPose(GameTestHelper h){
        var w=h.getLevel();var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);int cases=0;
        for(boolean baby:List.of(false,true))for(boolean stand:List.of(false,true))for(int yaw:new int[]{0,90,180,270})for(boolean javelin:List.of(false,true)){
            var bear=EntityTypes.POLAR_BEAR.create(w,EntitySpawnReason.COMMAND);bear.setNoAi(true);bear.setAge(baby?-24000:0);bear.setPos(h.absoluteVec(new Vec3(8,185,8)));bear.setYRot(yaw);bear.yBodyRot=bear.yBodyRotO=yaw;bear.setYHeadRot(yaw);bear.yHeadRotO=yaw;bear.setStanding(stand);w.addFreshEntity(bear);for(int i=0;i<6;i++)bear.tick();
            var center=PolarBearBounds.transform(PolarBearBounds.headTransform(bear),new Vec3(0,baby?1.375:2.5,baby?-5.25:-4.5));var right=new Vec3(Math.cos(Math.toRadians(yaw)),0,Math.sin(Math.toRadians(yaw)));var from=center.subtract(right.scale(2));var to=center.add(right.scale(2));
            check(h,bear.getBoundingBox().clip(from,to).isEmpty(),"Test ray crosses the exposed head outside native body: "+baby+"/"+stand+"/"+yaw);
            AbstractArrow dart=javelin?new JavelinEntity(w,p,new ItemStack(Items.WOODEN_SPEAR),8):new Arrow(w,p,new ItemStack(Items.ARROW),null);dart.setPos(from);dart.setNoGravity(true);dart.setDeltaMovement(to.subtract(from));w.addFreshEntity(dart);
            var one=ProjectileUtil.getEntityHitResult(w,dart,from,to,new AABB(from,to).inflate(.2),e->e==bear,0);check(h,one!=null&&one.getEntity()==bear,"Precise exposed-head target is found in narrow projectile query");
            var missFrom=center.add(0,.9,0).subtract(right.scale(2));var missTo=center.add(0,.9,0).add(right.scale(2));check(h,ProjectileUtil.getEntityHitResult(w,dart,missFrom,missTo,new AABB(missFrom,missTo).inflate(.2),e->e==bear,0)==null,"No phantom broad bounding-box head hit above bear");
            float before=bear.getHealth();dart.tick();check(h,bear.getHealth()<before,"Actual "+(javelin?"javelin":"arrow")+" damages exposed head");dart.discard();bear.discard();cases++;
        }
        for(boolean javelin:List.of(false,true)){
            var bear=EntityTypes.POLAR_BEAR.create(w,EntitySpawnReason.COMMAND);bear.setNoAi(true);bear.setPos(h.absoluteVec(new Vec3(8,185,8)));w.addFreshEntity(bear);
            var center=PolarBearBounds.transform(PolarBearBounds.headTransform(bear),new Vec3(0,2.5,-4.5));var from=center.add(-2,0,0);var wall=BlockPos.containing(center.add(-1,0,0));w.setBlock(wall,Blocks.STONE.defaultBlockState(),2);
            AbstractArrow dart=javelin?new JavelinEntity(w,p,new ItemStack(Items.WOODEN_SPEAR),8):new Arrow(w,p,new ItemStack(Items.ARROW),null);dart.setPos(from);dart.setNoGravity(true);dart.setDeltaMovement(4,0,0);w.addFreshEntity(dart);float before=bear.getHealth();dart.tick();check(h,bear.getHealth()==before,"Head target never bypasses a solid wall for "+(javelin?"javelin":"arrow"));dart.discard();bear.discard();w.removeBlock(wall,false);
        }
        PrimitiveSurvival.LOGGER.info("REVISION2845_BEAR actualHeadImpacts={} babyAdult=true fourHeadings=true standing=true nearbyMisses=true solidWallStops=2",cases);h.succeed();
    }
    @GameTest public void squidScaleIsThirtyPercentSmallerAndDoesNotCompoundOnLoad(GameTestHelper h){
        for(var type:List.of(EntityTypes.SQUID,EntityTypes.GLOW_SQUID)){
            var squid=type.create(h.getLevel(),EntitySpawnReason.COMMAND);Wildlife.balanceSquid(squid);Wildlife.balanceSquid(squid);check(h,Math.abs(squid.getScale()-.7)<.00001&&Math.abs(squid.getBbWidth()-type.getWidth()*.7)<.0001,"Both squid types have exactly70percent scale and collision");
            var copy=Mercenary288Cases.reload(squid);Wildlife.balanceSquid(copy);check(h,Math.abs(copy.getScale()-.7)<.0001,"Persistent size modifier is not added twice after entity load");copy.discard();squid.discard();
        }for(boolean baby:List.of(false,true)){var corpse=Carcasses.TYPE.create(h.getLevel(),EntitySpawnReason.COMMAND);corpse.species("minecraft:squid");corpse.baby(baby);corpse.setPos(h.absoluteVec(new Vec3(3,180,3)));for(int yaw:new int[]{0,90,180,270}){corpse.setYRot(yaw);var bb=corpse.getBoundingBox();check(h,Math.abs(bb.getYsize()-(.76*.7*(baby?.5:1)+.04))<.0001&&Math.abs(Math.max(bb.getXsize(),bb.getZsize())-2.08*.7*(baby?.5:1))<.0001,"Sideways squid corpse follows scaled footprint and yaw");}corpse.discard();}h.succeed();
    }
    @GameTest public void naturalSuppliesAreRichVariedDeterministicAndNeverOverwriteOwnedSlots(GameTestHelper h){
        var patterns=new HashSet<String>();
        for(int seed=0;seed<24;seed++){var a=new SimpleContainer(27);var b=new SimpleContainer(27);a.setItem(0,new ItemStack(Items.DIAMOND,3));b.setItem(0,new ItemStack(Items.DIAMOND,3));CampSupplies.fill(a,seed,"pale",Items.SPRUCE_LOG);CampSupplies.fill(b,seed,"pale",Items.SPRUCE_LOG);int slots=0,units=0;var names=new TreeSet<String>();for(int i=1;i<27;i++){check(h,ItemStack.matches(a.getItem(i),b.getItem(i)),"Same seed gives same initial supplies");if(!a.getItem(i).isEmpty()){slots++;units+=a.getItem(i).getCount();names.add(a.getItem(i).getItem().toString());}}check(h,slots>=8&&slots<=14&&units>=80&&a.getItem(0).getCount()==3,"Abundant8..14 natural stacks leave owned slot intact and spare capacity");patterns.add(names.toString());}check(h,patterns.size()>20,"Different containers/seeds vary the available natural goods");h.succeed();
    }
    @GameTest public void newVillagePlansEnrichStorageAndHayButExplicitOldArchitectureStaysOld(GameTestHelper h){
        check(h,!dev.primitivesurvival.records.PaleRecords.TABLE.defaultBlockState().isPathfindable(net.minecraft.world.level.pathfinder.PathComputationType.LAND),"Navigation must route around the low research table instead of pushing through its collision");
        for(String culture:List.of("woodland","river","steppe","arid","pale","neanderthal"))for(int seed=0;seed<8;seed++){
            var fresh=new CampPlan(BlockPos.ZERO,culture,seed,false);var old=new CampPlan(BlockPos.ZERO,culture,seed,false,Map.of(),true,fresh.troughWood,true,true);
            check(h,fresh.richStorage&&!old.richStorage&&fresh.sites().version()==(fresh.barbarian?4:10),"New architecture is versioned separately");
            check(h,fresh.buildings.stream().noneMatch(b->b.use().equals("barn"))||fresh.blocks().values().stream().filter(s->s.is(Blocks.HAY_BLOCK)).count()>old.blocks().values().stream().filter(s->s.is(Blocks.HAY_BLOCK)).count(),"More hay whenever a hay room is generated");
            check(h,fresh.barbarian&&fresh.buildings.stream().noneMatch(b->b.use().equals("warehouse"))||fresh.sites().places().get("stock").size()>old.sites().places().get("stock").size(),"More real stocked storage whenever a storage room is generated");
            check(h,new HashSet<>(fresh.sites().places().get("stock")).size()==fresh.sites().places().get("stock").size(),"A container is registered only once");
            check(h,old.sites().version()==(old.barbarian?1:8),"Saved version8 and barbarian legacy plans keep old layout");
        }check(h,CreativeCatalog.entries().stream().noneMatch(s->s.is(CampStandard.BLOCK.asItem())),"Camp standard no longer appears in creative or its search catalog");h.succeed();
    }
}
