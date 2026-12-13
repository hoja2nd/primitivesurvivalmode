package dev.primitivesurvival.test;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class Revision2846GameTests {
    static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,why);}
    @GameTest public void actualTobaccoGenerationMatchesEmmerTrialsAndSuitableSoilFrequency(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new net.minecraft.core.BlockPos(5,140,5));for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){w.setBlock(at.offset(x,-1,z),net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(),2);w.setBlock(at.offset(x,0,z),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),2);}
        int tobacco=0,emmer=0;for(int i=0;i<512;i++){long seed=i*100003L+2846;boolean a=new dev.primitivesurvival.tobacco.TobaccoPlants.Wild().place(w,w.getChunkSource().getGenerator(),net.minecraft.util.RandomSource.create(seed),at);if(a){tobacco++;check(h,w.getBlockState(at).getValue(net.minecraft.world.level.block.CropBlock.AGE)==7,"Naturally generated tobacco remains mature");}w.setBlock(at,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),2);if(net.minecraft.util.RandomSource.create(seed).nextInt(dev.primitivesurvival.brewing.BrewingData.data().getAsJsonObject("habitats").getAsJsonObject("emmer").get("rarity").getAsInt())==0)emmer++;w.setBlock(at,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),2);}
        check(h,tobacco==emmer&&tobacco>210&&tobacco<300,"Actual tobacco success count matches the loaded emmer rarity rule: "+tobacco+"/"+emmer);
        var placed=w.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.PLACED_FEATURE);var a=placed.getValue(Identifier.parse("primitive_survival:wild_tobacco")).placement().getFirst();var b=placed.getValue(Identifier.parse("primitive_survival:wild_herbs")).placement().getFirst();check(h,net.minecraft.world.level.levelgen.placement.PlacementModifier.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,a).getOrThrow().equals(net.minecraft.world.level.levelgen.placement.PlacementModifier.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,b).getOrThrow()),"Native loaded placement counts match emmer's real per-chunk trials");dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("REVISION2846_TOBACCO trials=512 tobacco={} emmerRule={} sameLoadedChunkCount=true",tobacco,emmer);h.succeed();
    }
    @GameTest public void existingVillageMarkerIsInvisibleAndNoncollidingWhileKeepingItsNativeEntity(GameTestHelper h){
        var at=h.absolutePos(new net.minecraft.core.BlockPos(2,180,2));var world=h.getLevel();world.setBlock(at,CampStandard.BLOCK.defaultBlockState(),2);var marker=(CampStandard.Marker)world.getBlockEntity(at);var id=UUID.randomUUID();marker.configure(id,"neanderthal",new CampSites(3,18,2,Map.of(),Map.of(),CampSites.Raid.EMPTY));var state=world.getBlockState(at);check(h,state.getRenderShape()==net.minecraft.world.level.block.RenderShape.INVISIBLE&&state.getShape(world,at).isEmpty()&&state.getCollisionShape(world,at).isEmpty(),"Old physical flags have no visible mesh, selection or collision");check(h,marker.id.equals(id)&&marker.sites.version()==3,"Existing camp identity and saved metadata remain attached");h.succeed();
    }
    static List<ItemStack> belongings(WanderingTrader trader){var result=new ArrayList<ItemStack>();for(var bag:List.of(Trader2815GameTests.state(trader).stock(),trader.getInventory()))for(int i=0;i<bag.getContainerSize();i++)result.add(bag.getItem(i).copy());for(var slot:EquipmentSlot.values())result.add(trader.getItemBySlot(slot).copy());result.add(Trader2815GameTests.state(trader).reserve().copy());return result;}
    @GameTest public void freshAndLegacySavedTradersUseHumanSpeedWithoutChangingOtherStatsOrPossessions(GameTestHelper h){
        var n=Trader2815GameTests.fixture(h.getLevel(),h.absoluteVec(new Vec3(2,180,2)));var state=Trader2815GameTests.state(n);state.prepare();double expected=TribeData.get().human().speed();check(h,n.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue()==expected,"Fresh trader has ordinary tribesman base speed");
        n.setHealth(12);var items=belongings(n);n.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.27);var id=Identifier.parse("primitive_survival:qa_speed_preserved");n.getAttribute(Attributes.MOVEMENT_SPEED).addPermanentModifier(new AttributeModifier(id,.2,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        var copy=Mercenary288Cases.reload(n);Trader2815GameTests.state(copy).prepare();check(h,copy.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue()==expected&&Math.abs(copy.getAttributeValue(Attributes.MOVEMENT_SPEED)-expected*1.2)<.000001,"Old saved0.27 base is migrated; native speed modifiers remain");check(h,copy.getMaxHealth()==30&&copy.getHealth()==12&&copy.getAttributeValue(Attributes.ATTACK_DAMAGE)==3&&copy.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)==.35,"Health ratio, strength and resistance remain barbarian-level");var after=belongings(copy);check(h,items.size()==after.size()&&java.util.stream.IntStream.range(0,items.size()).allMatch(i->ItemStack.matches(items.get(i),after.get(i))),"Real inventory, equipment and finite potion do not reroll on speed migration");copy.discard();n.discard();h.succeed();
    }
    @GameTest public void allNativeWalkingGoalsAndMeleeUseTheSameMultipliersAsOrdinaryTribes(GameTestHelper h)throws Exception{
        var n=Trader2815GameTests.fixture(h.getLevel(),h.absoluteVec(new Vec3(2,180,2)));var goals=((dev.primitivesurvival.entities.AnimalBrainAccess)n).primitive$goals().getAvailableGoals();int walk=0,melee=0;
        for(var wrapped:goals){var goal=wrapped.getGoal();Class<?> type=null;if(goal instanceof MeleeAttackGoal){type=MeleeAttackGoal.class;melee++;}else if(goal instanceof RandomStrollGoal)type=RandomStrollGoal.class;else if(goal instanceof MoveTowardsRestrictionGoal)type=MoveTowardsRestrictionGoal.class;else if(goal.getClass().getSimpleName().equals("WanderToPositionGoal"))type=goal.getClass();if(type==null)continue;var field=type.getDeclaredField("speedModifier");field.setAccessible(true);double value=field.getDouble(goal);check(h,value==(goal instanceof MeleeAttackGoal?1.4:.9),"Native goal speed matches ordinary tribesman: "+goal.getClass());if(!(goal instanceof MeleeAttackGoal))walk++;}
        check(h,walk==3&&melee==1,"All three native roam routes and the existing melee goal are retained");n.discard();h.succeed();
    }
}
