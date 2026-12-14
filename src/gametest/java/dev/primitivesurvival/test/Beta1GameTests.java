package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.mounts.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;

public final class Beta1GameTests {
    @GameTest public void mountedLongswordsCannotHitOwnMountButStillDamageEnemies(GameTestHelper h){
        var p=player(h);
        for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE)){
            var mount=horse(h,type);mount.tameWithName(p);mount.setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE));p.startRiding(mount);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("iron_longsword")));for(int i=0;i<30;i++)p.doTick();float health=mount.getHealth();int wear=p.getMainHandItem().getDamageValue();p.attack(mount);
            check(h,mount.getHealth()==health&&p.getMainHandItem().getDamageValue()==wear,"An own-mount direct attack is rejected before sword wear");check(h,!mount.hurtServer(h.getLevel(),mount.damageSources().playerAttack(p),5)&&mount.getHealth()==health,"Server also rejects rider melee delivered as sweep damage");
            var enemy=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);enemy.setPos(mount.getX(),mount.getY(),mount.getZ()+1);enemy.setNoAi(true);h.getLevel().addFreshEntity(enemy);p.setPos(mount.getX(),mount.getY()+.5,mount.getZ());p.setOnGround(true);p.setSpeed(.1F);p.setDeltaMovement(Vec3.ZERO);float before=enemy.getHealth();p.attack(enemy);check(h,enemy.getHealth()<before&&mount.getHealth()==health,"A real native sword attack damages an enemy while its sweep leaves the current mount intact");
            p.stopRiding();mount.setInvulnerableTime(0);mount.damageCooldownTime=0;check(h,mount.hurtServer(h.getLevel(),mount.damageSources().playerAttack(p),1),"Dismounted attacks retain normal damage");p.startRiding(mount);mount.setInvulnerableTime(0);mount.damageCooldownTime=0;check(h,mount.hurtServer(h.getLevel(),mount.damageSources().inFire(),1),"Environmental damage is unchanged while riding");p.stopRiding();enemy.discard();mount.discard();
        }h.succeed();
    }
    @GameTest public void boundBolaPersistsAndReturnsExactlyOnceOnRelease(GameTestHelper h){
        var m=horse(h,EntityTypes.HORSE);var bola=new ItemStack(Mounts.BOLA);bola.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Bound bola"));check(h,Mounts.state(m).capture(bola),"Physical bola can bind horse");var loaded=reload(m);check(h,Mounts.state(loaded).binding().getHoverName().getString().equals("Bound bola"),"Bound physical item preserves components through save");
        int before=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,m.getBoundingBox().inflate(3),e->e.getItem().is(Mounts.BOLA)).size();Mounts.state(m).releaseBinding();Mounts.state(m).releaseBinding();
        check(h,Mounts.state(m).binding().isEmpty()&&h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,m.getBoundingBox().inflate(3),e->e.getItem().is(Mounts.BOLA)).size()==before+1,"Two release attempts return one item");h.succeed();
    }
    @GameTest public void campDefendersAssistWithoutAngeringAnotherCamp(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(2,3,2));UUID id=UUID.randomUUID();var a=npc(h,"woodland",id,at);var ally=npc(h,"woodland",id,at);var other=npc(h,"woodland",UUID.randomUUID(),at.offset(5,0,0));a.tradeAllowed(p);ally.tradeAllowed(p);other.tradeAllowed(p);
        check(h,a.hurtServer(h.getLevel(),a.damageSources().playerAttack(p),1)&&a.getTarget()==p&&ally.getTarget()==p&&other.getTarget()==null,"Only same-camp defenders join retaliation");check(h,a.hostile(p)&&ally.hostile(p)&&!other.hostile(p),"Relations remain camp-local");a.setHealth(9);check(h,Math.abs(reload(a).getHealth()-9)<.001,"Hurt NPC does not heal on load");h.succeed();
    }
    @GameTest public void legacyChestContentsMoveToPermanentSaddleBagsWithoutLoss(GameTestHelper h){
        var donkey=(AbstractChestedHorse)horse(h,EntityTypes.DONKEY);donkey.setChest(true);((MountAccess)donkey).primitive$cargo().setItem(14,new ItemStack(Items.DIAMOND,7));Mounts.state(donkey).tick();check(h,!donkey.hasChest()&&((MountAccess)donkey).primitive$cargo().getItem(14).getCount()==7,"Old chest contents stay in their original slots");
        check(h,h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,donkey.getBoundingBox().inflate(3),e->e.getItem().is(Items.CHEST)).stream().mapToInt(e->e.getItem().getCount()).sum()==1,"Old chest itself is returned once");Mounts.state(donkey).tick();var loaded=reload(donkey);check(h,((MountAccess)loaded).primitive$cargo().getItem(14).getCount()==7&&!loaded.hasChest(),"Converted cargo persists without chest");h.succeed();
    }
    private static void check(GameTestHelper h,boolean value,String message){h.assertTrue(value,Component.literal(message));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,3,2))));return p;}
    private static int count(ServerPlayer p,Item item){int n=0;for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(item))n+=p.getInventory().getItem(i).getCount();for(var s:MaterialPouch.get(p).items)if(s.is(item))n+=s.getCount();return n;}
    private static net.minecraft.nbt.CompoundTag save(Entity e){var o=TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,e.registryAccess());e.saveWithoutId(o);return o.buildResult();}
    @SuppressWarnings("unchecked") private static <T extends Entity> T reload(T entity){var e=(T)entity.getType().create(entity.level(),EntitySpawnReason.LOAD);e.load(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,entity.registryAccess(),save(entity)));return e;}
    private static AbstractHorse horse(GameTestHelper h,EntityType<? extends AbstractHorse> type){var m=type.create(h.getLevel(),EntitySpawnReason.COMMAND);m.setNoAi(true);m.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(3,3,3))));h.getLevel().addFreshEntity(m);return m;}
    private static TribeNpc npc(GameTestHelper h,String culture,UUID camp,BlockPos home){
        h.getLevel().setBlock(home,CampStandard.BLOCK.defaultBlockState(),3);((CampStandard.Marker)h.getLevel().getBlockEntity(home)).configure(camp,culture);var n=Tribes.TYPES.get(culture.equals("neanderthal")?"neanderthal":"tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);n.setNoAi(true);n.setPos(Vec3.atCenterOf(home.offset(1,0,0)));n.configure(camp,culture,home,false);h.getLevel().addFreshEntity(n);return n;
    }
    @GameTest public void onlyWoodContainingToolsLeaveFuel(GameTestHelper h){
        var p=player(h);
        for(Item item:List.of(ModItems.SAND_SEPARATOR,ModItems.CHERT_FLAKE,ModItems.OBSIDIAN_FLAKE,ModItems.GRANITE_PEBBLE,Minerals.WHETSTONE))check(h,!ToolWear.leavesKindling(new ItemStack(item)),"No wood in "+item);
        for(Item item:List.of(ModItems.STONE_AXE,ModItems.BOW_DRILL,ModItems.IRON_HAMMER,Items.IRON_AXE,Items.FISHING_ROD))check(h,ToolWear.leavesKindling(new ItemStack(item)),"Wooden handle retained for "+item);
        var pan=new ItemStack(ModItems.SAND_SEPARATOR);pan.setDamageValue(pan.getMaxDamage()-1);pan.hurtAndBreak(1,h.getLevel(),p,s->{});check(h,pan.isEmpty()&&count(p,ModItems.KINDLING)==0,"A broken ceramic pan cannot become fuel");
        var axe=new ItemStack(Items.IRON_AXE);axe.setDamageValue(axe.getMaxDamage()-1);axe.hurtAndBreak(1,h.getLevel(),p,s->{});check(h,axe.isEmpty()&&count(p,ModItems.KINDLING)==1,"Native metal axe returns only its wooden handle");h.succeed();
    }
    @GameTest public void chickensHaveExactlyFourFeathersInPersistentCarcass(GameTestHelper h){
        var chicken=EntityTypes.CHICKEN.create(h.getLevel(),EntitySpawnReason.COMMAND);var body=Carcasses.create(h.getLevel(),chicken);
        check(h,body.getItem(1).is(Items.FEATHER)&&body.getItem(1).getCount()==4&&body.getItem(0).getCount()==1,"Adult chicken gives4 feathers and one meat for its small body");var loaded=reload(body);check(h,loaded.getItem(1).getCount()==4,"Feathers persist");chicken.setBaby(true);var baby=Carcasses.create(h.getLevel(),chicken);check(h,baby.getItem(1).getCount()==2&&baby.getItem(0).getCount()==1,"Chick has one meat, half the feathers and no mature materials");h.succeed();
    }
    @GameTest public void oneDropClearsTimedAndOrdinaryItemsWithoutSecondConsumption(GameTestHelper h){
        var p=player(h);
        for(Item item:List.of(Torches.ITEM,Lanterns.ITEM,ModItems.EMBER,ModItems.BRANCH)){
            var s=new ItemStack(item);Torches.start(s);p.getInventory().setItem(p.getInventory().getSelectedSlot(),s);p.drop(false);
            check(h,p.getMainHandItem().isEmpty(),"One native drop clears "+item);p.drop(false);check(h,p.getMainHandItem().isEmpty(),"Second drop spends nothing");
        }h.succeed();
    }
    @GameTest public void bolasCraftFreelyAndLaunchOnePhysicalItem(GameTestHelper h){
        var p=player(h);p.getInventory().setItem(0,new ItemStack(ModItems.ROPE,1));p.getInventory().setItem(1,new ItemStack(ModItems.STONE_PEBBLE,3));
        check(h,HandCrafting.select(p,"primitive_survival:bola").isEmpty()&&HandCrafting.craft(p,"primitive_survival:bola",1,Map.of()).equals("crafted:1"),"Native hand book crafts bola from exact materials");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Mounts.BOLA,2));Mounts.BOLA.use(h.getLevel(),p,InteractionHand.MAIN_HAND);
        check(h,p.getMainHandItem().getCount()==1&&h.getLevel().getEntitiesOfClass(BolaEntity.class,p.getBoundingBox().inflate(3)).size()==1,"Throw consumes exactly one and launches one");h.succeed();
    }
    @GameTest public void captureRequiresAdultWildMountAndExpiresAcrossSave(GameTestHelper h){
        for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE)){
            var m=horse(h,type);var state=Mounts.state(m);check(h,state.capture()&&state.captured()&&((MountAccess)m).primitive$mountPhase()==1,"Supported wild mount captured");check(h,!state.capture(),"Cannot refresh active capture");
            var copy=reload(m);check(h,Mounts.state(copy).captured(),"Capture deadline survives save");var expired=save(m);expired.putLong("PrimitiveCaptureUntil",h.getLevel().getGameTime());copy.load(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,m.registryAccess(),expired));check(h,!Mounts.state(copy).captured(),"Expired saved capture stays expired");
            var baby=horse(h,type);baby.setBaby(true);check(h,!Mounts.state(baby).capture(),"Baby not captured");m.setTamed(true);check(h,!state.capture(),"Tamed mount not captured");
        }h.succeed();
    }
    @GameTest public void untamedRidingIsUncontrolledAndDismountRequiresRecapture(GameTestHelper h){
        var p=player(h);var m=horse(h,EntityTypes.HORSE);var state=Mounts.state(m);check(h,state.capture()&&p.startRiding(m),"Captured horse accepts rider");state.begin(p);
        check(h,state.riding()&&!state.captured()&&state.required()>=400&&state.required()<=800&&m.getControllingPassenger()==null,"Bola releases;400..800 tick bucking cannot be steered");
        state.tick();state.tick();var restored=reload(m);check(h,Mounts.state(restored).required()==state.required()&&Mounts.state(restored).elapsed()==2,"Only actual ridden progress persists");p.stopRiding();state.tick();check(h,!state.busy()&&!m.isTamed()&&state.elapsed()==0&&state.capture(),"Dismount fails and requires a new capture");h.succeed();
    }
    @GameTest public void continuousRidingTamesAtExactDeadlineAndPreservesOwner(GameTestHelper h){
        var p=player(h);var m=horse(h,EntityTypes.MULE);var state=Mounts.state(m);state.capture();p.startRiding(m);state.begin(p);int ticks=state.required();
        for(int i=0;i<ticks-1;i++)state.tick();check(h,!m.isTamed(),"No early taming");state.tick();check(h,m.isTamed()&&!state.busy()&&m.getOwnerReference().getUUID().equals(p.getUUID()),"Exact actual tick deadline tames with native owner");
        var loaded=reload(m);check(h,loaded.isTamed()&&loaded.getOwnerReference().getUUID().equals(p.getUUID()),"Native taming owner persists");h.succeed();
    }
    @GameTest public void reinsUseDedicatedSlotWithoutSpendingRope(GameTestHelper h){
        var p=player(h);
        for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE)){
            var m=horse(h,type);m.tameWithName(p);var contents=((MountAccess)m).primitive$cargo();var menu=new HorseInventoryMenu(2,p.getInventory(),contents,m,m.getInventoryColumns());var slot=menu.slots.get(1);
            check(h,slot.mayPlace(new ItemStack(ModItems.ROPE))&&!slot.mayPlace(new ItemStack(Items.LEAD))&&slot.getMaxStackSize()==1,"Dedicated reins slot accepts only one existing rope");slot.setByPlayer(new ItemStack(ModItems.ROPE));p.startRiding(m);
            check(h,!m.isSaddled()&&m.getControllingPassenger()==p&&m.canJump(),"Reins allow native control and jump without a saddle");for(int i=0;i<20;i++)Mounts.state(m).tick();check(h,slot.getItem().getCount()==1,"Reins are not consumed");var loaded=reload(m);check(h,((MountAccess)loaded).primitive$hasReins()&&Mounts.state(loaded).reins.getItem(0).is(ModItems.ROPE),"Reins persist and synchronize");p.stopRiding();
        }h.succeed();
    }
    @GameTest public void saddlesProvideSpecializedPersistentCargoAndRejectChests(GameTestHelper h){
        var p=player(h);int i=0;
        for(var type:List.of(EntityTypes.HORSE,EntityTypes.MULE,EntityTypes.DONKEY)){
            var m=horse(h,type);m.tameWithName(p);var contents=((MountAccess)m).primitive$cargo();int size=new int[]{9,15,18}[i++];check(h,contents.getContainerSize()==size,"Native cargo capacity "+size);
            var menu=new HorseInventoryMenu(2,p.getInventory(),contents,m,m.getInventoryColumns());check(h,!menu.getSlot(2).mayPlace(new ItemStack(Items.APPLE)),"Cargo requires saddle");m.setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE));check(h,menu.getSlot(2).mayPlace(new ItemStack(Items.APPLE)),"Equipping native saddle enables bags");
            contents.setItem(size-1,new ItemStack(Items.DIAMOND,3));var loaded=reload(m);check(h,((MountAccess)loaded).primitive$cargo().getItem(size-1).getCount()==3,"Last cargo slot survives native entity save");
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.CHEST));m.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);check(h,p.getMainHandItem().getCount()==1&&(!(m instanceof AbstractChestedHorse old)||!old.hasChest()),"Chest attachment is rejected without spending it");
        }h.succeed();
    }
    @GameTest public void buckingRejectsLavaAndCliffPaths(GameTestHelper h){
        var m=horse(h,EntityTypes.HORSE);var at=h.absolutePos(new BlockPos(3,3,3));
        for(int x=-2;x<=4;x++)for(int z=-2;z<=2;z++)h.getLevel().setBlock(at.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);
        var nodes=List.of(new Node(at.getX(),at.getY(),at.getZ()),new Node(at.getX()+1,at.getY(),at.getZ()),new Node(at.getX()+2,at.getY(),at.getZ()));var path=new Path(nodes,at.offset(2,0,0),true);
        check(h,Mounts.state(m).safe(path),"Safe supported ground path is accepted");h.getLevel().setBlock(at.offset(1,-1,0),Blocks.LAVA.defaultBlockState(),2);check(h,!Mounts.state(m).safe(path),"Lava path rejected");h.getLevel().setBlock(at.offset(1,-1,0),Blocks.AIR.defaultBlockState(),2);check(h,!Mounts.state(m).safe(path),"Unsupported cliff path rejected");h.succeed();
    }
    @GameTest public void buckingAcceptsDryOneBlockSlopesInBothDirections(GameTestHelper h){
        var m=horse(h,EntityTypes.HORSE);var at=h.absolutePos(new BlockPos(3,3,3));
        for(int x=-2;x<=4;x++)for(int z=-2;z<=2;z++)for(int y=-3;y<=(x>=1?0:-1);y++)h.getLevel().setBlock(at.offset(x,y,z),Blocks.STONE.defaultBlockState(),2);
        var lower=new Node(at.getX(),at.getY(),at.getZ());var upper=new Node(at.getX()+1,at.getY()+1,at.getZ());var end=new Node(at.getX()+2,at.getY()+1,at.getZ());
        var up=new Path(List.of(lower,upper,end),at.offset(2,1,0),true);var down=new Path(List.of(end,upper,lower),at,true);
        check(h,Mounts.state(m).safe(up)&&Mounts.state(m).safe(down),"A supported dry one-block slope is safe uphill and downhill");
        for(var fluid:List.of(Blocks.WATER,Blocks.LAVA)){
            h.getLevel().setBlock(at.offset(0,-1,1),fluid.defaultBlockState(),2);
            check(h,!Mounts.state(m).safe(up)&&!Mounts.state(m).safe(down),"A fluid along the lower slope edge remains unsafe: "+fluid);
        }
        h.getLevel().setBlock(at.offset(0,-1,1),Blocks.AIR.defaultBlockState(),2);h.getLevel().setBlock(at.offset(0,-2,1),Blocks.AIR.defaultBlockState(),2);
        check(h,!Mounts.state(m).safe(up),"A two-block drop at the slope edge remains unsafe");h.succeed();
    }
    @GameTest public void culturalAppearanceAndIndependentCampPoliticsPersist(GameTestHelper h){
        var p=player(h);var home=h.absolutePos(new BlockPos(2,3,2));var a=npc(h,"woodland",UUID.randomUUID(),home);var b=npc(h,"woodland",UUID.randomUUID(),home.offset(5,0,0));check(h,a.tradeAllowed(p)&&b.tradeAllowed(p)&&!a.hostile(p),"Same culture camps initially neutral");
        var ledger=CampLedger.get(h.getLevel());ledger.anger(a.campId(),p.getUUID());check(h,a.hostile(p)&&!b.hostile(p),"Only the offending camp becomes hostile");var copy=reload(a);check(h,copy.appearance().equals(a.appearance())&&copy.campId().equals(a.campId())&&copy.culture().equals(a.culture()),"Native save preserves exact existing preset and camp");
        var j=CampLedger.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,ledger).getOrThrow();var saved=CampLedger.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,j).getOrThrow();check(h,saved.hostile(a.campId(),p.getUUID())&&!saved.hostile(b.campId(),p.getUUID()),"Ledger codec preserves independent hostility");h.succeed();
    }
    @GameTest public void legitimateAndUndetectedCounterfeitTradesAreAtomic(GameTestHelper h){
        var p=player(h);var n=npc(h,"woodland",UUID.randomUUID(),h.absolutePos(new BlockPos(2,3,2)));n.stock().clearContent();n.stock().setItem(0,new ItemStack(ModItems.ROPE,16));n.stock().setItem(1,new ItemStack(Minerals.GOLD_COIN,7));p.getInventory().setItem(0,new ItemStack(Minerals.GOLD_COIN,6));
        var menu=new TradeMenu(7,p.getInventory(),n);p.containerMenu=menu;propose(menu,p,TradeMenu.inventorySlot(0),5,8);var rolls=new AtomicInteger();check(h,CampMarket.exchange(p,n,menu.give,menu.take,()->{rolls.incrementAndGet();return 1;})==6&&count(p,Minerals.GOLD_COIN)==1&&count(p,ModItems.ROPE)==8&&rolls.get()==0,"Real gold exchanges finite NPC stock without a counterfeit roll");menu.removed(p);
        p.getInventory().clearContent();MaterialPouch.get(p).setItem(0,new ItemStack(Minerals.COUNTERFEIT_GOLD_COIN,10));menu=new TradeMenu(8,p.getInventory(),n);p.containerMenu=menu;menu.clickMenuButton(p,2);propose(menu,p,36,5,8);check(h,CampMarket.exchange(p,n,menu.give,menu.take,()->1)==6&&count(p,Minerals.COUNTERFEIT_GOLD_COIN)==5&&count(p,ModItems.ROPE)==8&&!n.hostile(p)&&n.stock().items.stream().noneMatch(s->s.is(ModItems.ROPE)),"Undetected offered fakes exchange exactly once from the pouch; stock cannot regenerate");menu.removed(p);h.succeed();
    }
    @GameTest public void counterfeitDetectionCancelsAndAngersOnlyThatCamp(GameTestHelper h){
        var p=player(h);var home=h.absolutePos(new BlockPos(2,3,2));var n=npc(h,"woodland",UUID.randomUUID(),home);var b=npc(h,"woodland",UUID.randomUUID(),home.offset(5,0,0));b.tradeAllowed(p);p.getInventory().setItem(0,new ItemStack(Minerals.COUNTERFEIT_GOLD_COIN,5));n.stock().clearContent();n.stock().setItem(0,new ItemStack(ModItems.ROPE,8));var menu=new TradeMenu(7,p.getInventory(),n);p.containerMenu=menu;propose(menu,p,TradeMenu.inventorySlot(0),5,8);
        check(h,CampMarket.exchange(p,n,menu.give,menu.take,()->0)==3,"Detection rejects both sides before commit");menu.removed(p);check(h,count(p,Minerals.COUNTERFEIT_GOLD_COIN)==5&&count(p,ModItems.ROPE)==0&&n.stock().getItem(0).getCount()==8,"Cancellation restores the exact escrowed payment and NPC goods");check(h,n.hostile(p)&&!b.hostile(p)&&!n.tradeAllowed(p)&&b.tradeAllowed(p),"Same culture is not a political alliance");check(h,CampMarket.exchange(p,n,menu.give,menu.take,()->1)==4,"Stale exchange cannot trade with a hostile NPC");h.succeed();
    }
    @GameTest public void fullInventoriesFailBeforeSpendingOrDetection(GameTestHelper h){
        var p=player(h);var n=npc(h,"woodland",UUID.randomUUID(),h.absolutePos(new BlockPos(2,3,2)));for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.BEDROCK,64));for(int i=0;i<54;i++)MaterialPouch.get(p).setItem(i,new ItemStack(Items.BEDROCK,64));p.getInventory().setItem(0,new ItemStack(Minerals.COUNTERFEIT_GOLD_COIN,64));var rolls=new AtomicInteger();
        n.stock().clearContent();n.stock().setItem(0,new ItemStack(ModItems.ROPE,8));var menu=new TradeMenu(7,p.getInventory(),n);p.containerMenu=menu;propose(menu,p,TradeMenu.inventorySlot(0),5,8);check(h,CampMarket.exchange(p,n,menu.give,menu.take,()->{rolls.incrementAndGet();return 0;})==5,"Capacity is checked before detection");menu.removed(p);check(h,rolls.get()==0&&p.getInventory().getItem(0).getCount()==64&&!n.hostile(p)&&n.stock().getItem(0).getCount()==8,"Full inventories restore all real items without spending or detection");h.succeed();
    }
    private static void propose(TradeMenu menu,ServerPlayer p,int source,int coins,int goods){
        menu.clicked(source,0,ContainerInput.PICKUP,p);for(int i=0;i<coins;i++)menu.clicked(TradeMenu.GIVE_START,1,ContainerInput.PICKUP,p);if(!menu.getCarried().isEmpty())menu.clicked(source,0,ContainerInput.PICKUP,p);
        menu.clicked(TradeMenu.NPC_START,0,ContainerInput.PICKUP,p);for(int i=0;i<goods;i++)menu.clicked(TradeMenu.TAKE_START,1,ContainerInput.PICKUP,p);if(!menu.getCarried().isEmpty())menu.clicked(TradeMenu.NPC_START,0,ContainerInput.PICKUP,p);
    }
    @GameTest public void campDestructionDeathsAndNpcCarcassesCannotRespawnLoot(GameTestHelper h){
        var p=player(h);var home=h.absolutePos(new BlockPos(2,3,2));var n=npc(h,"woodland",UUID.randomUUID(),home);check(h,n.tradeAllowed(p),"Camp registered");var actualGear=n.getMainHandItem().copy();var old=save(n);n.hurtServer(h.getLevel(),n.damageSources().playerAttack(p),1000);var c=CampLedger.get(h.getLevel()).get(n.campId());check(h,Boolean.FALSE.equals(c.members().get(n.getUUID().toString())),"Death recorded");
        var bodies=h.getLevel().getEntitiesOfClass(CarcassEntity.class,new AABB(home).inflate(4));check(h,bodies.stream().anyMatch(e->e.species().equals("primitive_survival:tribesman")&&ItemStack.matches(e.getItem(0),actualGear)),"NPC corpse preserves the actual randomly generated weapon and every component");
        var duplicate=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.LOAD);duplicate.load(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),old));check(h,!duplicate.tradeAllowed(p)&&duplicate.isRemoved(),"Old entity snapshot cannot resurrect a recorded dead member");
        h.getLevel().removeBlock(home,false);check(h,CampLedger.get(h.getLevel()).get(n.campId()).destroyed(),"Destroyed standard persists as destroyed camp");h.succeed();
    }
    @GameTest public void neanderthalsUseSeparateBodyAndOnlyStoneWeapons(GameTestHelper h){
        var p=player(h);var n=npc(h,"neanderthal",UUID.randomUUID(),h.absolutePos(new BlockPos(2,3,2)));check(h,n.barbarian()&&n.hostile(p)&&!n.tradeAllowed(p)&&n.getMaxHealth()>24&&n.getBbWidth()>.6&&n.getBbHeight()<1.8&&n.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE)>.3,"Distinct stout stronger hostile NPC");
        check(h,n.getMainHandItem().is(ModItems.STONE_AXE),"Melee uses stone");n.configure(n.campId(),"neanderthal",n.getHomePosition(),true);check(h,n.getMainHandItem().is(ModItems.STONE_SPEAR)&&!n.ranged(),"Old ranged configuration becomes melee with the existing stone spear");n.performRangedAttack(p,1);check(h,h.getLevel().getEntitiesOfClass(dev.primitivesurvival.combat.JavelinEntity.class,n.getBoundingBox().inflate(3)).isEmpty(),"Neanderthals no longer launch javelins");h.succeed();
    }
    @GameTest public void campGenerationIsSparseDeterministicAndTerrainSafe(GameTestHelper h){
        int total=0;var cells=new HashSet<String>();int spacing=TribeData.get().spacing();for(int x=-64;x<64;x++)for(int z=-64;z<64;z++)if(BetaCampFeature.candidate(42,x,z)){total++;check(h,cells.add(Math.floorDiv(x,spacing)+":"+Math.floorDiv(z,spacing)),"At most one candidate per region");check(h,BetaCampFeature.candidate(42,x,z),"Deterministic candidate");}check(h,total==16,"One jittered candidate in each of16 complete regions");
        var at=h.absolutePos(new BlockPos(8,16,8));for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++){h.getLevel().setBlock(at.offset(x,-1,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);for(int y=0;y<6;y++)h.getLevel().setBlock(at.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);}h.getLevel().setBlock(at.offset(2,-1,0),Blocks.WATER.defaultBlockState(),2);check(h,!BetaCampFeature.placeCamp(h.getLevel(),at,"woodland",net.minecraft.util.RandomSource.create(0)),"Water site rejected without modifying it");h.succeed();
    }
    @GameTest public void exactLegacyCampsRetireButEditedStructuresSurvive(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(8,8,8));
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
            h.getLevel().setBlock(at.offset(dx,3,dz),Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.BROWN).defaultBlockState(),2);
            if(Math.abs(dx)==2||Math.abs(dz)==2)for(int dy=0;dy<3;dy++){if(dz==2&&dx==0&&dy<2)continue;h.getLevel().setBlock(at.offset(dx,dy,dz),(Math.abs(dx)==2&&Math.abs(dz)==2?Blocks.OAK_LOG:Blocks.OAK_PLANKS).defaultBlockState(),2);}
        }
        h.getLevel().setBlock(at.offset(3,0,0),Blocks.CAMPFIRE.defaultBlockState(),2);
        var edited=at.offset(-2,0,-2);h.getLevel().setBlock(edited,Blocks.BRICKS.defaultBlockState(),2);
        check(h,!Tribes.removeLegacyCamp(h.getLevel(),at)&&h.getLevel().getBlockState(at.above(3)).is(Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.BROWN)),"Edited old structures are preserved in full");
        h.getLevel().setBlock(edited,Blocks.OAK_LOG.defaultBlockState(),2);
        check(h,Tribes.removeLegacyCamp(h.getLevel(),at)&&h.getLevel().getBlockState(at.above(3)).isAir()&&h.getLevel().getBlockState(at.offset(3,0,0)).isAir(),"Only exact retired camp footprint is removed");h.succeed();
    }

}
