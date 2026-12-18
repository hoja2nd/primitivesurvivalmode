package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
public final class FireRoaming2814GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    public static BlockHitResult hit(BlockPos at){return new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false);}
    public static WanderingTrader trader(net.minecraft.server.level.ServerLevel w,Vec3 at){w.setBlock(BlockPos.containing(at).below(),Blocks.STONE.defaultBlockState(),2);var n=EntityTypes.WANDERING_TRADER.create(w,EntitySpawnReason.COMMAND);n.setPos(at);n.setNoAi(true);n.setDespawnDelay(48000);n.setPersistenceRequired();w.addFreshEntity(n);((RoamingTraderAccess)n).roaming().prepare();return n;}
    private static int torches(net.minecraft.server.level.ServerPlayer p){return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(Torches.ITEM)).mapToInt(ItemStack::getCount).sum();}
    @GameTest public void bothHandsLightOneTorchFromRealCampfireHearthsAndInstalledLamps(GameTestHelper h){
        var p=Molar2812GameTests.player(h);var at=h.absolutePos(new BlockPos(3,150,3));
        for(var block:List.of(Blocks.CAMPFIRE,Facilities.BLOCKS[Facilities.SMALL],Facilities.BLOCKS[Facilities.LARGE],Lanterns.BLOCK,Lanterns.STONE_BLOCK))for(var hand:InteractionHand.values()){
            p.getInventory().clearContent();h.getLevel().setBlock(at,block.defaultBlockState().setValue(BlockStateProperties.LIT,true),3);var be=h.getLevel().getBlockEntity(at);if(be instanceof FacilityBlockEntity f)f.burn=500;if(be instanceof Lanterns.LanternEntity lamp)lamp.set(Lanterns.ignite(Lanterns.refill(new ItemStack(block==Lanterns.BLOCK?Lanterns.ITEM:Lanterns.STONE_ITEM),LightingClock.now()),LightingClock.now()));
            var input=new ItemStack(ModItems.UNLIT_TORCH);input.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Preserved torch"));p.setItemInHand(hand,input);check(h,FireTransfer.use(p,h.getLevel(),hand,hit(at)).consumesAction()&&p.getItemInHand(hand).is(Torches.ITEM)&&p.getItemInHand(hand).get(ModComponents.TORCH_DEADLINE)==LightingClock.now()+Torches.LIFETIME_MILLIS&&p.getItemInHand(hand).getHoverName().getString().equals("Preserved torch"),"Each actual burning source transforms one held torch with its name and full existing lifetime");
            p.setItemInHand(hand,new ItemStack(ModItems.UNLIT_TORCH,3));int before=torches(p);FireTransfer.use(p,h.getLevel(),hand,hit(at));check(h,p.getItemInHand(hand).getCount()==2&&torches(p)==before+1,"A stacked unlit torch consumes only one and returns one lit torch to inventory");
        }h.succeed();
    }
    @GameTest public void coldAndWaterloggedOrExpiredSourcesCannotLightTorches(GameTestHelper h){
        var p=Molar2812GameTests.player(h);var at=h.absolutePos(new BlockPos(3,150,3));p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.UNLIT_TORCH,2));
        for(var state:List.of(Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT,false),Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.WATERLOGGED,true),Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),Blocks.STONE.defaultBlockState())){h.getLevel().setBlock(at,state,3);check(h,FireTransfer.use(p,h.getLevel(),InteractionHand.MAIN_HAND,hit(at))==InteractionResult.PASS&&p.getMainHandItem().getCount()==2,"A cold/wet/non-fire block spends nothing");}
        h.getLevel().setBlock(at,Lanterns.BLOCK.defaultBlockState().setValue(Lanterns.LIT,true),3);var lamp=(Lanterns.LanternEntity)h.getLevel().getBlockEntity(at);lamp.deadline=LightingClock.now()-1;check(h,FireTransfer.use(p,h.getLevel(),InteractionHand.MAIN_HAND,hit(at))==InteractionResult.PASS,"Server checks actual lantern lifetime despite stale lit state");h.succeed();
    }
    @GameTest public void offhandTorchPrecedesOpeningTheHearth(GameTestHelper h) {
        var p = Molar2812GameTests.player(h);
        var at = h.absolutePos(new BlockPos(3,150,3));
        var w = h.getLevel();
        var torch = new ItemStack(Torches.ITEM);
        Torches.start(torch);
        p.setItemInHand(InteractionHand.OFF_HAND, torch);
        var before = torch.copy();
        for (int type : new int[]{Facilities.SMALL, Facilities.LARGE}) {
            w.setBlock(at, Facilities.BLOCKS[type].defaultBlockState(), 3);
            var f = (FacilityBlockEntity)w.getBlockEntity(at);
            p.setItemInHand(InteractionHand.MAIN_HAND, type == Facilities.SMALL ? ItemStack.EMPTY : new ItemStack(Items.STICK));
            f.setItem(FacilityBlockEntity.FUEL, new ItemStack(ModItems.KINDLING, 3));
            p.gameMode.useItemOn(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit(at));
            check(h, f.burn > 0 && f.getItem(FacilityBlockEntity.FUEL).getCount() == 2 && p.containerMenu == p.inventoryMenu,
                "Main-hand interaction lights the fueled hearth before its menu opens");
            check(h, ItemStack.matches(p.getOffhandItem(), before), "Offhand torch keeps its original lifetime");
        }
        h.succeed();
    }
    @GameTest public void torchIgnitionNeedsRealFuelAndAnOpenSlot(GameTestHelper h){
        var p=Molar2812GameTests.player(h);var at=h.absolutePos(new BlockPos(3,150,3));var torch=new ItemStack(Torches.ITEM);Torches.start(torch);p.setItemInHand(InteractionHand.OFF_HAND,torch);long deadline=torch.get(ModComponents.TORCH_DEADLINE);
        for(int station:new int[]{Facilities.SMALL,Facilities.LARGE}){
            h.getLevel().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);var f=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);for(int i=10;i<f.fuelEnd();i++)f.setItem(i,new ItemStack(ModItems.KINDLING,3));check(h,FireTransfer.use(p,h.getLevel(),InteractionHand.OFF_HAND,hit(at))==InteractionResult.FAIL&&f.burn==0&&f.emberSlot()<0&&f.getItem(10).getCount()==3,"Every occupied fuel grid refuses without making room or spending fuel");
            f.setItem(f.fuelEnd()-1,ItemStack.EMPTY);check(h,FireTransfer.use(p,h.getLevel(),InteractionHand.OFF_HAND,hit(at)).consumesAction()&&f.burn>0&&f.getBlockState().getValue(BlockStateProperties.LIT)&&f.getItem(10).getCount()==2&&f.emberSlot()==f.fuelEnd()-1,"A free fuel cell gains one ember and the original furnace tick consumes exactly one normal fuel");check(h,torch.get(ModComponents.TORCH_DEADLINE)==deadline,"Lighting never resets or consumes the source torch");
            f.clearContent();f.burn=0;h.getLevel().setBlock(at,f.getBlockState().setValue(BlockStateProperties.LIT,false),3);
            check(h,FireTransfer.use(p,h.getLevel(),InteractionHand.OFF_HAND,hit(at))==InteractionResult.FAIL&&f.emberSlot()<0&&f.burn==0,"An empty hearth rejects the torch without creating an ember");
            f.setItem(4,new ItemStack(ModItems.KINDLING));f.setItem(FacilityBlockEntity.EMBER,new ItemStack(Minerals.ASH));
            check(h,FireTransfer.use(p,h.getLevel(),InteractionHand.OFF_HAND,hit(at))==InteractionResult.FAIL&&f.emberSlot()<0,"Ash and fuel outside the fuel grid cannot ignite the hearth");
            var ember=new ItemStack(ModItems.EMBER);Embers.resume(ember,h.getLevel());var before=ember.copy();f.setItem(FacilityBlockEntity.EMBER,ember);
            check(h,FireTransfer.use(p,h.getLevel(),InteractionHand.OFF_HAND,hit(at))==InteractionResult.FAIL&&ItemStack.matches(f.getItem(FacilityBlockEntity.EMBER),before),"The torch leaves an existing ember unchanged when there is no fuel");
            f.setItem(FacilityBlockEntity.FUEL,new ItemStack(ModItems.KINDLING,2));
            check(h,FireTransfer.use(p,h.getLevel(),InteractionHand.OFF_HAND,hit(at)).consumesAction()&&f.burn>0&&f.getItem(FacilityBlockEntity.FUEL).getCount()==1&&f.emberSlot()==FacilityBlockEntity.EMBER
                &&java.util.stream.IntStream.range(FacilityBlockEntity.EMBER,f.fuelEnd()).filter(i->Embers.is(f.getItem(i))).count()==1,"A fueled hearth reuses one ember and burns one actual fuel");
        }h.succeed();
    }
    public static Map<Item,Integer> contents(net.minecraft.world.Container c){var map=new HashMap<Item,Integer>();for(int i=0;i<c.getContainerSize();i++)if(!c.getItem(i).isEmpty())map.merge(c.getItem(i).getItem(),c.getItem(i).getCount(),Integer::sum);return map;}
    @GameTest public void creativeAttacksAndDelayedFatalDebtBothCreateOneTraderCorpseWithAllPossessions(GameTestHelper h){
        var p=Molar2812GameTests.player(h);p.setGameMode(GameType.CREATIVE);
        for(boolean delay:List.of(false,true)){
            var at=h.absoluteVec(new Vec3(2,150,2));p.setPos(at);var n=trader(h.getLevel(),at.add(1,0,0));var state=((RoamingTraderAccess)n).roaming();var stock=state.stock();stock.clearContent();stock.setItem(0,new ItemStack(Minerals.GOLD_COIN,7));stock.setItem(1,new ItemStack(Items.DIAMOND,3));n.getInventory().setItem(0,new ItemStack(Items.BREAD,4));n.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));var weapon=n.getMainHandItem().copy();var appearance=n.getAttached(RoamingTraders.LOOK);var expected=contents(stock);contents(n.getInventory()).forEach((k,v)->expected.merge(k,v,Integer::sum));for(var slot:new EquipmentSlot[]{EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND,EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){var s=n.getItemBySlot(slot);if(!s.isEmpty())expected.merge(s.getItem(),s.getCount(),Integer::sum);}if(!state.reserve().isEmpty())expected.merge(state.reserve().getItem(),state.reserve().getCount(),Integer::sum);
            if(delay)n.addEffect(new MobEffectInstance(BrewingEffects.DELAY,1000));n.hurtServer(h.getLevel(),n.damageSources().playerAttack(p),1000);if(delay){check(h,n.isAlive()&&DelayedDamage.pending(n)>=n.getHealth(),"Creative damage is actually deferred by the existing herbal effect");var debts=n.getAttached(DelayedDamage.DEBTS);n.setAttached(DelayedDamage.DEBTS,debts.stream().map(d->new DelayedDamage.Debt(0,d.amount())).toList());DelayedDamage.tick(n);}
            var corpses=h.getLevel().getEntitiesOfClass(CarcassEntity.class,new AABB(at,at.add(1,1,1)).inflate(8),c->n.getUUID().equals(c.source()));check(h,!n.isAlive()&&corpses.size()==1,"Native fatal death creates exactly one corpse: delay="+delay+" health="+n.getHealth()+" dead="+n.isDeadOrDying()+" bodies="+corpses.size()+" present="+(h.getLevel().getEntity(n.getUUID())!=null));var body=corpses.getFirst();check(h,body.humanoid()&&body.getContainerSize()==36&&!body.toothAvailable()&&contents(body).equals(expected)&&ItemStack.matches(body.getItem(0),weapon),"Shared human inventory retains weapon, armor, finite stock, native bag and reserve potion without a barbarian molar");check(h,h.getLevel().getEntitiesOfClass(ItemEntity.class,n.getBoundingBox().inflate(8)).isEmpty(),"Possessions are not duplicated into ground item drops");var restored=Mercenary288Cases.reload(body);check(h,contents(restored).equals(expected)&&((LivingEntity)restored.clientVisual()).getMainHandItem().is(weapon.getItem())&&appearance.equals(restored.clientVisual().getAttached(RoamingTraders.LOOK)),"Native corpse NBT preserves exact gear and trader appearance");body.removeItemNoUpdate(0);check(h,((LivingEntity)body.clientVisual()).getMainHandItem().isEmpty(),"Taking its weapon clears only that visible hand");DelayedDamage.tick(n);check(h,h.getLevel().getEntitiesOfClass(CarcassEntity.class,n.getBoundingBox().inflate(8),c->n.getUUID().equals(c.source())).size()==1,"A paid fatal debt cannot recreate remains");
        }h.succeed();
    }
    @GameTest public void barbarianVoicesMatchNativeVillagerWithoutChangingNormalTribeVoices(GameTestHelper h){
        try{var n=Mercenary288Cases.npc(h.getLevel(),true,2,150,2);var normal=Mercenary288Cases.npc(h.getLevel(),false,6,150,2);var ambient=TribeNpc.class.getDeclaredMethod("getAmbientSound");var hurt=TribeNpc.class.getDeclaredMethod("getHurtSound",net.minecraft.world.damagesource.DamageSource.class);var death=TribeNpc.class.getDeclaredMethod("getDeathSound");for(var m:List.of(ambient,hurt,death))m.setAccessible(true);check(h,ambient.invoke(n)==net.minecraft.sounds.SoundEvents.VILLAGER_AMBIENT&&hurt.invoke(n,n.damageSources().generic())==net.minecraft.sounds.SoundEvents.VILLAGER_HURT&&death.invoke(n)==net.minecraft.sounds.SoundEvents.VILLAGER_DEATH,"All three barbarian vocal events are exact native villager sounds");check(h,ambient.invoke(normal)!=net.minecraft.sounds.SoundEvents.VILLAGER_AMBIENT,"Normal tribal ambient behavior is preserved");n.discard();normal.discard();}catch(ReflectiveOperationException e){throw new AssertionError(e);}h.succeed();
    }
    @GameTest(maxTicks=80) public void barbariansAndWildAggressorsNoticePermanentlyMaskedTraders(GameTestHelper h){
        var at=h.absoluteVec(new Vec3(2,150,2));var trader=trader(h.getLevel(),at);var n=Mercenary288Cases.npc(h.getLevel(),true,at.x+3,at.y,at.z);CampLedger.get(h.getLevel()).ensure(n.campId(),h.getLevel(),n.blockPosition(),"neanderthal");CampLife.update(n,h.getLevel());check(h,n.getTarget()==trader,"Barbarian target="+n.getTarget()+" visible="+n.getSensing().hasLineOfSight(trader)+" valid="+n.validTarget(trader)+" traderPresent="+(h.getLevel().getEntity(trader.getUUID())!=null));n.discard();
        var animals=new ArrayList<PathfinderMob>();var people=new ArrayList<WanderingTrader>();int i=0;for(var type:List.of(Wildlife.TYPES.get("boar"),Wildlife.TYPES.get("aurochs"),Wildlife.TYPES.get("bear"),EntityTypes.WOLF,EntityTypes.POLAR_BEAR)){var point=at.add(12000+(++i)*5,0,12000);h.getLevel().getServer().getCommands().performPrefixedCommand(h.getLevel().getServer().createCommandSourceStack().withLevel(h.getLevel()).withSuppressedOutput(),"forceload add "+(int)point.x+" "+(int)point.z);var person=trader(h.getLevel(),point);people.add(person);var a=(PathfinderMob)type.create(h.getLevel(),EntitySpawnReason.COMMAND);a.setPos(point.add(0,0,3));a.setNoAi(true);a.setNoGravity(true);h.getLevel().addFreshEntity(a);AnimalBrain.attach(a);animals.add(a);check(h,person.getEffect(ScentMasking.EFFECT).getDuration()==-1&&ScentMasking.multiplier(person,false)==.5&&ScentMasking.nativeMultiplier(a,person)==.5,"Native saved infinite scent mask halves aggressive detection");person.removeAllEffects();((RoamingTraderAccess)person).roaming().prepare();check(h,person.hasEffect(ScentMasking.EFFECT)&&Mercenary288Cases.reload(person).hasEffect(ScentMasking.EFFECT),"Clearing effects and saving cannot remove the trader's permanent mask");}
        h.runAfterDelay(25,()->{for(int j=0;j<animals.size();j++){var a=animals.get(j);AnimalBrain.tick(a);check(h,AnimalBrain.get(a).focus()==people.get(j)&&AnimalBrain.get(a).state()==AnimalBrain.State.ATTACK,"Aggressor="+AnimalBrain.id(a)+" state="+AnimalBrain.get(a).state()+" focus="+AnimalBrain.get(a).focus()+" wanted="+people.get(j)+" distance="+a.distanceToSqr(people.get(j))+" visible="+a.getSensing().hasLineOfSight(people.get(j)));a.discard();people.get(j).discard();}trader.discard();h.succeed();});
    }
}
