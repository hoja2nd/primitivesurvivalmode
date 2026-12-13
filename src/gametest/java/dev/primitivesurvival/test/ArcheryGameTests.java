package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;

public final class ArcheryGameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    private static net.minecraft.nbt.CompoundTag save(Entity n,GameTestHelper h){var o=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());n.saveWithoutId(o);return o.buildResult();}
    private static TribeNpc npc(GameTestHelper h,UUID id){var n=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);n.setUUID(id);n.configure(UUID.randomUUID(),"woodland",h.absolutePos(new BlockPos(2,100,2)),false);n.setPos(Vec3.atBottomCenterOf(n.getHomePosition()));n.setNoAi(true);return n;}
    @GameTest public void armoredSpawnsAlwaysHaveNonMeteoricMetalWeaponsWhileUnarmoredMetalRemainsPossible(GameTestHelper h){
        int armored=0,metalOnly=0,obsidian=0;var materials=new HashSet<String>();var p=player(h);
        for(int i=0;i<8192;i++){var id=new UUID(i*7327L,i*31013L);var r=TribeLoadouts.roll(id);if(!r.armor()&&!r.metal()&&!r.obsidian())continue;if(!r.armor()&&metalOnly>8&&obsidian>8)continue;var n=npc(h,id);n.job("hunter");n.tradeAllowed(p);boolean armor=!n.getItemBySlot(EquipmentSlot.HEAD).isEmpty()||!n.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
            check(h,!armor||TribeLoadouts.metal(n.getMainHandItem())&&!n.ranged()&&n.getOffhandItem().isEmpty(),"Every armored native spawn holds a metal melee weapon without a second stone weapon, including former hunter jobs");
            for(var slot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.MAINHAND))check(h,!net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(n.getItemBySlot(slot).getItem()).toString().contains("meteoric"),"Meteoric equipment is never spawned");
            if(armor){armored++;materials.add(r.armorMetal());}else if(r.metal())metalOnly++;else if(r.obsidian())obsidian++;
        }check(h,armored>180&&armored<320&&metalOnly>0&&obsidian>0&&materials.containsAll(List.of("bronze","brass","iron","gold")),"Three-percent armor, unarmored metal, obsidian and every ordinary armor metal are actually obtainable");h.succeed();
    }
    @GameTest public void arrowStockExhaustsIntoStoneDaggerAndDoesNotRefillOnReload(GameTestHelper h){
        var n=npc(h,new UUID(42,77));n.tradeAllowed(player(h));n.job("hunter");n.stock().clearContent();n.cargo.clearContent();n.stock().setItem(0,new ItemStack(Archery.ARROW,2));var target=EntityTypes.IRON_GOLEM.create(h.getLevel(),EntitySpawnReason.COMMAND);target.setPos(n.position().add(0,0,8));target.setNoAi(true);h.getLevel().addFreshEntity(target);var bow=n.getMainHandItem();
        n.performRangedAttack(target,1);check(h,n.ammunition().getCount()==1&&n.ranged()&&bow.getDamageValue()==1,"First real projectile consumes one real arrow and one bow durability");
        n.performRangedAttack(target,1);var projectiles=h.getLevel().getEntitiesOfClass(Archery.StoneArrow.class,n.getBoundingBox().inflate(20));check(h,projectiles.size()==2&&!n.hasArrows()&&!n.ranged()&&n.getMainHandItem().is(ModItems.STONE_KNIFE),"Last arrow changes to an actual stone dagger and disables ranged combat");n.performRangedAttack(target,1);check(h,h.getLevel().getEntitiesOfClass(Archery.StoneArrow.class,n.getBoundingBox().inflate(20)).size()==2,"Empty archer cannot manufacture another shot");
        var tag=save(n,h);var loaded=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);loaded.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),tag));loaded.tradeAllowed(player(h));check(h,!loaded.hasArrows()&&!loaded.ranged()&&loaded.getMainHandItem().is(ModItems.STONE_KNIFE)&&java.util.stream.IntStream.range(0,loaded.stock().getContainerSize()).anyMatch(i->loaded.stock().getItem(i).is(Archery.LONGBOW)&&loaded.stock().getItem(i).getDamageValue()==2),"Saved exhausted stock remains exhausted and preserves the worn stowed bow");h.succeed();
    }
    @GameTest public void oldArmoredArcherMigratesOnceWithoutDeletingItsActualBow(GameTestHelper h){
        var n=npc(h,new UUID(15,34));n.job("hunter");n.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));var old=n.getMainHandItem();old.setDamageValue(13);TribeLoadouts.enforce(n);check(h,TribeLoadouts.metal(n.getMainHandItem())&&!n.ranged()&&n.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE),"Existing armored archer obeys the metal weapon implication");int bows=0;for(int i=0;i<n.stock().getContainerSize();i++)if(n.stock().getItem(i).is(Archery.LONGBOW)&&n.stock().getItem(i).getDamageValue()==13)bows+=n.stock().getItem(i).getCount();TribeLoadouts.enforce(n);check(h,bows==1,"Existing worn bow is retained exactly once as real property");h.succeed();
    }
    @GameTest public void actualPlayerBowReleaseConsumesOneArrowAndHornDoesMoreDamage(GameTestHelper h){
        var p=player(h);p.setPos(h.absoluteVec(new Vec3(2,100,2)));double normal=0;
        for(var bow:List.of(Archery.LONGBOW,Archery.HORN_BOW)){p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(bow));p.getInventory().setItem(1,new ItemStack(Archery.ARROW,2));var weapon=p.getMainHandItem();((BowItem)bow).releaseUsing(weapon,p.level(),p,72000-20);var arrows=h.getLevel().getEntitiesOfClass(Archery.StoneArrow.class,p.getBoundingBox().inflate(5));check(h,arrows.size()==1&&p.getInventory().getItem(1).getCount()==1&&weapon.getDamageValue()==1,"Native player release fires the new projectile and consumes exactly one arrow and durability");var a=arrows.getFirst();double damage=((dev.primitivesurvival.mixin.ArrowDamageAccess)(Object)a).primitive$damage();if(bow==Archery.LONGBOW)normal=damage;else check(h,damage>normal,"Horn bow produces greater actual projectile damage");var saved=save(a,h);var reload=Archery.TYPE.create(h.getLevel(),EntitySpawnReason.LOAD);reload.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),saved));check(h,reload.getPickupItemStackOrigin().is(Archery.ARROW),"Native projectile save preserves recoverable stone arrow identity");a.discard();}
        check(h,Archery.amplitude(new ItemStack(Archery.HORN_BOW),80)>0&&Archery.amplitude(new ItemStack(Archery.LONGBOW),80)==0&&Archery.amplitude(new ItemStack(Archery.HORN_BOW),200)>Archery.amplitude(new ItemStack(Archery.LONGBOW),200),"Horn fatigue starts earlier and grows faster");h.succeed();
    }
    @GameTest public void bothPrimitiveBowsLaunchAtFourWithNativeChargeCurveAndVanillaBowUnchanged(GameTestHelper h){
        var p=player(h);p.setPos(h.absoluteVec(new Vec3(2,100,2)));p.setDeltaMovement(Vec3.ZERO);
        for(var bow:List.of(Archery.LONGBOW,Archery.HORN_BOW,Items.BOW))for(int ticks:new int[]{10,20})for(var ammo:List.of(Archery.ARROW,Items.ARROW)){
            p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(bow));p.getInventory().setItem(1,new ItemStack(ammo,2));var weapon=p.getMainHandItem();((BowItem)bow).releaseUsing(weapon,p.level(),p,72000-ticks);
            var arrows=h.getLevel().getEntitiesOfClass(AbstractArrow.class,p.getBoundingBox().inflate(5),a->a.getOwner()==p);check(h,arrows.size()==1,"Real release creates exactly one projectile");var a=arrows.getFirst();double expected=BowItem.getPowerForTime(ticks)*(bow==Items.BOW?3:4);
            check(h,Math.abs(a.getDeltaMovement().length()-expected)<.15,"Full and partial draws use speed four for both mod bows, native three for vanilla; native spread retained");
            check(h,a.isCritArrow()==(ticks==20)&&Math.abs(((dev.primitivesurvival.mixin.ArrowDamageAccess)(Object)a).primitive$damage()-(bow==Archery.HORN_BOW?2.7:2))<1e-6,"Critical threshold and both damage coefficients unchanged");
            check(h,p.getInventory().getItem(1).getCount()==1&&weapon.getDamageValue()==1,"Each actual release still consumes one arrow and one durability");a.discard();
        }h.succeed();
    }
    @GameTest public void projectilesUsePouchAmmoAfterHandsAndInventory(GameTestHelper h){
        var p=player(h);
        p.setPos(h.absoluteVec(new Vec3(2,100,2)));
        var pouch=dev.primitivesurvival.storage.MaterialPouch.get(p);
        for(var bow:List.of(Archery.LONGBOW,Archery.HORN_BOW,Items.BOW)){
            var weapon=new ItemStack(bow);
            p.setItemInHand(InteractionHand.MAIN_HAND,weapon);
            pouch.setItem(53,new ItemStack(Archery.ARROW,2));
            p.getInventory().setItem(1,new ItemStack(Items.ARROW));
            check(h,p.getProjectile(weapon).is(Items.ARROW),"Normal inventory keeps priority");
            p.getInventory().setItem(1,ItemStack.EMPTY);
            check(h,p.getProjectile(weapon)==pouch.getItem(53),"The server supplies the actual pouch stack to the weapon");
            ((BowItem)bow).releaseUsing(weapon,p.level(),p,72000-20);
            ((BowItem)bow).releaseUsing(weapon,p.level(),p,72000-20);
            var arrows=h.getLevel().getEntitiesOfClass(Archery.StoneArrow.class,p.getBoundingBox().inflate(5),a->a.getOwner()==p);
            check(h,arrows.size()==2&&pouch.getItem(53).isEmpty()&&p.getProjectile(weapon).isEmpty()&&weapon.getDamageValue()==2,
                "Two releases consume two pouch arrows and retain native bow wear");
            arrows.forEach(AbstractArrow::discard);
        }
        h.succeed();
    }
    @GameTest public void newArcheryRecipesUseExactRealQuantitiesAndKnifeWear(GameTestHelper h){
        var p=player(h);var grid=p.inventoryMenu.getCraftSlots();String longbow="primitive_survival:archery/longbow";grid.setItem(4,new ItemStack(Yews.BRANCH));grid.setItem(3,new ItemStack(ModItems.ROPE));HandCrafting.refresh(p);check(h,!HandCrafting.craft(p,longbow,1,Map.of(),false).equals("crafted:1"),"Bow cannot be made without knife tool");p.getInventory().setItem(0,new ItemStack(ModItems.STONE_KNIFE));check(h,HandCrafting.craft(p,longbow,1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCarried().is(Archery.LONGBOW)&&p.getInventory().getItem(0).getDamageValue()==1,"One branch and rope make one longbow and wear the retained knife once");p.inventoryMenu.setCarried(ItemStack.EMPTY);grid.clearContent();grid.setItem(4,new ItemStack(ModItems.BRANCH));for(int slot:new int[]{3,6,7})grid.setItem(slot,new ItemStack(Items.FEATHER));grid.setItem(2,new ItemStack(ModItems.CHERT_FLAKE));HandCrafting.refresh(p);check(h,HandCrafting.craft(p,"primitive_survival:archery/stone_arrow",1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCarried().is(Archery.ARROW)&&p.inventoryMenu.getCarried().getCount()==1&&grid.isEmpty(),"One medium branch, three feathers and one flake yield exactly one arrow");p.inventoryMenu.setCarried(ItemStack.EMPTY);dev.primitivesurvival.crafting.RecipeKnowledge.learn(p,dev.primitivesurvival.crafting.RecipeLessons.HORN_BOW);grid.setItem(1,new ItemStack(Archery.HORN));grid.setItem(7,new ItemStack(Archery.HORN));grid.setItem(4,new ItemStack(ModItems.RESIN));grid.setItem(3,new ItemStack(ModItems.ROPE));HandCrafting.refresh(p);check(h,HandCrafting.craft(p,"primitive_survival:archery/horn_bow",1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCarried().is(Archery.HORN_BOW)&&grid.isEmpty(),"Horn bow consumes both actual horns, resin and rope");h.succeed();
    }
    @GameTest public void fallenYewBranchIsTwoBlocksButEachPickupOrBreakPaysOnlyOnce(GameTestHelper h){
        var w=h.getLevel();var start=h.absolutePos(new BlockPos(1,100,1));var p=player(h);
        for(int mode=0;mode<4;mode++){var foot=start.east(mode*5);var head=foot.south();w.setBlock(foot,Blocks.AIR.defaultBlockState(),3);w.setBlock(head,Blocks.AIR.defaultBlockState(),3);w.setBlock(foot.below(),Blocks.DIRT.defaultBlockState(),3);w.setBlock(head.below(),Blocks.DIRT.defaultBlockState(),3);check(h,YewBranchBlock.place(w,foot,Direction.SOUTH),"Both native positions place atomically with support");var clicked=mode%2==0?foot:head;w.getBlockState(clicked).useWithoutItem(w,p,new BlockHitResult(Vec3.atCenterOf(clicked),Direction.UP,clicked,false));check(h,w.getBlockState(foot).is(Yews.BRANCHES)&&w.getBlockState(head).is(Yews.BRANCHES),"Right-click leaves both branch halves intact");w.destroyBlock(clicked,true);check(h,w.isEmptyBlock(foot)&&w.isEmptyBlock(head),"Breaking either half removes the complete fallen branch");}
        int inventory=0;for(int i=0;i<p.getInventory().getContainerSize();i++)if(p.getInventory().getItem(i).is(Yews.BRANCH))inventory+=p.getInventory().getItem(i).getCount();int drops=w.getEntitiesOfClass(ItemEntity.class,new AABB(start).inflate(25)).stream().filter(e->e.getItem().is(Yews.BRANCH)).mapToInt(e->e.getItem().getCount()).sum();check(h,inventory==0&&drops==4,"Right-click pays nothing; four breaks yield exactly four items, never one per block");h.succeed();
    }
    @GameTest public void yewTreeHasFourLogTrunkNaturalWideCrownAndAtomicObstructionFailure(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(1,150,1));var w=h.getLevel();for(int x=0;x<2;x++)for(int z=0;z<2;z++)w.setBlock(at.offset(x,-1,z),Blocks.DIRT.defaultBlockState(),3);w.setBlock(at.above(8),Blocks.DIAMOND_BLOCK.defaultBlockState(),3);check(h,!Yews.grow(w,at,RandomSource.create(42))&&w.isEmptyBlock(at)&&w.getBlockState(at.above(8)).is(Blocks.DIAMOND_BLOCK),"Obstructed huge tree does not partially place or delete existing structures");w.removeBlock(at.above(8),false);check(h,Yews.grow(w,at,RandomSource.create(42)),"Four soil columns support the giant tree");for(int x=0;x<2;x++)for(int z=0;z<2;z++)for(int y=0;y<5;y++)check(h,w.getBlockState(at.offset(x,y,z)).is(Yews.LOG),"Trunk is2×2, four logs, not4×4");var plan=Yews.plan(at,42);check(h,plan.values().stream().filter(s->s.is(Yews.LEAVES)).count()>800&&plan.keySet().stream().mapToInt(BlockPos::getX).max().orElseThrow()-plan.keySet().stream().mapToInt(BlockPos::getX).min().orElseThrow()>=14,"Lateral boughs make a broad natural crown");check(h,plan.values().stream().filter(s->s.is(Yews.LEAVES)).allMatch(s->s.getValue(LeavesBlock.DISTANCE)<=6),"Every leaf connects to real timber within native decay distance");h.succeed();
    }
    @GameTest public void adultAurochsHasTwoCraftableHornsAndCalfHasNone(GameTestHelper h){
        var a=dev.primitivesurvival.entities.Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.COMMAND);var adult=dev.primitivesurvival.carcass.Carcasses.create(h.getLevel(),a);check(h,adult.getItem(3).is(Archery.HORN)&&adult.getItem(3).getCount()==2,"Adult carcass has exactly two real aurochs horns");a.setBaby(true);var calf=dev.primitivesurvival.carcass.Carcasses.create(h.getLevel(),a);check(h,calf.getItem(3).isEmpty(),"Calf cannot supply adult horns");h.succeed();
    }
    @GameTest public void exhaustedAndMetalHuntersStillButcherWithTheirActualMovedKnife(GameTestHelper h){
        for(boolean metal:List.of(false,true)){var n=npc(h,new UUID(42,77));n.tradeAllowed(player(h));n.job("hunter");if(metal){n.stowOffhand();n.archer(false);n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.IRON_AXE));}else{n.stock().removeItemNoUpdate(java.util.stream.IntStream.range(0,n.stock().getContainerSize()).filter(i->n.stock().getItem(i).getItem() instanceof ArrowItem).findFirst().orElseThrow());n.useStoneDagger();}var knife=metal?java.util.stream.IntStream.range(0,n.stock().getContainerSize()).mapToObj(i->n.stock().getItem(i)).filter(s->s.is(ModItems.STONE_KNIFE)).findFirst().orElseThrow():n.getMainHandItem();var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setPos(n.position().add(1,0,0));var body=dev.primitivesurvival.carcass.Carcasses.create(h.getLevel(),cow);n.huntVictim=cow.getUUID();cow.discard();n.setTarget(null);n.cargo.clearContent();n.nextWork=0;CampLife.update(n,h.getLevel());check(h,!n.cargo.isEmpty()&&knife.getDamageValue()==1&&n.behavior.equals("butcher"),"A real main-hand or stored backup knife still harvests the corpse with exactly one durability wear");body.discard();}h.succeed();
    }
    @GameTest public void deadMemberSnapshotCannotDropOverflowDuringArmorMigrationOnEntityLoad(GameTestHelper h){
        var n=npc(h,new UUID(133,75));n.tradeAllowed(player(h));n.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Archery.LONGBOW));n.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(ModItems.STONE_KNIFE));for(int i=0;i<n.stock().getContainerSize();i++)n.stock().setItem(i,new ItemStack(Items.DIRT,64));var old=save(n,h);CampLedger.get(h.getLevel()).died(n.campId(),n.getUUID());var bounds=n.getBoundingBox().inflate(8);int before=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).size();n.discard();var restored=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.LOAD);restored.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),old));h.getLevel().addFreshEntity(restored);check(h,restored.isRemoved()&&h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).size()==before,"Native entity-load migration rejects recorded dead members before touching or dropping any saved inventory");h.succeed();
    }
}
