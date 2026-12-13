package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.dimensions.*;
import java.util.*;
import dev.primitivesurvival.tribes.TradeMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.structures.*;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.*;
import static net.minecraft.world.level.levelgen.structure.BuiltinStructures.*;

/** Integration audit uses only a disposable Normal world, including actual portal destinations. */
public final class DimensionClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String reason){if(!ok) throw new AssertionError(reason);}
    private static StructureStart locate(ServerLevel w,ResourceKey<Structure> id,BlockPos origin) {
        var holder=w.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(id);
        var found=w.getChunkSource().getGenerator().findNearestMapStructure(w,HolderSet.direct(holder),origin,100,false);
        check(found!=null,"No "+id);
        var pos=found.getFirst();
        var start=w.structureManager().getStartForStructure(holder.value(),w.getChunkAt(pos));
        check(start!=null && start.isValid(),"Missing start "+id+" "+pos);
        PrimitiveSurvival.LOGGER.info("DIMENSION_GENERATED {} {} pieces={}",id.identifier(),pos,start.getPieces().size());
        return start;
    }

    private static BlockPos portalRoom(ServerPlayer p) {
        var w=p.level();
        var origin=BlockPos.ZERO;
        var start=locate(w,STRONGHOLD,origin);
        var target=w.findNearestMapStructure(StructureTags.EYE_OF_ENDER_LOCATED,origin,100,false);
        check(target!=null && ChunkPos.containing(target).equals(start.getChunkPos()),"Eye targets actual ruins");
        var room=start.getPieces().stream().filter(StrongholdPieces.PortalRoom.class::isInstance).findFirst().orElseThrow().getBoundingBox();
        var cells=BlockPos.betweenClosedStream(room).map(BlockPos::immutable).toList();
        check(cells.stream().noneMatch(pos->w.getBlockState(pos).is(Blocks.SPAWNER)),"No silverfish spawner");
        var frames=cells.stream().filter(pos->w.getBlockState(pos).is(Blocks.END_PORTAL_FRAME)).toList();
        check(frames.size()==12,"Twelve frames");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.ENDER_EYE,12));
        for(var at:frames) if(!w.getBlockState(at).getValue(EndPortalFrameBlock.HAS_EYE))
            p.getMainHandItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false)));
        check(cells.stream().filter(pos->w.getBlockState(pos).is(Blocks.END_PORTAL)).count()==9,"Open by eye insertion");
        return cells.stream().filter(pos->w.getBlockState(pos).is(Blocks.END_PORTAL)).findFirst().orElseThrow();
    }

    private static BlockPos fortress(ServerLevel nether) {
        var start=locate(nether,FORTRESS,BlockPos.ZERO);
        var rooms=start.getPieces().stream().filter(piece->piece instanceof NetherFortressPieces.StartPiece ||
            piece instanceof NetherFortressPieces.CastleStalkRoom || piece instanceof NetherFortressPieces.MonsterThrone).toList();
        var cells=rooms.stream().flatMap(piece->BlockPos.betweenClosedStream(piece.getBoundingBox())).map(BlockPos::immutable).toList();
        var brick=cells.stream().filter(pos->nether.getBlockState(pos).is(Blocks.NETHER_BRICKS)
            && DimensionStructures.owned(nether.getChunkAt(pos),pos)).findFirst().orElseThrow();
        int spawners=0,crops=0;
        for (var cell:cells) {
            if(nether.getBlockState(cell).is(Blocks.SPAWNER)) spawners++;
            if(nether.getBlockState(cell).is(Blocks.NETHER_WART)) crops++;
        }
        check(spawners>0 && crops>0,"Blaze spawner and crops");
        var plot=cells.stream().filter(pos->nether.getBlockState(pos).is(Blocks.NETHER_WART)).findFirst().orElseThrow();
        var farmer=EntityTypes.PIGLIN.create(nether,EntitySpawnReason.STRUCTURE);
        farmer.setPos(Vec3.atBottomCenterOf(plot));
        var bag=((PiglinMarket.Partner)farmer).stock();
        bag.clearContent();
        nether.setBlockAndUpdate(plot,Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE,3));
        DimensionStructures.garden(nether,farmer);
        int harvest=bag.countItem(Items.NETHER_WART);
        check(harvest>0 && nether.getBlockState(plot).getValue(NetherWartBlock.AGE)==0,"Harvest and sow");
        nether.removeBlock(plot,false);
        DimensionStructures.garden(nether,farmer);
        check(bag.countItem(Items.NETHER_WART)==harvest-1 && nether.getBlockState(plot).is(Blocks.NETHER_WART),"Replant from inventory");
        farmer.discard();
        PrimitiveSurvival.LOGGER.info("DIMENSION_FORTRESS owned={} spawners={} wart={}",brick,spawners,crops);
        return brick;
    }

    private static void protection(ServerPlayer p,AbstractPiglin trader,BlockPos brick) {
        var w=p.level();
        var guard=EntityTypes.PIGLIN_BRUTE.create(w,EntitySpawnReason.COMMAND);
        guard.setPos(trader.position());
        w.addFreshEntity(guard);
        p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.GOLDEN_HELMET));
        p.setGameMode(GameType.SURVIVAL);
        var pair=List.of(trader,(AbstractPiglin)guard);
        Runnable reset=()->{
            for(var mob:pair) {
                var brain=mob.getBrain();
                brain.eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ANGRY_AT);
                brain.eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET);
                check(PiglinMarket.safe(mob,p),"Neutral after reset");
            }
        };
        java.util.function.Consumer<String> alarm=reason->{
            check(pair.stream().noneMatch(mob->PiglinMarket.safe(mob,p)),reason);
            reset.run();
        };
        reset.run();
        check(!trader.wantsToPickUp(w,new ItemStack(Items.GOLD_INGOT)),"No barter");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_PICKAXE));
        var test=p.blockPosition().east(2);
        w.removeBlock(test,false);
        w.removeBlock(test.above(),false);
        w.setBlockAndUpdate(test,Blocks.NETHER_BRICKS.defaultBlockState());
        check(!DimensionStructures.owned(w.getChunkAt(test),test),"New brick unowned");
        check(p.gameMode.destroyBlock(test),"Break test brick");
        check(pair.stream().allMatch(mob->PiglinMarket.safe(mob,p)),"Player replacement");
        w.setBlockAndUpdate(test,Blocks.GOLD_BLOCK.defaultBlockState());
        p.gameMode.destroyBlock(test);
        alarm.accept("Protected gold");
        w.setBlockAndUpdate(test,Blocks.CHEST.defaultBlockState());
        w.getBlockState(test).useWithoutItem(w,p,new BlockHitResult(Vec3.atCenterOf(test),Direction.UP,test,false));
        p.closeContainer();
        alarm.accept("Open chest");
        p.gameMode.destroyBlock(test);
        alarm.accept("Break chest");
        var blaze=EntityTypes.BLAZE.create(w,EntitySpawnReason.COMMAND);
        blaze.setPos(Vec3.atBottomCenterOf(brick));
        w.addFreshEntity(blaze);
        blaze.hurtServer(w,p.damageSources().playerAttack(p),2);
        alarm.accept("Defend Blaze");
        blaze.discard();
        var masonry=BlockPos.withinManhattan(brick,4).iterator();
        while(masonry.hasNext()) {
            var pos=masonry.next();
            if (!pos.equals(brick) && w.getBlockState(pos).is(Blocks.NETHER_BRICKS) && DimensionStructures.owned(w.getChunkAt(pos),pos)) {
                p.gameMode.destroyBlock(pos);
                break;
            }
        }
        alarm.accept("Structure damage");
        guard.hurtServer(w,p.damageSources().playerAttack(p),2);
        alarm.accept("Attack brute");
        guard.discard();
        p.setGameMode(GameType.CREATIVE);
        PrimitiveSurvival.LOGGER.info("DIMENSION_PROTECTION_OK gold chest blaze masonry group=true");
    }

    private static void checkNetherSites(ServerLevel w) {
        var bastion=locate(w,BASTION_REMNANT,BlockPos.ZERO);
        var fossil=locate(w,NETHER_FOSSIL,BlockPos.ZERO);
        int protectedBlocks=0;
        for(var start:List.of(bastion,fossil)) for(var piece:start.getPieces()) {
            var cells=BlockPos.betweenClosedStream(piece.getBoundingBox()).iterator();
            while(cells.hasNext()) {
                var pos=cells.next();
                var state=w.getBlockState(pos);
                check(!state.is(Blocks.CRYING_OBSIDIAN) && !state.is(Blocks.DRIED_GHAST),"Excluded structure block");
                if(start==bastion && DimensionStructures.owned(w.getChunkAt(pos),pos))protectedBlocks++;
            }
        }
        check(protectedBlocks>0,"Protected bastion");
        PrimitiveSurvival.LOGGER.info("DIMENSION_SITES_OK bastion and fossil checked");
    }

    private static BoundingBox ship(ServerLevel w,List<BoundingBox> buildings) {
        var template=w.getStructureTemplateManager().getOrCreate(Identifier.parse("minecraft:end_city/ship"));
        for(int i=0;i<8;i++) {
            var city=locate(w,END_CITY,new BlockPos(1400+i*1400,64,0));
            for (var piece:city.getPieces()) if(piece instanceof TemplateStructurePiece t && t.template()==template) {
                var box=t.getBoundingBox();
                for(var at:BlockPos.betweenClosedStream(box).toList()) {
                    var state=w.getBlockState(at);
                    check(!state.is(Blocks.BREWING_STAND)&&!state.is(Blocks.DRAGON_HEAD)&&!state.is(Blocks.DRAGON_WALL_HEAD),"Ship technology");
                }
                for(var part:city.getPieces()) if(part!=piece) buildings.add(part.getBoundingBox());
                return box;
            }
        }
        throw new AssertionError("No ship");
    }

    @Override public void runTest(ClientGameTestContext c) {
        TestWorldSave save;
        var positions=new BlockPos[6];
        var merchant=new UUID[1];
        var shipBox=new BoundingBox[1];
        var buildings=new ArrayList<BoundingBox>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());
            ui.setGenerateStructures(true);ui.setSeed("42");ui.setName("Dimension audit");ui.setAllowCommands(true);}).create()) {
            save=world.getWorldSave();
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                p.setGameMode(GameType.CREATIVE);
                var w=p.level();
                var base=p.blockPosition().atY(150);
                positions[0]=base.offset(1,1,0);
                for(int x=0;x<4;x++)for(int y=0;y<5;y++) w.setBlockAndUpdate(base.offset(x,y,0),
                    x==0||x==3||y==0||y==4?Blocks.OBSIDIAN.defaultBlockState():Blocks.AIR.defaultBlockState());
                for (var fire:List.of(Blocks.SOUL_FIRE,Blocks.FIRE)) {
                    w.setBlockAndUpdate(positions[0],fire.defaultBlockState());
                    check(!w.getBlockState(positions[0].above()).is(Blocks.NETHER_PORTAL),"Ordinary ignition blocked");
                    w.removeBlock(positions[0],false);
                }
                PortalShape.findEmptyPortalShape(w,positions[0],Direction.Axis.X).orElseThrow().createPortalBlocks(w);
                p.setPos(Vec3.atBottomCenterOf(positions[0]));
                p.setPortalCooldown();
                p.teleport(((NetherPortalBlock)Blocks.NETHER_PORTAL).getPortalDestination(w,p,positions[0]));
                check(p.level().dimension()==Level.NETHER,"Nether crossing");
            });
            c.waitFor(mc->mc.level!=null && mc.level.dimension()==Level.NETHER && mc.gui.overlay()==null,900);
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var w=p.level();
                positions[4]=p.blockPosition();
                positions[1]=fortress(w);
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(10.5,73,10.5);
            });
            c.waitTicks(44);
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var w=p.level();
                var pigs=w.getEntitiesOfClass(AbstractPiglin.class,p.getBoundingBox().inflate(105),e->e.isPersistenceRequired() && e.isAdult());
                PrimitiveSurvival.LOGGER.info("DIMENSION_MERCHANTS {}",pigs);
                var pig=pigs.stream().min(Comparator.comparingDouble(e->e.distanceToSqr(p))).orElseThrow();
                merchant[0]=pig.getUUID();
                p.getInventory().setItem(0,new ItemStack(Items.DIAMOND,2));
                pig.setNoAi(true);
                pig.setPos(11.5,74,11.5);
                positions[5]=pig.blockPosition();
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(pig.getX(),pig.getY(),pig.getZ());
                dev.primitivesurvival.tribes.TribeTrade.open(p,(PiglinMarket.Partner)pig);
            });
            c.waitFor(mc->mc.player!=null && mc.player.containerMenu instanceof dev.primitivesurvival.tribes.TradeMenu menu
                && !menu.npcStock().getItem(0).isEmpty(),400);
            c.waitTicks(8);
            c.takeScreenshot("dimension-trade");
            c.runOnClient(mc->{
                var id=mc.player.containerMenu.containerId;
                mc.gameMode.handleContainerInput(id,TradeMenu.NPC_START,0,ContainerInput.QUICK_MOVE,mc.player);
                mc.gameMode.handleContainerInput(id,TradeMenu.inventorySlot(0),0,ContainerInput.QUICK_MOVE,mc.player);
                mc.gameMode.handleInventoryButtonClick(id,0);
            });
            c.waitFor(mc->mc.player.containerMenu instanceof TradeMenu menu && menu.status()==6
                && menu.npcStock().getItem(0).isEmpty() && menu.take.isEmpty() && menu.give.isEmpty(),200);
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                p.closeContainer();
                var w=p.level();
                protection(p,(AbstractPiglin)w.getEntity(merchant[0]),positions[1]);
                p.setPos(Vec3.atBottomCenterOf(positions[4]));
                var exit=BlockPos.withinManhattan(p.blockPosition(),4).iterator();
                while(exit.hasNext()) {
                    var pos=exit.next();
                    if(w.getBlockState(pos).is(Blocks.NETHER_PORTAL)) {
                        p.setPortalCooldown();
                        p.teleport(((NetherPortalBlock)Blocks.NETHER_PORTAL).getPortalDestination(w,p,pos));
                        break;
                    }
                }
                check(p.level().dimension()==Level.OVERWORLD,"Nether return");
                PrimitiveSurvival.LOGGER.info("DIMENSION_NETHER_ROUNDTRIP {} {}",positions[0],p.blockPosition());
                p.teleportTo(positions[0].getX()+4,151,positions[0].getZ()+4);
                checkNetherSites(w);
            });
            c.waitFor(mc->mc.level!=null && mc.level.dimension()==Level.OVERWORLD && mc.gui.overlay()==null,900);
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                check(p.level()==server.overworld(),"Player remains in Overworld");
                positions[2]=portalRoom(p);
                p.teleport(((EndPortalBlock)Blocks.END_PORTAL).getPortalDestination(p.level(),p,positions[2]));
                check(p.level().dimension()==Level.END && p.level().getDragonFight()==null,"Dragonless End");
            });
            c.waitFor(mc->mc.level!=null && mc.level.dimension()==Level.END && mc.gui.overlay()==null,900);
            c.waitTicks(12);
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var w=p.level();
                positions[3]=BlockPos.betweenClosedStream(1,w.getMinY(),0,1,w.getMaxY(),0)
                    .filter(at->w.getBlockState(at).is(Blocks.END_PORTAL)).findFirst().orElseThrow().immutable();
                shipBox[0]=ship(w,buildings);
                var center=shipBox[0].getCenter();
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(center.getX()+.5,center.getY()+8,center.getZ()+31);
            });
            c.waitTicks(8);
            c.getInput().lookAt(180,16);
            c.waitTicks(45);
            world.getConnection().waitForChunksRender();
            c.takeScreenshot("dimension-ship");
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var w=p.level();
                var entities=w.getEntitiesOfClass(Mob.class,AABB.of(shipBox[0]));
                PrimitiveSurvival.LOGGER.info("DIMENSION_SHIP {} inhabitants={}",shipBox[0],entities);
                check(entities.stream().anyMatch(e->e.getType()==EntityTypes.ENDERMAN) && entities.stream().noneMatch(e->e.getType()==EntityTypes.SHULKER),"Ship residents");
                var citizens=w.getEntitiesOfClass(Mob.class,AABB.of(shipBox[0]).inflate(160),
                    e->e.isPersistenceRequired() && e.getType()==EntityTypes.ENDERMAN && !shipBox[0].isInside(e.blockPosition())
                        && buildings.stream().anyMatch(box->box.isInside(e.blockPosition())));
                check(!citizens.isEmpty(),"City residents outside the ship");
                PrimitiveSurvival.LOGGER.info("DIMENSION_CITY_OK residents={}",citizens.size());
                p.teleport(((EndPortalBlock)Blocks.END_PORTAL).getPortalDestination(w,p,positions[3]));
                check(p.level().dimension()==Level.OVERWORLD,"End return");
            });
            c.waitFor(mc->mc.level!=null && mc.level.dimension()==Level.OVERWORLD && mc.gui.overlay()==null,900);
        }
        try(var reopened=save.open()) {
            reopened.getServer().runOnServer(server->{
                var nether=server.getLevel(Level.NETHER);
                check(DimensionStructures.owned(nether.getChunkAt(positions[1]),positions[1]),"Owned on disk");
                check(server.getLevel(Level.END).getBlockState(positions[3]).is(Blocks.END_PORTAL),"Active exit on disk");
                check(server.overworld().getBlockState(positions[2]).is(Blocks.END_PORTAL),"Active ruins on disk");
                var p=reopened.getConnection().getServerPlayer();
                p.teleportTo(nether,positions[5].getX(),positions[5].getY(),positions[5].getZ(),Set.of(),0,0,true);
            });
            c.waitTicks(55);
            reopened.getServer().runOnServer(server->{
                var npc=(PiglinMarket.Partner)server.getLevel(Level.NETHER).getEntity(merchant[0]);
                check(npc!=null && npc.stock().getItem(0).isEmpty() && npc.primitive$inventory().savings.countItem(Items.DIAMOND)==2,
                    "Actual trade survives world reload");
                PrimitiveSurvival.LOGGER.info("DIMENSION_DISK_OK inventory=true {}",Arrays.toString(positions));
            });
        }
    }
}
