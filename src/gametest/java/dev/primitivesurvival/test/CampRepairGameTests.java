package dev.primitivesurvival.test;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

public final class CampRepairGameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static TribeNpc npc(GameTestHelper h,UUID id,BlockPos at,String type){var n=Tribes.TYPES.get(type).create(h.getLevel(),EntitySpawnReason.COMMAND);n.configure(id,type.equals("neanderthal")?"neanderthal":"woodland",at,false);n.setPos(Vec3.atBottomCenterOf(at));n.setNoAi(true);n.setOnGround(true);h.getLevel().addFreshEntity(n);CampLedger.get(h.getLevel()).register(n);return n;}
    @GameTest public void everyRotatedOpenPenIsAvoidedByTheActualNativePathfinder(GameTestHelper h){
        for(int i=0;i<4;i++){var home=h.absolutePos(new BlockPos(5000+i*60,210,5000));var pen=home.east(14);var out=Direction.from2DDataValue(i);var gate=pen.relative(out,5);var id=UUID.randomUUID();var ledger=CampLedger.get(h.getLevel());ledger.ensure(id,h.getLevel(),home,"woodland");ledger.sites(id,new CampSites(4,22,5,Map.of("pen",List.of(pen),"pen_gate",List.of(gate)),Map.of(),CampSites.Raid.EMPTY));
            for(int x=-12;x<=12;x++)for(int z=-12;z<=12;z++)h.getLevel().setBlock(pen.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);var layout=PenNavigation.pen(id,ledger.get(id));var start=pen.relative(out,8);var end=pen.relative(out,-8);var n=npc(h,id,start,"tribesman");var path=n.getNavigation().createPath(end,0);check(h,path!=null&&path.canReach(),"An alternate native route exists around the open pen in all four rotations");for(int k=0;k<path.getNodeCount();k++){var node=path.getNode(k);check(h,!layout.contains(node.x+.5,node.y,node.z+.5,n.getBbWidth()/2),"No native path node crosses a pen interior, missing fence or open gate");}n.discard();
        }h.succeed();
    }
    @GameTest public void foodIsConsumedFromOutsideWhileLivestockApproachTheirRealGate(GameTestHelper h){
        var home=h.absolutePos(new BlockPos(10000,230,10000));var pen=home.east(14);var gate=pen.south(5);var store=home.west(2);var id=UUID.randomUUID();var w=h.getLevel();var ledger=CampLedger.get(w);ledger.ensure(id,w,home,"woodland");ledger.sites(id,new CampSites(4,22,5,Map.of("pen",List.of(pen),"pen_gate",List.of(gate),"stock",List.of(store)),Map.of(),CampSites.Raid.EMPTY));w.setBlock(store,Blocks.BARREL.defaultBlockState(),3);var food=(Container)w.getBlockEntity(store);food.setItem(0,new ItemStack(Items.WHEAT,3));var n=npc(h,id,gate.south(2),"tribesman");var cow=EntityTypes.COW.create(w,EntitySpawnReason.COMMAND);cow.setPos(Vec3.atBottomCenterOf(gate.north()));CampLivestock.assign(cow,id,pen);w.addFreshEntity(cow);var layout=PenNavigation.pen(id,ledger.get(id));check(h,!layout.contains(n.getX(),n.getY(),n.getZ(),n.getBbWidth()/2)&&layout.inside(cow),"Caretaker and livestock stand on opposite sides of the registered boundary");check(h,!CampLivestock.guide(cow,n,gate.north())&&food.getItem(0).getCount()==3,"NPC caretaking is disabled and preserves stored food");CampLivestock.guide(cow,n,gate.north());check(h,food.getItem(0).getCount()==3,"Retired caretaking cannot spend stored food");h.succeed();
    }
    @GameTest public void sameTickSpawnAndRemovalDoNotMakeTheSharedCombatRosterStale(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(1,250,1));var id=UUID.randomUUID();var a=npc(h,id,at,"tribesman");check(h,CampLife.residents(h.getLevel(),id).size()==1,"Initial roster contains the real member");var b=npc(h,id,at.east(),"tribesman");var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);wolf.setPos(Vec3.atBottomCenterOf(at.south(4)));wolf.setNoAi(true);h.getLevel().addFreshEntity(wolf);wolf.setTarget(b);check(h,a.getTarget()==wolf&&b.getTarget()==wolf&&a.getHealth()==a.getMaxHealth()&&b.getHealth()==b.getMaxHealth(),"Same-tick new member participates in immediate defence before any damage");b.discard();check(h,CampLife.residents(h.getLevel(),id).size()==1,"Removed members cannot stay in a cached combat roster");h.succeed();
    }
    @GameTest public void neanderthalHasExactlyThirtyHealthAndLowerNativeAttackIncludingNoAiSpawns(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(1,260,1));var n=npc(h,UUID.randomUUID(),at,"neanderthal");n.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);check(h,n.getMaxHealth()==30&&n.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue()==3,"Latest health30 overrides the earlier1.5ratio and attack base is reduced4to3");var golem=EntityTypes.IRON_GOLEM.create(h.getLevel(),EntitySpawnReason.COMMAND);golem.setPos(Vec3.atBottomCenterOf(at.south()));golem.setNoAi(true);h.getLevel().addFreshEntity(golem);n.doHurtTarget(h.getLevel(),golem);check(h,golem.getHealth()==97,"Actual native unarmed damage is3, below the former4");h.succeed();
    }
}
