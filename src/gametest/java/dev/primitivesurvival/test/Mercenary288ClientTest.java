package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Mercenary288ClientTest implements FabricClientGameTest {
    private static final BlockPos RECALL_SOURCE = new BlockPos(264, 221, 8);
    private static final BlockPos RECALL_DESTINATION = new BlockPos(584, 221, 8);

    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);}
    private static void use(ClientGameTestContext c,Vec3 at){aim(c,at);c.waitTicks(3);c.getInput().holdMouse(3);c.waitTicks(3);c.getInput().releaseMouse(3);}
    private static void slot(ClientGameTestContext c,int slot,ContainerInput input){c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,slot,0,input,mc.player));c.waitTicks(5);}
    private static void equipment(ClientGameTestContext c,int id,boolean helmet,boolean chest,boolean weapon){c.runOnClient(mc->{var b=(CarcassEntity)mc.level.getEntity(id);check(b!=null,"Real synced corpse remains");var n=(TribeNpc)b.clientVisual();check(!n.getItemBySlot(EquipmentSlot.HEAD).isEmpty()==helmet&&!n.getItemBySlot(EquipmentSlot.CHEST).isEmpty()==chest&&!n.getMainHandItem().isEmpty()==weapon,"Real native corpse render equipment changes only for extracted slots");});}
    private static void supply(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, TribeNpc npc) {
        var blade = new ItemStack(ModItems.IRON_KNIFE);
        blade.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,CombatRules.attributes(12,2.8F));
        server.accept(p -> {
            for (int slot=0;slot<9;slot++) npc.mercenaryInventory().setItem(slot,new ItemStack(Items.STICK));
            npc.setNoAi(false);
        });
        for (var gift : List.of(blade,new ItemStack(Items.IRON_LEGGINGS),new ItemStack(Items.APPLE),new ItemStack(Items.BRICK))) {
            server.accept(p -> {
                p.getInventory().setItem(p.getInventory().getSelectedSlot(),gift);
                p.inventoryMenu.broadcastChanges();
            });
            c.waitFor(mc -> mc.player.getMainHandItem().is(gift.getItem()));
            aim(c,npc.position().add(0,1.2,0));
            c.getInput().pressKey(o->o.keyDrop);
            c.waitFor(mc -> mc.player.getMainHandItem().isEmpty());
            c.waitTicks(20);
        }
        server.accept(p -> {
            check(npc.getMainHandItem().is(ModItems.IRON_KNIFE) && npc.getItemBySlot(EquipmentSlot.LEGS).is(Items.IRON_LEGGINGS)
                && npc.mercenaryInventory().getItem(10).is(Items.APPLE) && npc.mercenaryInventory().getItem(11).is(Items.BRICK),
                "Actual Q drops still equip weapons and armor and store supplies in the expanded slots");
        });
        use(c,npc.position().add(0,1.2,0));
        c.waitFor(mc -> mc.gui.screen() instanceof MercenaryScreen && mc.player.containerMenu instanceof MercenaryMenu m && m.state()==1);
        int appleSlot = c.computeOnClient(mc -> {
            var menu = (MercenaryMenu) mc.player.containerMenu;
            var wornWeapon = menu.getSlot(0);
            var leggings = menu.getSlot(4);
            var supplied = menu.slots.stream().filter(s->s.getItem().is(Items.APPLE)).findFirst().orElseThrow();
            check(wornWeapon.x>=130 && wornWeapon.y==22 && leggings.y==wornWeapon.y
                && leggings.x==wornWeapon.x+6*18 && supplied.y==wornWeapon.y+18 && supplied.x==wornWeapon.x+7*18,
                "Equipment and provisions share the top-right grid with corpse equipment positions");
            check(menu.slots.size()==18 && menu.slots.stream().noneMatch(s->s.container==mc.player.getInventory()),
                "The unified mercenary inventory fills two nine-slot rows");
            return supplied.index;
        });
        c.getInput().setCursorPos(2,2);
        c.takeScreenshot("2893-expanded-mercenary-inventory");
        Bread2852ClientTest.hover(c,appleSlot);
        c.getInput().pressKey(o->o.keyDrop);
        c.waitFor(mc -> mc.player.containerMenu.getSlot(appleSlot).getItem().isEmpty());
        Bread2852ClientTest.hover(c,4);
        c.getInput().pressMouse(1);
        c.waitFor(mc -> mc.player.containerMenu.getCarried().is(Items.IRON_LEGGINGS));
        c.getInput().setCursorPos(2,2);
        c.waitTicks(2);
        c.getInput().pressMouse(1);
        c.waitFor(mc -> mc.player.containerMenu.getCarried().isEmpty());
        c.waitTicks(15);
        server.accept(p -> {
            var drops=p.level().getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(6));
            for(var item:List.of(Items.APPLE,Items.IRON_LEGGINGS)) {
                check(drops.stream().filter(drop->drop.getItem().is(item)&&!Mercenaries.isGift(drop))
                    .mapToInt(drop->drop.getItem().getCount()).sum()==1,
                    "Hover Q and click-outside drop one item on the ground without offering it back");
            }
            check(npc.mercenaryInventory().countItem(Items.APPLE)==0 && npc.getItemBySlot(EquipmentSlot.LEGS).isEmpty(),
                "The mercenary does not re-collect withdrawals");
            drops.stream().filter(drop->drop.getItem().is(Items.APPLE)||drop.getItem().is(Items.IRON_LEGGINGS)).forEach(ItemEntity::discard);
        });
        close(c);
    }

    private static void villageDefenseAndRecall(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, TribeNpc npc) {
        var guard = new AtomicReference<TribeNpc>();
        server.accept(p -> {
            npc.commandMode(0);
            npc.setPos(14.5,221,1.5);
            var defender = Mercenary288Cases.campmate(npc,12.5,221,1.5);
            guard.set(defender);
            defender.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            defender.setHealth(200);
            npc.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            npc.setHealth(npc.getMaxHealth());
            p.teleportTo(12.5,221,-1.5);
            defender.setNoAi(false);
            npc.setNoAi(false);
        });
        c.waitTicks(8);
        server.accept(p -> p.attack(guard.get()));
        c.waitTicks(35);
        server.accept(p -> check(guard.get().getTarget()==npc && npc.getLastHurtByMob()==guard.get(),
            "A same-camp defender targets and lands a real strike on the owner's mercenary"));
        c.takeScreenshot("2891-same-camp-defense");
        c.getInput().lookAt(0, 0);
        c.waitTicks(3);
        server.accept(p -> p.teleportTo(25.5,221,18.5));
        c.waitTicks(12);
        server.accept(p -> check(npc.distanceToSqr(p)<25 && npc.getTarget()==null,
            "The fighting mercenary teleports to clear ground near its distant owner and drops the old pursuit"));
        aim(c,npc.position().add(0,1,0));
        c.takeScreenshot("2891-mercenary-recalled-during-combat");
        server.accept(p -> {
            guard.get().discard();
            npc.setNoAi(true);
            npc.commandMode(1);
        });
    }

    private static void recallPad(ServerPlayer player, BlockPos center) {
        for (var at : BlockPos.betweenClosed(center.offset(-7,-1,-7),center.offset(7,2,7))) {
            var block = at.getY() < center.getY() ? Blocks.STONE : Blocks.AIR;
            player.level().setBlock(at, block.defaultBlockState(), 2);
        }
    }

    private static void moveTo(ServerPlayer player, BlockPos at) {
        player.teleportTo(at.getX()+0.5, at.getY(), at.getZ()+0.5);
    }

    private static void checkBehindCamera(ClientGameTestContext c, int entityId, Vec3 landing) {
        c.waitFor(mc -> mc.level.getEntity(entityId) instanceof TribeNpc npc && npc.position().distanceToSqr(landing) < 0.04);
        c.runOnClient(mc -> {
            var camera = mc.gameRenderer.mainCamera();
            var forward = camera.forwardVector();
            var npc = mc.level.getEntity(entityId);
            var bounds = npc.getBoundingBox();
            var point = new Vec3(forward.x() >= 0 ? bounds.maxX : bounds.minX,
                forward.y() >= 0 ? bounds.maxY : bounds.minY, forward.z() >= 0 ? bounds.maxZ : bounds.minZ);
            check(point.subtract(camera.position()).dot(new Vec3(forward.x(), forward.y(), forward.z())) < 0,
                "Expected the complete mercenary behind " + mc.options.getCameraType()
                    + " camera at " + camera.position() + " facing " + forward + " after recall to " + landing);
        });
    }

    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;var recruits=new ArrayList<TribeNpc>();var savedIds=new ArrayList<UUID>();var body=new AtomicReference<CarcassEntity>();var target=new AtomicReference<Mob>();UUID[] owner={null};int[] cost={0},gold={0};
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Belongings mercenaries and armored summon288");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{owner[0]=p.getUUID();Recipe282Cases.reset(p);p.setGameMode(GameType.SURVIVAL);for(var at:BlockPos.betweenClosed(new BlockPos(-8,220,-8),new BlockPos(28,225,20)))p.level().setBlock(at,at.getY()==220?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),2);p.teleportTo(0.5,221,5.5);MaterialPouch.get(p).setItem(0,new ItemStack(Minerals.GOLD_COIN,64));MaterialPouch.get(p).setItem(1,new ItemStack(Minerals.GOLD_COIN,64));p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"primitive test armored_tribesman bronze");var n=p.level().getEntitiesOfClass(TribeNpc.class,p.getBoundingBox().inflate(8)).getFirst();n.setNoAi(true);n.setPos(0.5,221,2.5);n.setOnGround(true);recruits.add(n);cost[0]=Mercenaries.price(n).total();check(n.getItemBySlot(EquipmentSlot.HEAD).is(dev.primitivesurvival.equipment.PlateArmor.ITEMS.get("bronze_helmet")),"Real experimental summon guarantees chosen armor");});
            c.waitTicks(12);use(c,new Vec3(.5,222.2,2.5));c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen);c.takeScreenshot("288-existing-trade-with-mercenary-entry");c.clickScreenButton("용병");c.waitFor(mc->mc.gui.screen() instanceof MercenaryScreen);c.runOnClient(mc->check(((MercenaryMenu)mc.player.containerMenu).price()==cost[0],"Native price data equals authoritative valuation"));c.takeScreenshot("288-item-value-priced-hire-offer");c.clickScreenButton("고용하기");c.waitFor(mc->mc.player.containerMenu instanceof MercenaryMenu m&&m.state()==1);server.accept(p->{check(recruits.getFirst().employer().equals(p.getUUID()),"Actual C2S hire sets employer");gold[0]=MaterialPouch.get(p).getItem(0).getCount()+MaterialPouch.get(p).getItem(1).getCount();check(gold[0]==128-cost[0],"Actual C2S hire charges exactly displayed price once");});c.takeScreenshot("288-hired-owner-command-panel");close(c);
            supply(c,server,recruits.getFirst());
            server.accept(p->{var n=recruits.getFirst();n.setNoAi(false);p.teleportTo(9.5,221,2.5);});c.waitTicks(65);server.accept(p->check(recruits.getFirst().distanceToSqr(p)<20,"Actual Native path follows owner across flat floor"));c.takeScreenshot("288-actual-owner-follow-path");
            server.accept(p->{var n=recruits.getFirst();var a=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);a.setNoAi(true);a.setPos(n.position().add(1,0,0));a.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);a.setHealth(100);p.level().addFreshEntity(a);target.set(a);p.teleportTo(a.getX()+1,221,a.getZ());p.attack(a);});c.waitTicks(18);server.accept(p->{check(recruits.getFirst().getTarget()==target.get(),"Attack-only follower chooses owner actual successful attack");check(target.get().getHealth()<99,"Native follower actually damages designated target");target.get().discard();recruits.getFirst().setNoAi(true);recruits.getFirst().setTarget(null);});c.takeScreenshot("288-attack-only-native-combat");
            server.accept(p->{var n=recruits.getFirst();p.teleportTo(n.getX(),221,n.getZ()+2);MercenaryMenu.open(p,n);});c.waitFor(mc->mc.gui.screen() instanceof MercenaryScreen);c.clickScreenButton("명령: 나와 용병을 공격 지목한 대상도 공격");c.waitTicks(5);server.accept(p->check(recruits.getFirst().commandMode()==1,"Actual C2S defensive command"));c.takeScreenshot("288-owner-selects-defensive-command");close(c);
            server.accept(p->{var n=recruits.getFirst();n.setNoAi(false);var a=EntityTypes.PIG.create(p.level(),EntitySpawnReason.COMMAND);a.setNoAi(true);a.setPos(n.position().add(2,0,0));a.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);a.setHealth(100);p.level().addFreshEntity(a);target.set(a);a.setTarget(p);});c.waitTicks(12);server.accept(p->{check(recruits.getFirst().getTarget()==target.get(),"Defensive follower reacts when a mob merely targets owner before damage");target.get().discard();recruits.getFirst().setNoAi(true);recruits.getFirst().setTarget(null);});c.takeScreenshot("288-defends-owner-on-attack-target-selection");
            villageDefenseAndRecall(c,server,recruits.getFirst());
            for(int i=0;i<2;i++){server.accept(p->{var n=Mercenary288Cases.npc(p.level(),false,p.getX()+1,221,p.getZ());recruits.add(n);MaterialPouch.get(p).setItem(3,new ItemStack(Minerals.GOLD_COIN,64));MercenaryMenu.open(p,n);});c.waitFor(mc->mc.gui.screen() instanceof MercenaryScreen);c.clickScreenButton("고용하기");c.waitFor(mc->mc.player.containerMenu instanceof MercenaryMenu m&&m.state()==1);close(c);}
            server.accept(p->{var fourth=Mercenary288Cases.npc(p.level(),false,p.getX()+1,221,p.getZ());target.set(fourth);MercenaryMenu.open(p,fourth);});c.waitFor(mc->mc.gui.screen() instanceof MercenaryScreen);c.waitTicks(4);c.runOnClient(mc->{check(((MercenaryMenu)mc.player.containerMenu).count()==3,"Actual client sees persistent max roster");mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,0);});c.waitTicks(5);server.accept(p->{check(!((TribeNpc)target.get()).hired()&&MercenaryRoster.get(p.level()).count(p.getUUID())==3,"Forged fourth hire packet rejected on server");});c.takeScreenshot("288-three-member-cap-rejects-fourth");close(c);server.accept(p->target.get().discard());
            // Stay within bare-hand reach of the low, horizontally oriented corpse.
            server.accept(p->{p.teleportTo(0.5,221,5.5);var n=Mercenary288Cases.npc(p.level(),false,.5,221,3.5);n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.IRON_KNIFE));n.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));n.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));n.stock().setItem(0,new ItemStack(Items.APPLE,7));TribeTrade.open(p,n);((TradeMenu)p.containerMenu).take.setItem(0,n.stock().removeItemNoUpdate(0));body.set(Mercenary288Cases.kill(n));check(body.get().getItem(8).is(Items.APPLE)&&body.get().getItem(8).getCount()==7,"Death closes active native trade and returns uncommitted NPC escrow to belongings");p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.inventoryMenu.broadcastChanges();});c.waitTicks(25);equipment(c,body.get().getId(),true,true,true);aim(c,new Vec3(1,221.3,3.5));c.takeScreenshot("288-armored-corpse-before-extraction");aim(c,body.get().getBoundingBox().getCenter());
            c.waitFor(mc->mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit&&hit.getEntity().getId()==body.get().getId(),80);
            c.getInput().holdMouse(3);c.waitTicks(3);c.getInput().releaseMouse(3);
            c.waitFor(mc->mc.gui.screen() instanceof CorpseInventoryScreen);c.takeScreenshot("288-bare-hand-belongings-inventory");slot(c,4,ContainerInput.QUICK_MOVE);equipment(c,body.get().getId(),false,true,true);c.takeScreenshot("288-only-helmet-taken-native-slots");close(c);c.takeScreenshot("288-corpse-chest-and-weapon-remain");
            aim(c,body.get().getBoundingBox().getCenter());
            c.waitFor(mc->mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit&&hit.getEntity().getId()==body.get().getId(),80);
            c.getInput().holdMouse(3);c.waitTicks(3);c.getInput().releaseMouse(3);
            c.waitFor(mc->mc.gui.screen() instanceof CorpseInventoryScreen);slot(c,5,ContainerInput.QUICK_MOVE);equipment(c,body.get().getId(),false,false,true);c.takeScreenshot("288-only-chest-taken-weapon-remains");close(c);c.takeScreenshot("288-corpse-both-armor-pieces-removed");
            server.accept(p->{var n=Mercenary288Cases.npc(p.level(),false,16.5,221,8.5);n.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);n.setHealth(100);target.set(n);p.getInventory().clearContent();p.teleportTo(16.5,221,11.5);p.inventoryMenu.broadcastChanges();});c.waitTicks(10);
            aim(c,new Vec3(16.5,222.95,8.5));c.waitTicks(4);c.runOnClient(mc->check(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit&&hit.getEntity().getId()==target.get().getId(),"Native crosshair picks the visible human head above old1.8 block box"));c.takeScreenshot("288-visible-head-edge-native-target");c.getInput().holdMouse(1);c.waitTicks(2);c.getInput().releaseMouse(1);c.waitTicks(5);server.accept(p->check(target.get().getHealth()<100,"Actual C2S head-edge attack damages the target"));c.waitTicks(22);
            aim(c,new Vec3(16.97,222.05,8.5));c.waitTicks(4);c.runOnClient(mc->check(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit&&hit.getEntity().getId()==target.get().getId(),"Native crosshair picks visible arm outside old0.6 width"));c.takeScreenshot("288-visible-arm-edge-native-target");float[] health={0};server.accept(p->health[0]=target.get().getHealth());c.getInput().holdMouse(1);c.waitTicks(2);c.getInput().releaseMouse(1);c.waitTicks(5);server.accept(p->{check(target.get().getHealth()<health[0],"Actual C2S arm-edge attack damages the target");target.get().discard();p.teleportTo(.5,221,6.5);});
            server.accept(p->{for(var n:recruits)savedIds.add(n.getUUID());check(recruits.stream().allMatch(TribeNpc::hired),"All three recruited NPCs remain owned");check(CombatRules.damage(new ItemStack(ModItems.STONE_AXE))==7&&CombatRules.damage(new ItemStack(dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("bronze_axe")))==8,"Requested Native axe damage defaults");});
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.getUUID().equals(owner[0])&&MercenaryRoster.get(p.level()).count(owner[0])==3,"Real disk reopen retains player and world-wide three-member roster");for(int i=0;i<savedIds.size();i++){var n=(TribeNpc)p.level().getEntity(savedIds.get(i));check(n!=null&&n.employer().equals(owner[0])&&n.commandMode()==(i==0?1:0),"Real disk reopen retains every owner and selected order");}var b=(CarcassEntity)p.level().getEntity(body.get().getUUID());check(b!=null&&b.getItem(4).isEmpty()&&b.getItem(5).isEmpty()&&b.getItem(0).is(ModItems.IRON_KNIFE),"Real disk reopen retains removed armor and unclaimed weapon");body.set(b);});c.waitTicks(8);equipment(c,body.get().getId(),false,false,true);c.takeScreenshot("288-owners-orders-and-looted-armor-after-disk-reopen");
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                var mercenary = (TribeNpc) p.level().getEntity(savedIds.getFirst());
                check(mercenary.mercenaryInventory().getItem(11).is(Items.BRICK),
                    "The item received in the last added slot survives reopening the world");
            });
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual Iris shader enabled");}catch(Exception e){throw new AssertionError(e);}});

            var sourceNpc = new AtomicReference<TribeNpc>();
            var sourceChunk = ChunkPos.containing(RECALL_SOURCE);
            world.getServer().runOnServer(s -> {
                s.getPlayerList().setSimulationDistance(5);
                var p = world.getConnection().getServerPlayer();
                sourceNpc.set((TribeNpc) p.level().getEntity(savedIds.getFirst()));
                p.setGameMode(GameType.SPECTATOR);
                moveTo(p, RECALL_SOURCE);
            });
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                recallPad(p, RECALL_SOURCE);
                sourceNpc.get().teleportTo(RECALL_SOURCE.getX()+0.5, RECALL_SOURCE.getY(), RECALL_SOURCE.getZ()+0.5);
            });
            c.waitTicks(12);
            world.getServer().runOnServer(s -> moveTo(world.getConnection().getServerPlayer(), RECALL_DESTINATION));
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s -> recallPad(world.getConnection().getServerPlayer(), RECALL_DESTINATION));
            world.getServer().waitFor(s -> sourceNpc.get().getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK
                && !s.overworld().areEntitiesLoaded(sourceChunk.pack()) && !s.overworld().isPositionEntityTicking(RECALL_SOURCE), 300);
        }
        try (var world = save.open()) {
            var uuid = savedIds.getFirst();
            var sourceChunk = ChunkPos.containing(RECALL_SOURCE);
            world.getConnection().waitForChunksRender();
            c.getInput().lookAt(0, 0);
            c.waitTicks(5);
            world.getServer().runOnServer(s -> {
                s.getPlayerList().setSimulationDistance(5);
                var p = world.getConnection().getServerPlayer();
                check(p.isSpectator() && p.blockPosition().equals(RECALL_DESTINATION) && p.level().getEntity(uuid) == null
                    && !p.level().areEntitiesLoaded(sourceChunk.pack()) && !p.level().isPositionEntityTicking(RECALL_SOURCE),
                    "The source is unloaded and outside simulation distance after reopening");
                for (var at : BlockPos.betweenClosed(RECALL_DESTINATION.offset(-6,-3,-6),RECALL_DESTINATION.offset(6,-1,-1))) {
                    p.level().setBlock(at, Blocks.AIR.defaultBlockState(), 2);
                }
                p.setGameMode(GameType.SURVIVAL);
            });
            world.getServer().waitFor(s -> s.overworld().getEntity(uuid) instanceof TribeNpc, 240);
            c.waitTicks(15);
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                var npc = (TribeNpc) p.level().getEntity(uuid);
                check(npc.chunkPosition().equals(sourceChunk) && !p.level().isPositionEntityTicking(RECALL_SOURCE),
                    "The loaded mercenary waits at the source while only visible landing spots exist");
                recallPad(p, RECALL_DESTINATION);
            });
            world.getServer().waitFor(s -> {
                var p = world.getConnection().getServerPlayer();
                return p.level().getEntity(uuid) instanceof TribeNpc npc && npc.distanceToSqr(p) < 25;
            }, 240);
            var visible = new AtomicReference<Vec3>();
            int[] entityId = {0};
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                var npc = (TribeNpc) p.level().getEntity(uuid);
                check(npc.employer().equals(p.getUUID()) && npc.commandMode() == 1 && npc.mercenaryInventory().getItem(11).is(Items.BRICK)
                    && MercenaryRoster.get(p.level()).count(p.getUUID()) == 3,
                    "Recall returns the original mercenary with ownership, order and inventory intact");
                visible.set(npc.position());
                entityId[0] = npc.getId();
            });
            checkBehindCamera(c, entityId[0], visible.get());
            aim(c, visible.get().add(0,1,0));
            c.takeScreenshot("2895-mercenary-recalled-from-unloaded-chunk");
            for (var type : List.of(CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_FRONT)) {
                c.runOnClient(mc -> mc.options.setCameraType(type));
                c.getInput().lookAt(0,0);
                c.waitTicks(6);
                world.getServer().runOnServer(s -> {
                    var p = world.getConnection().getServerPlayer();
                    var npc = (TribeNpc) p.level().getEntity(uuid);
                    npc.setNoGravity(true);
                    npc.teleportTo(p.getX()+24,p.getY(),p.getZ());
                });
                world.getServer().waitFor(s -> {
                    var p = world.getConnection().getServerPlayer();
                    return p.level().getEntity(uuid) instanceof TribeNpc npc && npc.distanceToSqr(p) < 90;
                }, 100);
                world.getServer().runOnServer(s -> visible.set(s.overworld().getEntity(uuid).position()));
                checkBehindCamera(c, entityId[0], visible.get());
            }
            world.getServer().waitFor(s -> !s.overworld().areEntitiesLoaded(sourceChunk.pack()), 300);
        }
        PrimitiveSurvival.LOGGER.info("MERCENARY288_CLIENT_OK actualSummon=true actualHireC2S=true itemValuePrice=true genuineCoins=true actualNativeFollow=true actualOwnerAttack=true proactiveDefense=true capThree=true armorExtractionSynced=true realDiskReopen=true unloadedRecall=true sourceTicketExpires=true waitsForHiddenLanding=true allThreeCameraModes=true");
    }
}
