package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.mounts.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

public final class Revision275GameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,3,2))));return p;}
    private static final String BOLA="primitive_survival:bola";
    @GameTest public void bolaAcceptsAllTenPebblesAndMixedManualOrBookInputs(GameTestHelper h){
        var p=player(h);var grid=p.inventoryMenu.getCraftSlots();
        var recipe=RecipeCatalog.resolve(BOLA,RecipeCatalog.all().get(BOLA),true);
        check(h,recipe.materials().get(0).count()==1&&recipe.materials().get(1).items().size()==11,"One rope and all eleven ground pebble types including red sandstone");
        for(var id:recipe.materials().get(1).items()){
            grid.clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);grid.setItem(8,new ItemStack(ModItems.ROPE));for(int slot:new int[]{0,3,6})grid.setItem(slot,new ItemStack(RecipeCatalog.item(id)));HandCrafting.refresh(p);
            check(h,p.inventoryMenu.getResultSlot().getItem().is(Mounts.BOLA)&&HandCrafting.craft(p,BOLA,1,Map.of(),false).equals("crafted:1")&&grid.isEmpty(),"Offset manual positions craft exactly one bola for "+id);
        }
        grid.clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<3;i++)grid.setItem(new int[]{1,5,7}[i],new ItemStack(RecipeCatalog.item("primitive_survival:"+List.of("shale","granite","obsidian").get(i)+"_pebble")));
        grid.setItem(2,new ItemStack(ModItems.ROPE));HandCrafting.refresh(p);
        check(h,HandCrafting.craft(p,BOLA,1,Map.of(),false).equals("crafted:1")&&grid.isEmpty(),"Three different pebbles in scattered cells are consumed once");
        p.inventoryMenu.setCarried(ItemStack.EMPTY);p.getInventory().setItem(0,new ItemStack(ModItems.ROPE));
        for(int i=0;i<3;i++)p.getInventory().setItem(i+1,new ItemStack(RecipeCatalog.item("primitive_survival:"+List.of("chert","basalt","limestone").get(i)+"_pebble")));
        check(h,HandCrafting.select(p,BOLA).isEmpty()&&p.inventoryMenu.getResultSlot().getItem().is(Mounts.BOLA),"Book autofill physically separates mixed pebble alternatives");
        check(h,HandCrafting.craft(p,BOLA,1,Map.of(),false).equals("crafted:1")&&grid.isEmpty()&&p.getInventory().isEmpty(),"Book consumes exactly three pebbles and one rope");
        p.inventoryMenu.setCarried(ItemStack.EMPTY);grid.setItem(0,new ItemStack(Items.COBBLESTONE,3));grid.setItem(8,new ItemStack(ModItems.ROPE));HandCrafting.refresh(p);
        check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty()&&!HandCrafting.craft(p,BOLA,1,Map.of(),false).equals("crafted:1")&&grid.getItem(0).getCount()==3,"Stone blocks cannot replace pebbles and failed craft spends nothing");h.succeed();
    }
    private static List<TribeNpc> camp(GameTestHelper h,UUID id,BlockPos home,Map<String,List<BlockPos>> places){
        var ledger=CampLedger.get(h.getLevel());ledger.ensure(id,h.getLevel(),home,"woodland");ledger.sites(id,new CampSites(6,40,5,places,Map.of(),CampSites.Raid.EMPTY));var result=new ArrayList<TribeNpc>();
        for(String role:List.of("chief","guard","hunter","merchant","craftsman","resident","resident")){
            var n=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);n.configure(id,"woodland",home,false);n.job(role);n.setNoAi(true);n.setPos(Vec3.atBottomCenterOf(home));h.getLevel().addFreshEntity(n);ledger.register(n);result.add(n);
        }return result;
    }
    @GameTest public void anyRecordedCampFixtureBreakAlertsEveryRoleAndHostilityPersists(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(2,3,2));var id=UUID.randomUUID();var residents=camp(h,id,at,Map.of("fixtures",List.of(at)));
        var stranger=camp(h,UUID.randomUUID(),at.offset(8,0,0),Map.of()).getFirst();h.getLevel().setBlock(at,Blocks.CRAFTING_TABLE.defaultBlockState(),2);
        check(h,p.gameMode.destroyBlock(at),"Native server destruction succeeds");var ledger=CampLedger.get(h.getLevel());
        check(h,ledger.hostile(id,p.getUUID())&&residents.stream().allMatch(n->n.getTarget()==p)&&stranger.getTarget()==null,"All seven camp roles retaliate, without alerting a neighboring camp");
        var encoded=CampLedger.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,ledger).getOrThrow();var restored=CampLedger.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,encoded).getOrThrow();
        check(h,restored.hostile(id,p.getUUID())&&restored.fixtureOwner(h.getLevel(),at,Blocks.CRAFTING_TABLE.defaultBlockState()).equals(id),"Both collective hostility and exact fixture ownership survive the native codec");h.succeed();
    }
    @GameTest public void oldCampFixturesWorkWithoutPunishingNaturalTerrainOrOutsideBlocks(GameTestHelper h){
        // This is a pure legacy-coordinate lookup: neighboring concurrent test camps
        // can overlap its forty-block fence, so give it an independent native ledger.
        var at=h.absolutePos(new BlockPos(2,3,2));var id=UUID.randomUUID();var ledger=new CampLedger();
        ledger.ensure(id,h.getLevel(),at,"woodland");ledger.sites(id,new CampSites(6,40,5,Map.of("home",List.of(at),"fire",List.of(at.north(2))),Map.of(),CampSites.Raid.EMPTY));
        check(h,id.equals(ledger.fixtureOwner(h.getLevel(),at.above(),Blocks.SPRUCE_PLANKS.defaultBlockState())),"Old recorded shelters recognize installed walls without changing world blocks");
        check(h,id.equals(ledger.fixtureOwner(h.getLevel(),at,dev.primitivesurvival.metallurgy.Facilities.BLOCKS[dev.primitivesurvival.metallurgy.Facilities.LARGE].defaultBlockState()))&&id.equals(ledger.fixtureOwner(h.getLevel(),at.east(40).north(4),Blocks.SPRUCE_FENCE.defaultBlockState())),"Old optional large hearths and exact outer fence coordinates retain camp protection");
        check(h,ledger.fixtureOwner(h.getLevel(),at,Blocks.DIRT.defaultBlockState())==null&&ledger.fixtureOwner(h.getLevel(),at.offset(12,0,12),Blocks.SPRUCE_PLANKS.defaultBlockState())==null,"Natural soil and blocks outside recorded structures remain unowned");h.succeed();
    }
    @GameTest public void successfulLivestockMountAndPlayerKillAlertTheOwningCampOnly(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(2,3,2));var id=UUID.randomUUID();var residents=camp(h,id,at,Map.of());
        var horse=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setNoAi(true);horse.setPos(p.position());horse.tameWithName(p);CampLivestock.assign(horse,id,at);h.getLevel().addFreshEntity(horse);
        check(h,p.startRiding(horse),"A real successful mount attaches its passenger");check(h,CampLedger.get(h.getLevel()).hostile(id,p.getUUID())&&residents.stream().allMatch(n->n.getTarget()==p),"Actual passenger attachment immediately alerts every owner-camp member");p.stopRiding();
        var other=UUID.randomUUID();var otherResidents=camp(h,other,at.offset(8,0,0),Map.of());var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setNoAi(true);cow.setPos(p.position());CampLivestock.assign(cow,other,at);h.getLevel().addFreshEntity(cow);
        cow.hurtServer(h.getLevel(),p.damageSources().playerAttack(p),1);check(h,!CampLedger.get(h.getLevel()).hostile(other,p.getUUID()),"A nonfatal hit is not misreported as killing");cow.hurtServer(h.getLevel(),p.damageSources().playerAttack(p),1000);
        check(h,CampLedger.get(h.getLevel()).hostile(other,p.getUUID())&&otherResidents.stream().allMatch(n->n.getTarget()==p),"Actual player-caused death alerts all members of the animal's camp");h.succeed();
    }
    @GameTest public void nativeMeleeAttacksReachableMountWithoutExtendingReachOrSwitchingTargets(GameTestHelper h){
        var p=player(h);var horse=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setNoAi(true);horse.setPos(p.position());h.getLevel().addFreshEntity(horse);horse.tameWithName(p);p.startRiding(horse);horse.positionRider(p);
        for(var attacker:List.of(Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND),EntityTypes.ZOMBIE.create(h.getLevel(),EntitySpawnReason.COMMAND))){
            attacker.setNoAi(true);attacker.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.STONE_AXE));h.getLevel().addFreshEntity(attacker);boolean found=false;
            for(double x=1;x<7;x+=.1){attacker.setPos(horse.position().add(x,0,0));if(!attacker.isWithinMeleeAttackRange(p)&&attacker.isWithinMeleeAttackRange(horse)){found=true;break;}}
            check(h,found,"A real mount edge is reachable while its rider is outside "+attacker.getType()+" reach");attacker.getSensing().tick();attacker.setTarget(p);
            var goal=new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(attacker,1,true);float hp=horse.getHealth(),rider=p.getHealth();
            try{var hit=net.minecraft.world.entity.ai.goal.MeleeAttackGoal.class.getDeclaredMethod("checkAndPerformAttack",LivingEntity.class);hit.setAccessible(true);hit.invoke(goal,p);check(h,horse.getHealth()<hp&&p.getHealth()==rider&&attacker.getTarget()==p,"Native melee spends its attack on the reachable mount and retains the rider as its target");float after=horse.getHealth();hit.invoke(goal,p);check(h,horse.getHealth()==after,"The same native attack cooldown prevents duplicate mount hits");}catch(Exception e){throw new AssertionError(e);}
            attacker.discard();for(int i=0;i<21;i++)horse.tick();
        }h.succeed();
    }
    @GameTest public void mountedImpactRequiresRealContactSpeedAndHonorsVictimCooldown(GameTestHelper h){
        var p=player(h);var at=p.position();var horse=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setNoAi(true);horse.setPos(at);h.getLevel().addFreshEntity(horse);horse.tameWithName(p);p.startRiding(horse);
        var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setNoAi(true);cow.setPos(at.add(1.4,0,0));h.getLevel().addFreshEntity(cow);float hp=cow.getHealth();
        horse.move(MoverType.SELF,new Vec3(.1,0,0));MountImpacts.moved(horse,new Vec3(.1,0,0));check(h,cow.getHealth()==hp,"Walking contact causes no impact damage");
        p.setSprinting(true);horse.move(MoverType.SELF,new Vec3(.6,0,0));MountImpacts.moved(horse,new Vec3(.6,0,0));check(h,cow.getHealth()<hp&&p.getHealth()==20,"Actual fast movement into a mob damages the contacted mob, not the passenger");
        float after=cow.getHealth();MountImpacts.moved(horse,new Vec3(.6,0,0));check(h,cow.getHealth()==after,"Repeated contact inside twenty ticks cannot pay damage twice");
        p.stopRiding();MountImpacts.moved(horse,new Vec3(1,0,0));check(h,cow.getHealth()==after,"Unridden mobs cannot cause mounted impact damage");h.succeed();
    }
    @GameTest public void spawnEggInitializationKeepsTheSameMetalArmorAndWeaponRollAsStructures(GameTestHelper h){
        var ids=new LinkedHashMap<String,UUID>();for(int i=0;ids.size()<4&&i<100000;i++){var id=new UUID(275,i);var r=TribeLoadouts.roll(id);ids.putIfAbsent(r.armor()?"armor":r.metal()?"metal":r.obsidian()?"obsidian":"plain",id);}
        check(h,ids.size()==4,"Deterministic cases cover armored, metal-only, obsidian and plain NPCs");
        for(var id:ids.values()){
            List<ItemStack> previous=null;
            for(var reason:List.of(EntitySpawnReason.STRUCTURE,EntitySpawnReason.SPAWN_ITEM_USE)){
                var n=Tribes.TYPES.get("tribesman").create(h.getLevel(),reason);n.setUUID(id);n.setPos(h.absoluteVec(new Vec3(2,3,2)));if(reason==EntitySpawnReason.STRUCTURE)n.configure(UUID.randomUUID(),"woodland",n.blockPosition(),false);h.getLevel().addFreshEntity(n);n.tick();n.setNoAi(true);var r=TribeLoadouts.roll(id);
                check(h,TribeLoadouts.metal(n.getMainHandItem())==r.metal(),"The native spawn path keeps its metal roll after the first AI initialization");check(h,(!n.getItemBySlot(EquipmentSlot.HEAD).isEmpty()||!n.getItemBySlot(EquipmentSlot.CHEST).isEmpty())==r.armor(),"Armor uses the same three-percent roll");
                var gear=List.of(n.getMainHandItem().copy(),n.getItemBySlot(EquipmentSlot.HEAD).copy(),n.getItemBySlot(EquipmentSlot.CHEST).copy());if(previous!=null&&r.metal())for(int i=0;i<3;i++)check(h,ItemStack.matches(previous.get(i),gear.get(i)),"A given UUID has identical native metal equipment through a structure and spawn egg");previous=gear;n.prepareEquipment();for(int i=0;i<3;i++)check(h,ItemStack.matches(gear.get(i),List.of(n.getMainHandItem(),n.getItemBySlot(EquipmentSlot.HEAD),n.getItemBySlot(EquipmentSlot.CHEST)).get(i)),"Repeated preparation never rerolls or replaces the weapon");n.discard();
            }
        }h.succeed();
    }
    @GameTest public void tribesDoNotFeedGuideRideOrWaitAtLivestockPens(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,3,2));var id=UUID.randomUUID();var residents=camp(h,id,at.west(14),Map.of("pen",List.of(at),"pen_gate",List.of(at.south(5)),"rest",List.of(at.west(14)),"stock",List.of(at.west(12))));h.getLevel().setBlock(at.west(12),Blocks.BARREL.defaultBlockState(),2);var food=(Container)h.getLevel().getBlockEntity(at.west(12));food.setItem(0,new ItemStack(Items.WHEAT,12));var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setPos(Vec3.atBottomCenterOf(at));CampLivestock.assign(cow,id,at);h.getLevel().addFreshEntity(cow);
        for(var n:residents){n.setPos(Vec3.atBottomCenterOf(at.south(7)));n.behavior="herd";n.destination=at.south(7);CampLife.update(n,h.getLevel());check(h,!n.behavior.equals("herd")&&!CampLife.feed(n,cow)&&!CampLivestock.guide(cow,n,at),"Every role leaves retired caretaking and cannot interact with the livestock");}
        check(h,food.getItem(0).getCount()==12&&id.equals(CampLivestock.owner(cow)),"Food and persistent camp ownership remain unchanged");var horse=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setPos(residents.getFirst().position());h.getLevel().addFreshEntity(horse);residents.getFirst().startRiding(horse);CampLife.update(residents.getFirst(),h.getLevel());check(h,!residents.getFirst().isPassenger(),"An old saved animal rider dismounts and does not resume livestock riding");h.succeed();
    }
    @GameTest public void oneBlockPensContainNativePushesInEveryRotationAndAtDifferentGroundHeights(GameTestHelper h){
        for(int rotation=0;rotation<4;rotation++){
            var at=h.absolutePos(new BlockPos(400+rotation*40,100,400));var id=UUID.randomUUID();var out=Direction.from2DDataValue(rotation);var ledger=CampLedger.get(h.getLevel());ledger.ensure(id,h.getLevel(),at.west(14),"woodland");ledger.sites(id,new CampSites(6,30,5,Map.of("pen",List.of(at),"pen_gate",List.of(at.relative(out,5))),Map.of(),CampSites.Raid.EMPTY));var pen=PenNavigation.pen(id,ledger.get(id));
            for(int y:new int[]{0,30}){
                var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setNoAi(true);cow.setPos(Vec3.atBottomCenterOf(at.relative(out,3).above(y)));CampLivestock.assign(cow,id,at);h.getLevel().addFreshEntity(cow);cow.move(MoverType.SELF,new Vec3(out.getStepX()*12,0,out.getStepZ()*12));check(h,pen.horizontal(cow.getX(),cow.getZ(),-.5),"Actual native movement cannot push idle owned livestock through an open/missing one-block gate, including uneven terrain");cow.removeAttached(CampLivestock.TYPE);cow.move(MoverType.SELF,new Vec3(out.getStepX()*12,0,out.getStepZ()*12));check(h,!pen.horizontal(cow.getX(),cow.getZ(),-.5),"Wild animals retain their original movement");cow.discard();
            }
        }h.succeed();
    }
    @GameTest public void workshopRemovalIsLocalAndOneTimeAndNewBlueprintsHaveNeitherBlock(GameTestHelper h){
        for(String culture:List.of("woodland","river","arid","steppe")){var plan=new CampPlan(BlockPos.ZERO,culture,42,false);check(h,plan.blocks().values().stream().noneMatch(s->s.is(Blocks.CRAFTING_TABLE)||s.is(Blocks.GRINDSTONE)),"New camps never install native workbenches or grindstones");}
        var home=h.absolutePos(new BlockPos(2,20,2));var centre=home.east(8);var table=centre.west().north();var wheel=centre.east().north();var unrelated=centre.east(4);for(var p:List.of(table,unrelated))h.getLevel().setBlock(p,Blocks.CRAFTING_TABLE.defaultBlockState(),2);h.getLevel().setBlock(wheel,Blocks.GRINDSTONE.defaultBlockState(),2);
        var sites=new CampSites(6,22,5,Map.of("workshop",List.of(centre),"fire",List.of(home.north(2))),Map.of(),CampSites.Raid.EMPTY);var camp=new CampLedger.Camp(h.getLevel().dimension().identifier().toString(),home,"woodland",false,Map.of(),List.of(),Map.of(),sites);var next=CampArchitecture.removeWorkstations(h.getLevel(),camp);
        check(h,next!=null&&h.getLevel().getBlockState(table).isAir()&&h.getLevel().getBlockState(wheel).isAir()&&h.getLevel().getBlockState(unrelated).is(Blocks.CRAFTING_TABLE),"Only the original two workshop coordinates are cleared");h.getLevel().setBlock(table,Blocks.CRAFTING_TABLE.defaultBlockState(),2);CampArchitecture.removeWorkstations(h.getLevel(),new CampLedger.Camp(camp.dimension(),home,"woodland",false,Map.of(),List.of(),Map.of(),next));check(h,h.getLevel().getBlockState(table).is(Blocks.CRAFTING_TABLE),"The one-time migration preserves later player placements");h.succeed();
    }
    @GameTest public void floatingOriginalPropertyMovesToActualPitFloorWithoutLosingInventory(GameTestHelper h){
        var home=h.absolutePos(new BlockPos(2,30,2));var barrel=home.east(2).above(7);var pot=home.east(4).above(7);var log=home.east(6).above(7);for(var at:List.of(barrel,pot,log))h.getLevel().setBlock(at.below(8),Blocks.STONE.defaultBlockState(),2);
        h.getLevel().setBlock(barrel,Blocks.BARREL.defaultBlockState(),2);h.getLevel().setBlock(pot,Blocks.DECORATED_POT.defaultBlockState(),2);h.getLevel().setBlock(log,Blocks.OAK_LOG.defaultBlockState(),2);((Container)h.getLevel().getBlockEntity(barrel)).setItem(26,new ItemStack(Items.DIAMOND,4));((Container)h.getLevel().getBlockEntity(pot)).setItem(0,new ItemStack(Items.EMERALD,3));
        var sites=new CampSites(6,22,5,Map.of("ground_fixtures",List.of(barrel,pot,log),"stock",List.of(barrel,pot),"fixtures",List.of(barrel,pot,log)),Map.of(),CampSites.Raid.EMPTY);var camp=new CampLedger.Camp(h.getLevel().dimension().identifier().toString(),home,"woodland",false,Map.of(),List.of(),Map.of(),sites);var repaired=CampGrounding.repair(h.getLevel(),camp);
        check(h,repaired!=null&&List.of(barrel,pot,log).stream().allMatch(at->h.getLevel().getBlockState(at).isAir()),"Floating original furnishings descend to their actual dry supporting floor");check(h,((Container)h.getLevel().getBlockEntity(barrel.below(7))).getItem(26).getCount()==4&&((Container)h.getLevel().getBlockEntity(pot.below(7))).getItem(0).getCount()==3&&repaired.places().get("stock").equals(List.of(barrel.below(7),pot.below(7))),"Full native container data and ownership coordinates move together without refilling stock");h.succeed();
    }
}
