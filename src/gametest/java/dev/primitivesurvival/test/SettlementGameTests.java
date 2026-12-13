package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

public final class SettlementGameTests {
    @GameTest(maxTicks=60) public void raiderNativeMeleeContinuesOutsideItsOriginalHomeAndHurtsTheEnemy(GameTestHelper h){
        var p=player(h);var enemy=npc(h,p);enemy.job("resident");var raider=Tribes.TYPES.get("neanderthal").create(h.getLevel(),EntitySpawnReason.COMMAND);raider.configure(UUID.randomUUID(),"neanderthal",p.blockPosition().offset(80,0,0),false);raider.job("warrior");raider.setPos(p.position().add(0,0,1.5));raider.setNoAi(true);h.getLevel().addFreshEntity(raider);CampLedger.get(h.getLevel()).register(raider);raider.raidTarget=enemy.campId();raider.setTarget(enemy);
        var goal=((dev.primitivesurvival.entities.AnimalBrainAccess)(Object)raider).primitive$goals().getAvailableGoals().stream().map(g->g.getGoal()).filter(net.minecraft.world.entity.ai.goal.MeleeAttackGoal.class::isInstance).map(net.minecraft.world.entity.ai.goal.MeleeAttackGoal.class::cast).findFirst().orElseThrow();
        h.runAfterDelay(21,()->{check(h,!raider.isWithinHome(enemy.blockPosition())&&goal.canUse()&&goal.canContinueToUse(),"A nearby raid enemy remains a valid native melee goal outside the source camp's home radius");float before=enemy.getHealth();goal.start();goal.tick();check(h,enemy.getHealth()<before,"The existing native melee goal deals real damage at the raid destination");h.succeed();});
    }
    @GameTest public void deathDuringNegotiationReturnsPlayerPropertyAndDropsNpcEscrowOnce(GameTestHelper h){
        var p=player(h);var n=npc(h,p);p.getInventory().setItem(0,new ItemStack(Minerals.GOLD_COIN,6));var menu=new TradeMenu(4,p.getInventory(),n);p.containerMenu=menu;menu.clicked(TradeMenu.inventorySlot(0),1,ContainerInput.QUICK_MOVE,p);menu.clicked(TradeMenu.NPC_START,0,ContainerInput.PICKUP,p);check(h,menu.give.getItem(0).getCount()==6&&menu.getCarried().getCount()==8,"Each party has its own real pending property");n.hurtServer(h.getLevel(),n.damageSources().genericKill(),1000);check(h,!menu.stillValid(p)&&!menu.clickMenuButton(p,0),"Death invalidates acceptance immediately");menu.removed(p);menu.removed(p);
        int rope=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,n.getBoundingBox().inflate(3),e->e.getItem().is(ModItems.ROPE)).stream().mapToInt(e->e.getItem().getCount()).sum();
        check(h,count(p.getInventory(),Minerals.GOLD_COIN)==6&&count(p.getInventory(),ModItems.ROPE)==0&&rope==8,"Player escrow returns; the dead NPC's cursor drops exactly once at the NPC");check(h,h.getLevel().getEntitiesOfClass(dev.primitivesurvival.carcass.CarcassEntity.class,n.getBoundingBox().inflate(3)).stream().noneMatch(body->body.getItem(2).is(ModItems.ROPE)),"The corpse cannot recreate rope already moved into escrow");h.succeed();
    }
    @GameTest public void allCampMembersDefendAndExistingPreyFleeNpcHunters(GameTestHelper h){
        var p=player(h);var civilian=npc(h,p);civilian.job("resident");var guard=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);guard.configure(civilian.campId(),"woodland",civilian.getHomePosition(),false);guard.job("guard");guard.setNoAi(true);guard.setPos(civilian.position().add(2,0,0));h.getLevel().addFreshEntity(guard);CampLedger.get(h.getLevel()).register(guard);
        var attacker=Tribes.TYPES.get("neanderthal").create(h.getLevel(),EntitySpawnReason.COMMAND);attacker.configure(UUID.randomUUID(),"neanderthal",p.blockPosition(),false);attacker.setNoAi(true);attacker.setPos(p.position().add(0,0,3));h.getLevel().addFreshEntity(attacker);CampLife.alert(civilian,attacker);
        check(h,guard.getTarget()==attacker&&civilian.getTarget()==attacker&&civilian.behavior.equals("defend"),"Every same-camp role participates in defence");check(h,!guard.validTarget(civilian),"Friendly NPCs cannot target each other");
        var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setPos(p.position().add(0,0,5));h.getLevel().addFreshEntity(cow);cow.setLastHurtByMob(guard);dev.primitivesurvival.entities.AnimalBrain.tick(cow);var brain=dev.primitivesurvival.entities.AnimalBrain.get(cow);check(h,brain.state()==dev.primitivesurvival.entities.AnimalBrain.State.FLEE&&brain.focus()==guard,"Existing prey flee an actual NPC threat through the existing animal controller");h.succeed();
    }
    private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,3,2))));return p;}
    private static TribeNpc npc(GameTestHelper h,ServerPlayer p){var n=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);n.configure(UUID.randomUUID(),"woodland",p.blockPosition(),false);n.job("merchant");n.setPos(p.position());n.setNoAi(true);h.getLevel().addFreshEntity(n);n.tradeAllowed(p);n.stock().clearContent();n.stock().setItem(0,new ItemStack(ModItems.ROPE,8));return n;}
    private static int count(Container c,Item item){int total=0;for(int i=0;i<c.getContainerSize();i++)if(c.getItem(i).is(item))total+=c.getItem(i).getCount();return total;}
    @GameTest public void fourStylesAndBarbariansHaveBoundedDistinctRealBlueprints(GameTestHelper h){
        var materials=new HashSet<Set<net.minecraft.world.level.block.Block>>();
        for(String culture:TribeData.CULTURES)for(int seed=0;seed<48;seed++){
            var plan=new CampPlan(BlockPos.ZERO,culture,seed,false);boolean barb=plan.barbarian;
            check(h,plan.jobs.size()>=(barb?4:8)&&plan.jobs.size()<=(barb?8:12),"Bounded independent population");
            check(h,plan.buildings.size()>=(barb?2:5)&&plan.buildings.size()<=(barb?4:7),"Bounded real buildings");
            check(h,2*plan.radius+1>=(barb?25:40)&&2*plan.radius+1<=(barb?40:55),"Bounded footprint");
            int extra=culture.equals("pale")?1:0;
            check(h,barb?plan.animals==0:plan.animals>=1+extra&&plan.animals<=4+extra,"Finite initial livestock");
            check(h,plan.blocks().containsKey(plan.marker())&&plan.sites().places().containsKey("stock")&&plan.sites().places().containsKey("rest"),"Registered marker, native stores and reachable resting rooms");
            if(!barb)check(h,Collections.frequency(plan.jobs,"chief")==1&&Collections.frequency(plan.jobs,"merchant")==1&&Collections.frequency(plan.jobs,"hunter")>=1,"Existing NPC type has distinct jobs");
            var states=new HashSet<net.minecraft.world.level.block.Block>();plan.blocks().values().forEach(s->states.add(s.getBlock()));if(seed==0)materials.add(states);
            check(h,new CampPlan(BlockPos.ZERO,culture,seed,false).blocks().equals(plan.blocks()),"Identical saved plan seed reconstructs exact structures");
        }
        check(h,materials.size()==6,"All five human cultural styles and stone-age barbarian shelters differ");h.succeed();
    }
    @GameTest public void riverHayRunsFromDoorToBackInEveryOrientation(GameTestHelper h){
        var context=StructurePieceSerializationContext.fromLevel(h.getLevel());
        var facings=EnumSet.noneOf(Direction.class);
        for(int seed=0;seed<8;seed++){
            var plan=new CampPlan(BlockPos.ZERO,"river",seed*100003L,false);
            var tag=new CampPiece(plan).createTag(context);
            check(h,new CampPiece(context,tag).plan().blocks().equals(plan.blocks()),"Serialized river plans retain both horizontal tiers");
            tag.putInt("ArchitectureVersion",10);
            var old=new CampPiece(context,tag).plan();
            check(h,old.blocks().keySet().equals(plan.blocks().keySet()),"The F2 roof keeps the old footprint");
            for(var house:plan.buildings){
                var door=plan.buildingAt(house,0,0,3);
                var facing=plan.blocks().get(door).getValue(net.minecraft.world.level.block.DoorBlock.FACING);
                facings.add(facing);
                int lower=0,upper=0;
                for(int x=-3;x<=4;x++)for(int z=-3;z<=3;z++)for(int y=3;y<=4;y++){
                    var at=plan.buildingAt(house,x,y,z);
                    var state=plan.blocks().getOrDefault(at,Blocks.AIR.defaultBlockState());
                    if(!state.is(Blocks.HAY_BLOCK))continue;
                    check(h,state.getValue(RotatedPillarBlock.AXIS)==facing.getAxis(),"Every bale follows the entrance axis");
                    var legacy=old.blocks().get(at);
                    boolean underUpperTier=y==3&&plan.blocks().getOrDefault(at.above(),Blocks.AIR.defaultBlockState()).is(Blocks.HAY_BLOCK);
                    check(h,underUpperTier?legacy.isAir():legacy.is(Blocks.HAY_BLOCK)&&legacy.getValue(RotatedPillarBlock.AXIS)==Direction.Axis.Y,"Previously saved structures retain their own roof states");
                    if(y==3)lower++;else upper++;
                }
                check(h,lower==56&&upper==12,"F2 reference has 56 lower and 12 upper bales");
            }
        }
        check(h,facings.size()==4,"All four global entrance directions were verified");
        h.succeed();
    }
    @GameTest public void rightClickAllAndLeftThenRightOneRespectBothOwners(GameTestHelper h){
        var p=player(h);var n=npc(h,p);p.getInventory().setItem(0,new ItemStack(Minerals.GOLD_COIN,6));var m=new TradeMenu(4,p.getInventory(),n);p.containerMenu=m;
        m.clicked(TradeMenu.inventorySlot(0),0,ContainerInput.PICKUP,p);m.clicked(TradeMenu.GIVE_START,1,ContainerInput.PICKUP,p);m.clicked(TradeMenu.GIVE_START,1,ContainerInput.PICKUP,p);
        check(h,m.give.getItem(0).getCount()==2&&m.getCarried().getCount()==4,"Each right click places exactly one offered item");
        m.clicked(TradeMenu.NPC_START,1,ContainerInput.PICKUP,p);check(h,n.stock().getItem(0).getCount()==8,"Player cursor cannot enter NPC possessions");m.clicked(TradeMenu.inventorySlot(0),0,ContainerInput.PICKUP,p);
        m.clicked(TradeMenu.NPC_START,1,ContainerInput.QUICK_MOVE,p);check(h,n.stock().isEmpty()&&m.take.getItem(0).getCount()==8,"Shift+right source click offers the entire real NPC stack");
        m.clicked(TradeMenu.TAKE_START,0,ContainerInput.PICKUP,p);m.clicked(TradeMenu.inventorySlot(1),1,ContainerInput.PICKUP,p);check(h,p.getInventory().getItem(1).isEmpty(),"NPC cursor cannot be stolen into player inventory");m.removed(p);m.removed(p);
        check(h,count(p.getInventory(),Minerals.GOLD_COIN)==6&&count(n.stock(),ModItems.ROPE)==8&&count(p.getInventory(),ModItems.ROPE)==0,"Closing with an NPC cursor restores each owner's exact property once");h.succeed();
    }
    @GameTest public void negotiationRejectsKeyboardAndDragBypassesAndConcurrentUsers(GameTestHelper h){
        var p=player(h);var n=npc(h,p);var m=new TradeMenu(4,p.getInventory(),n);p.containerMenu=m;var other=player(h);var busy=new TradeMenu(5,other.getInventory(),n);other.containerMenu=busy;
        check(h,!busy.stillValid(other)&&busy.status()==7,"An individual NPC has one authoritative negotiation lock");
        for(var input:ContainerInput.values())if(input!=ContainerInput.PICKUP&&input!=ContainerInput.QUICK_MOVE){m.clicked(TradeMenu.NPC_START,0,input,p);m.clicked(-999,0,input,p);}
        check(h,n.stock().getItem(0).getCount()==8&&m.take.isEmpty()&&m.getCarried().isEmpty(),"Q, number swaps, drag, clone and double collection cannot bypass escrow ownership");
        busy.removed(other);check(h,n.trading(),"A rejected second viewer cannot release the first lock");m.removed(p);var next=new TradeMenu(6,other.getInventory(),n);check(h,next.stillValid(other),"Closing the first negotiation releases the NPC");next.removed(other);h.succeed();
    }
    @GameTest public void hiddenJudgementUsesOnlyExplicitlyOfferedGoodsAndCoins(GameTestHelper h){
        var p=player(h);var n=npc(h,p);p.getInventory().setItem(0,new ItemStack(Minerals.GOLD_COIN,32));var m=new TradeMenu(4,p.getInventory(),n);p.containerMenu=m;m.clicked(TradeMenu.NPC_START,1,ContainerInput.QUICK_MOVE,p);
        check(h,m.status()==2&&!m.clickMenuButton(p,0)&&p.getInventory().getItem(0).getCount()==32,"Unproposed gold is never automatically spent");m.clicked(TradeMenu.inventorySlot(0),1,ContainerInput.QUICK_MOVE,p);check(h,m.status()==1,"They agree to a sufficient explicit proposal");
        h.runAfterDelay(5,()->{check(h,m.clickMenuButton(p,0),"An accepted explicit proposal atomically exchanges real goods");check(h,count(n.stock(),Minerals.GOLD_COIN)==32&&count(p.getInventory(),ModItems.ROPE)==8&&m.give.isEmpty()&&m.take.isEmpty(),"All trays commit once to the correct owner");check(h,!m.clickMenuButton(p,0),"A repeated button cannot replay an exchange");m.removed(p);h.succeed();});
    }
    @GameTest public void npcPrivateStockCargoJobAndRaidStateSurviveNativeSave(GameTestHelper h){
        var p=player(h);var n=npc(h,p);n.stock().setItem(1,new ItemStack(Minerals.GOLD_COIN,13));n.cargo.setItem(0,new ItemStack(Items.LEATHER,3));n.raidTarget=UUID.randomUUID();n.retreating=true;n.huntAfter=123456;
        var out=TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess());n.saveWithoutId(out);var copy=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.LOAD);copy.load(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));
        check(h,copy.job().equals("merchant")&&count(copy.stock(),Minerals.GOLD_COIN)==13&&count(copy.stock(),ModItems.ROPE)==8&&count(copy.cargo,Items.LEATHER)==3&&copy.raidTarget.equals(n.raidTarget)&&copy.retreating&&copy.huntAfter==123456,"No restock or lost property on native entity reload");
        copy.stock().clearContent();var second=TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess());copy.saveWithoutId(second);n.load(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),second.buildResult()));check(h,n.stock().isEmpty(),"Exhausted stock remains empty after reload");h.succeed();
    }
    @GameTest public void realStorageFeedsOwnedLivestockAndReceivesCarriedHuntLoot(GameTestHelper h){
        var p=player(h);var n=npc(h,p);var at=h.absolutePos(new BlockPos(4,3,4));h.getLevel().setBlock(at,Blocks.BARREL.defaultBlockState(),3);var store=(Container)h.getLevel().getBlockEntity(at);store.setItem(0,new ItemStack(Items.WHEAT,3));var ledger=CampLedger.get(h.getLevel());ledger.sites(n.campId(),new CampSites(1,22,5,Map.of("stock",List.of(at)),Map.of(),CampSites.Raid.EMPTY));
        var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setPos(n.position());CampLivestock.assign(cow,n.campId(),at);h.getLevel().addFreshEntity(cow);var stranger=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);
        check(h,!CampLife.feed(n,stranger)&&store.getItem(0).getCount()==3,"No remote feeding or free food");check(h,!CampLife.feed(n,cow)&&store.getItem(0).getCount()==3&&!n.validTarget(cow),"Owned livestock stays protected while NPC feeding spends nothing");
        n.cargo.setItem(0,new ItemStack(Items.LEATHER,5));check(h,CampLife.deposit(n)==5&&n.cargo.isEmpty()&&count(store,Items.LEATHER)==5,"Hunting cargo transfers into actual native storage");check(h,CampLife.deposit(n)==0&&count(store,Items.LEATHER)==5,"Depositing cannot repeat loot");h.succeed();
    }
}
