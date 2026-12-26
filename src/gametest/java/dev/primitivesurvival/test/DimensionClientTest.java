package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.map.*;
import net.minecraft.world.effect.*;
import com.mojang.blaze3d.platform.InputConstants;
import dev.primitivesurvival.dimensions.*;
import dev.primitivesurvival.fire.FireBottle;
import dev.primitivesurvival.furnace.PrimitiveFurnaces;
import dev.primitivesurvival.metallurgy.FacilityBlockEntity;
import dev.primitivesurvival.metallurgy.Facilities;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.gamerules.GameRules;
import dev.primitivesurvival.fire.LightingClock;
import dev.primitivesurvival.fire.ThrownBottle;
import static dev.primitivesurvival.ModComponents.BOTTLE_DEADLINE;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.*;
import static net.minecraft.world.level.levelgen.structure.BuiltinStructures.*;

/** Integration audit uses only a disposable Normal world, including actual portal destinations. */
public final class DimensionClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String reason){if(!ok) throw new AssertionError(reason);}
    static StructureStart locate(ServerLevel w,ResourceKey<Structure> id,BlockPos origin) {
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
        for(var part:start.getPieces()) for(var at:BlockPos.betweenClosedStream(part.getBoundingBox()).map(BlockPos::immutable).toList()) {
            var state=w.getBlockState(at);
            check(!EraTechnology.restricted(state.getBlock()) && !state.is(Blocks.BOOKSHELF)
                && !state.is(Blocks.SPAWNER) && !(state.getBlock() instanceof BaseTorchBlock),
                "No torches or later technology in the stronghold: "+state);
        }
        PrimitiveSurvival.LOGGER.info("ERA_STRONGHOLD_OK pieces={} eye={} torches=0",start.getPieces().size(),target);
        var room=start.getPieces().stream().filter(dev.primitivesurvival.dimensions.EndRuin.class::isInstance).findFirst().orElseThrow().getBoundingBox();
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

    private static void fortressLeaks(ServerLevel w,StructureStart start) {
        // Scaled-down basalt-bank cross section. Only the open edge and ceiling can drain
        // into the hall. The third source has a better route to a drop facing away from it.
        var chunk=w.getChunkAt(BlockPos.ZERO);
        var side=chunk.getPos().getBlockAt(7,158,0);
        var basalt=dev.primitivesurvival.world.Geology.ROCKS.get("basalt");
        var ceiling=side.south(5);
        var away=side.south(10);
        var pool=side.south(15);
        for(var source:List.of(side,ceiling,away,pool)) {
            for(var dir:Direction.values())w.setBlock(source.relative(dir),basalt.defaultBlockState(),2);
            w.setBlock(source,Blocks.LAVA.defaultBlockState(),2);
        }
        var cells=List.of(side.east(),ceiling.below(),away.east(),pool.above());
        for(var at:cells)w.setBlock(at,Blocks.AIR.defaultBlockState(),2);
        w.setBlock(away.west(),Blocks.AIR.defaultBlockState(),2);
        w.setBlock(away.east().below(),Blocks.NETHER_BRICKS.defaultBlockState(),2);
        FortressLava.place(start,w,chunk.getPos(),()->DimensionStructures.place(FORTRESS,()->{
            for(var at:cells) DimensionStructures.record(w,at,w.getBlockState(at));
        }));
        check(FortressLava.finish(w,chunk)==2 && FortressLava.finish(w,chunk)==0,"One-shot inward leak repair");
        check(w.getBlockState(side).is(basalt) && w.getBlockState(ceiling).is(basalt),"Flush basalt plugs");
        check(w.getFluidState(pool).isSource() && w.getFluidState(away).isSource() && w.isEmptyBlock(away.west()),"Pool intact and preview dry");
        check(cells.stream().allMatch(w::isEmptyBlock),"No blocks placed in hall");
        w.getFluidState(away).tick(w,away,w.getBlockState(away));
        check(w.getBlockState(away.west()).is(Blocks.LAVA) && w.isEmptyBlock(away.east()),"Native downhill flow remains");
        for(var at:BlockPos.betweenClosed(side.offset(-2,-2,-2),pool.offset(2,2,2)))
            w.setBlock(at,Blocks.AIR.defaultBlockState(),2);
        PrimitiveSurvival.LOGGER.info("FORTRESS_LAVA_OK side=true ceiling=true pool=true downhill=true");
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
        fortressLeaks(nether,start);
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
        var observer=EntityTypes.BLAZE.create(w,EntitySpawnReason.COMMAND);
        observer.setPos(p.position().add(1,1,0));
        w.addFreshEntity(observer);
        check(observer.getTarget()==null,"Neutral on arrival");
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
        check(observer.getTarget()==null,"Blaze ignores property crimes");
        var blaze=EntityTypes.BLAZE.create(w,EntitySpawnReason.COMMAND);
        blaze.setPos(Vec3.atBottomCenterOf(brick));
        w.addFreshEntity(blaze);
        blaze.hurtServer(w,p.damageSources().playerAttack(p),2);
        alarm.accept("Defend Blaze");
        check(blaze.getTarget()==p && observer.getTarget()==null,"Only struck Blaze retaliates");
        var another=EntityTypes.BLAZE.create(w,EntitySpawnReason.COMMAND);
        another.setPos(Vec3.atBottomCenterOf(brick.above()));
        w.addFreshEntity(another);
        check(!NetherPopulation.hasRoom(w,EntityTypes.BLAZE,EntitySpawnReason.SPAWNER,brick,w.getRandom()),"Blaze crowd limit");
        another.discard();
        blaze.discard();
        var random=net.minecraft.util.RandomSource.create(301);
        int accepted=0;
        for(int n=0;n<1000;n++) if(NetherPopulation.hasRoom(w,EntityTypes.GHAST,EntitySpawnReason.NATURAL,brick,random))accepted++;
        check(accepted>200 && accepted<300,"Ghast thinning");
        var ghast=EntityTypes.GHAST.create(w,EntitySpawnReason.COMMAND);
        ghast.setPos(Vec3.atBottomCenterOf(brick.above(12)));
        w.addFreshEntity(ghast);
        for(int n=0;n<100;n++) check(!NetherPopulation.hasRoom(w,EntityTypes.GHAST,EntitySpawnReason.NATURAL,brick,random),"Nearby Ghast");
        ghast.discard();
        PrimitiveSurvival.LOGGER.info("NETHER_SPAWN_OK ghastPass={}/1000 blazeCap=true",accepted);
        var shield=p.blockPosition().west();
        var hidden=p.blockPosition().west(2).below();
        var visible=p.blockPosition().east().below();
        for(var pos:List.of(hidden,visible)){
            check(w.getBlockState(pos).is(Blocks.NETHER_BRICKS) && DimensionStructures.owned(w.getChunkAt(pos),pos),"Original bridge deck "+pos);
        }
        w.setBlockAndUpdate(shield,Blocks.STONE.defaultBlockState());
        w.setBlockAndUpdate(shield.above(),Blocks.STONE.defaultBlockState());
        check(p.gameMode.destroyBlock(hidden),"Break hidden masonry");
        check(pair.stream().allMatch(mob->PiglinMarket.safe(mob,p)),"Wall hides damage");
        check(p.gameMode.destroyBlock(visible),"Break visible masonry");
        alarm.accept("Visible structure damage");
        check(observer.getTarget()==null,"Blaze ignores visible building damage");
        guard.hurtServer(w,p.damageSources().playerAttack(p),2);
        alarm.accept("Attack brute");
        check(observer.getTarget()==p,"Blaze protects Piglin Brute");
        observer.discard();
        PrimitiveSurvival.LOGGER.info("WITNESSES_OK occluded=false visible=true BLAZE_NEUTRAL_OK");
        guard.discard();
        p.setGameMode(GameType.CREATIVE);
        PrimitiveSurvival.LOGGER.info("DIMENSION_PROTECTION_OK gold chest blaze masonry group=true");
    }

    private static void citadelFlow(ServerLevel w,BlockPos base) {
        var source=base.offset(12,30,12);
        var side=base.offset(33,6,0);
        check(CitadelSite.aboveFloor(w.getChunkAt(source),source),"Ceiling spring exclusion");
        for(var at:List.of(source,side)) {
            var target=at.equals(source)?at.below():at.west();
            var old=w.getBlockState(at);
            var below=w.getBlockState(at.below());
            var original=w.getBlockState(target);
            if(at.equals(side))w.setBlock(at.below(),Blocks.BLACKSTONE.defaultBlockState(),2);
            w.setBlock(target,Blocks.AIR.defaultBlockState(),2);
            w.setBlock(at,Blocks.LAVA.defaultBlockState(),2);
            w.getFluidState(at).tick(w,at,w.getBlockState(at));
            check(w.isEmptyBlock(target) && CitadelSite.incoming(w,target,at.equals(source)?Direction.DOWN:Direction.WEST),"External lava stopped "+at);
            w.setBlock(at,old,2);
            w.setBlock(at.below(),below,2);
            w.setBlock(target,original,2);
        }
        var inside=base.offset(13,3,13);
        w.setBlock(inside,Blocks.LAVA.defaultBlockState(),2);
        w.getFluidState(inside).tick(w,inside,w.getBlockState(inside));
        check(w.getBlockState(inside.below()).is(Blocks.LAVA),"Interior placed lava still flows");
        // removeBlock retains the old fluid. Explicitly clear both cells of the test flow.
        w.setBlock(inside,Blocks.AIR.defaultBlockState(),2);
        w.setBlock(inside.below(),Blocks.AIR.defaultBlockState(),2);
        check(w.isEmptyBlock(inside) && w.isEmptyBlock(inside.below()),"No test lava left in the courtyard");
        PrimitiveSurvival.LOGGER.info("CITADEL_LAVA_OK roof=true perimeter=true interior=true");
    }

    // Traverse the actual generated stair shapes with a standing player and native step-up
    // collision. A single-column headroom check misses the back edge under the previous floor.
    private static void walkCitadelStairs(ServerLevel w,BlockPos base) {
        var walker=new ServerPlayer(w.getServer(),w,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"StairTester"),
            ClientInformation.createDefault());
        int lanes=0,treads=0;
        for(int x=-26;x<=26;x++)for(int z=-26;z<=26;z++)for(int y:new int[]{1,9}) {
            var at=base.offset(x,y,z);
            var state=w.getBlockState(at);
            if(!state.is(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS))continue;
            var dir=state.getValue(StairBlock.FACING);
            var start=Vec3.atBottomCenterOf(at.relative(dir.getOpposite()));
            var end=at;
            int count=0;
            while(w.getBlockState(end).is(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS)) {
                count++;
                end=end.relative(dir).above();
            }
            walker.setPos(start);
            walker.setOnGround(true);
            var delta=new Vec3(dir.getStepX()*.125,-.08,dir.getStepZ()*.125);
            for(int step=0;step<8*(count+1);step++) {
                walker.move(MoverType.SELF,delta);
                check(!walker.horizontalCollision && !w.getBlockCollisions(walker,walker.getBoundingBox().deflate(.0001)).iterator().hasNext(),
                    "Blocked stair "+at.subtract(base)+" at "+walker.position().subtract(Vec3.atLowerCornerOf(base)));
            }
            check(walker.position().distanceToSqr(Vec3.atBottomCenterOf(end))<.0001,"Reach landing "+end+" from "+at);
            lanes++;
            treads+=count;
        }
        check(lanes==24 && treads==184,"All stair lanes "+lanes+" steps "+treads);
        PrimitiveSurvival.LOGGER.info("CITADEL_STAIRS_OK lanes={} steps={} playerHeight={}",lanes,treads,walker.getBbHeight());
    }

    private static BlockPos checkNetherSites(ServerLevel w) {
        var bastion=locate(w,BASTION_REMNANT,BlockPos.ZERO);
        var fossil=locate(w,NETHER_FOSSIL,BlockPos.ZERO);
        int protectedBlocks=0;
        var citadel=(PiglinCitadel)bastion.getPieces().getFirst();
        var base=citadel.base();
        int damaged=0,foreign=0,gold=0,braziers=0,lights=0,wart=0;
        for(var start:List.of(bastion,fossil)) for(var piece:start.getPieces()) {
            var cells=BlockPos.betweenClosedStream(piece.getBoundingBox()).iterator();
            while(cells.hasNext()) {
                var pos=cells.next();
                var state=w.getBlockState(pos);
                check(!state.is(Blocks.CRYING_OBSIDIAN) && !state.is(Blocks.DRIED_GHAST),"Excluded structure block");
                if(start==bastion){
                    check(!state.is(Blocks.LANTERN) && !state.is(Blocks.SPAWNER),"No lantern or magma cage");
                    if(pos.getY()>base.getY())check(!state.is(Blocks.LAVA),"Dry citadel "+pos);
                    if(state.is(Blocks.NETHER_WART) && w.getBlockState(pos.below()).is(Blocks.SOUL_SAND))wart++;
                    if(state.is(Blocks.GOLD_BLOCK)) gold++;
                    if(state.is(Blocks.SOUL_FIRE)) braziers++;
                    if(state.is(Blocks.MAGMA_BLOCK)) lights++;
                    var local=pos.subtract(base);
                    var expected=PiglinCitadel.masonry(local.getX(),local.getY(),local.getZ());
                    if(expected!=null && state.getBlock()!=expected.getBlock()) {
                        if(damaged++<4)PrimitiveSurvival.LOGGER.warn("MISMATCH {} {} {}",local,expected,state);
                    }
                    if(DimensionStructures.owned(w.getChunkAt(pos),pos)){
                        protectedBlocks++;
                        if(!state.is(Blocks.CHEST) && !state.is(Blocks.GOLD_BLOCK) && !state.is(Blocks.MAGMA_BLOCK)
                            && !state.is(Blocks.SOUL_SAND) && !state.is(Blocks.SOUL_FIRE)
                            && !net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().contains("blackstone"))foreign++;
                    }
                }
            }
        }
        walkCitadelStairs(w,base);
        check(wart==60,"Four planted beds, got "+wart);
        int roofCells=0;
        for(int x=-11;x<=11;x++)for(int z=-11;z<=11;z++)for(int y=17;y<=28;y++) {
            var at=base.offset(x,y,z);
            if(PiglinCitadel.masonry(x,y-1,z)==null || !w.isEmptyBlock(at))continue;
            roofCells++;
            for(var reason:List.of(EntitySpawnReason.NATURAL,EntitySpawnReason.CHUNK_GENERATION))
                for(var type:List.of(EntityTypes.PIGLIN,EntityTypes.PIGLIN_BRUTE)) {
                    check(!NetherPopulation.hasRoom(w,type,reason,at,w.getRandom()),"Keep roof "+at);
                    check(!SpawnPlacements.checkSpawnRules(type,w,reason,at,w.getRandom()),"Native roof spawn "+at);
                }
        }
        check(roofCells>600,"All tiers checked");
        for(var at:List.of(base.offset(0,9,7),base.offset(22,9,12),base.offset(7,1,15)))
            check(NetherPopulation.hasRoom(w,EntityTypes.PIGLIN,EntitySpawnReason.NATURAL,at,w.getRandom()),"Other posts "+at);
        check(NetherPopulation.hasRoom(w,EntityTypes.PIGLIN,EntitySpawnReason.COMMAND,base.above(28),w.getRandom()),"Explicit summon");
        PrimitiveSurvival.LOGGER.info("CITADEL_ROOF_OK cells={} terrace=true cap=true posts=true",roofCells);
        var bed=base.offset(10,1,15);
        var farmer=EntityTypes.PIGLIN.create(w,EntitySpawnReason.STRUCTURE);
        farmer.setPos(Vec3.atBottomCenterOf(bed));
        var bag=((PiglinMarket.Partner)farmer).stock();
        bag.clearContent();
        w.setBlockAndUpdate(bed,Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE,3));
        DimensionStructures.garden(w,farmer);
        check(bag.countItem(Items.NETHER_WART)>0 && w.getBlockState(bed).getValue(NetherWartBlock.AGE)==0,"Citadel harvest and replant");
        farmer.discard();
        var params=new LootParams.Builder(w).withParameter(LootContextParams.ORIGIN,Vec3.atCenterOf(bed))
            .create(LootContextParamSets.CHEST);
        for(String type:List.of("bridge","hoglin_stable","other","treasure")) {
            var table=w.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                Identifier.parse("minecraft:chests/bastion_"+type)));
            int extra=0,scraps=0,debris=0,tablets=0;
            for(long seed=1;seed<=1024;seed++){
                var drops=table.getRandomItems(params,seed*12377);
                int count=0;
                for(var stack:drops) {
                    if(stack.is(dev.primitivesurvival.records.ClayTablets.GOLD)){tablets++;continue;}
                    count+=stack.getCount();
                    if(stack.is(Items.NETHERITE_SCRAP))scraps+=stack.getCount();
                    if(stack.is(Items.ANCIENT_DEBRIS))debris+=stack.getCount();
                }
                check(count==4 || count==5,"Four original items and optional bonus");
                if(count==5)extra++;
            }
            check(Math.abs(tablets-102)<45,"Independent casting tablets "+type+" "+tablets);
            check(scraps>0 && debris>0 && Math.abs(extra-(type.equals("treasure")?512:128))<80,"Bastion bonus "+type+" "+extra);
            PrimitiveSurvival.LOGGER.info("CITADEL_LOOT_OK table={} bonus={} scraps={} debris={}",type,extra,scraps,debris);
        }
        PrimitiveSurvival.LOGGER.info("CITADEL_GARDEN_OK beds=4 wart={} harvest=true",wart);
        PrimitiveSurvival.LOGGER.info("CITADEL base={} protected={} damaged={} foreign={}",base,protectedBlocks,damaged,foreign);
        PrimitiveSurvival.LOGGER.info("CITADEL_LIGHTS gold={} braziers={} magma={}",gold,braziers,lights);
        check(gold==35 && braziers==8 && lights>40,"Gold pyramid and gate fires");
        check(protectedBlocks>10000 && damaged==0 && foreign==0,"Whole blackstone bastion");
        PrimitiveSurvival.LOGGER.info("DIMENSION_SITES_OK bastion and fossil checked");
        return base;
    }

    private static BoundingBox ship(ServerLevel w,List<BoundingBox> buildings) {
        var template=w.getStructureTemplateManager().getOrCreate(Identifier.parse("minecraft:end_city/ship"));
        for(int i=0;i<8;i++) {
            var city=locate(w,END_CITY,new BlockPos(1400+i*1400,64,0));
            for (var piece:city.getPieces()) if(piece instanceof TemplateStructurePiece t && t.template()==template) {
                var box=t.getBoundingBox();
                var allowed=Set.of(Items.CHORUS_FRUIT,Items.POPPED_CHORUS_FRUIT,Items.ENDER_PEARL,
                    Items.DIAMOND,Items.EMERALD,Items.AMETHYST_SHARD);
                var found=new HashSet<Item>();
                var rods=new HashSet<BlockPos>();
                for(var part:city.getPieces()) {
                    if(part!=piece) buildings.add(part.getBoundingBox());
                    for(var at:BlockPos.betweenClosedStream(part.getBoundingBox()).map(BlockPos::immutable).toList()) {
                        var state=w.getBlockState(at);
                        check(!(state.getBlock() instanceof BaseTorchBlock) && !EraTechnology.restricted(state.getBlock()) && !state.is(Blocks.BREWING_STAND)
                            && !state.is(Blocks.DRAGON_HEAD) && !state.is(Blocks.DRAGON_WALL_HEAD),"End city technology "+state);
                        if(state.is(Blocks.END_ROD)) rods.add(at.immutable());
                        if(state.is(Blocks.CHEST) && w.getBlockEntity(at) instanceof net.minecraft.world.Container chest)
                            for(int slot=0;slot<chest.getContainerSize();slot++) {
                                var stack=chest.getItem(slot);
                                if(!stack.isEmpty()) found.add(stack.getItem());
                            }
                    }
                }
                check(!rods.isEmpty() && !found.isEmpty() && allowed.containsAll(found),"End rods "+rods.size()+" and natural treasure "+found);
                var table=w.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    Identifier.parse("minecraft:chests/end_city_treasure")));
                var params=new LootParams.Builder(w).withParameter(LootContextParams.ORIGIN,Vec3.atCenterOf(box.getCenter()))
                    .create(LootContextParamSets.CHEST);
                var rolled=new HashSet<Item>();
                for(int seed=1;seed<=64;seed++) for(var stack:table.getRandomItems(params,seed*12377L)) rolled.add(stack.getItem());
                check(rolled.equals(allowed),"All six resources in the loaded table "+rolled);
                PrimitiveSurvival.LOGGER.info("ERA_CITY_OK rods={} treasure={} lootTypes={}",rods.size(),found,rolled.size());
                return box;
            }
        }
        throw new AssertionError("No ship");
    }

    private static BlockPos findRedstone(ServerLevel w,Block ore) {
        var rule=dev.primitivesurvival.world.Geology.rules().stream()
            .filter(r->r.id().equals("minecraft:redstone_ore")).findFirst().orElseThrow();
        return MineralClientTest.natural(w,rule,net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ore).toString());
    }

    private static void redstone(ServerPlayer p,BlockPos at,Block ore) {
        var w=p.level();
        var state=w.getBlockState(at);
        check(state.is(ore),"Natural redstone "+ore);
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_PICKAXE));
        state.attack(w,at,p);
        var lit=w.getBlockState(at);
        check(lit.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)
            && lit.getLightEmission()>0,"Redstone glows on contact");
        check(p.gameMode.destroyBlock(at) && !w.getBlockState(at).is(ore),"Mine redstone");
        int dust=w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(at).inflate(2))
            .stream().map(e->e.getItem()).filter(s->s.is(Items.REDSTONE)).mapToInt(ItemStack::getCount).sum();
        check(dust>=4 && dust<=5,"Natural redstone drops dust "+dust);
        PrimitiveSurvival.LOGGER.info("ERA_REDSTONE_OK ore={} at={} dust={} light={}",ore,at,dust,lit.getLightEmission());
    }

    private static void mainIsland(ServerLevel end) {
        var city=end.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(END_CITY).value();
        var anchor=EndIslands.CITY;
        var start=end.getChunk(anchor.x(),anchor.z()).getStartForStructure(city);
        check(start!=null && start.isValid(),"Main island city start");
        int purpur=0;
        for(var piece:start.getPieces()) {
            var box=piece.getBoundingBox();
            check(!box.intersects(-14,-14,112,14),"Clear exit and arrival route");
            for(var pos:BlockPos.betweenClosedStream(box).map(BlockPos::immutable).toList()) {
                var block=end.getBlockState(pos);
                if(block.is(Blocks.PURPUR_BLOCK))purpur++;
                check(!(block.getBlock() instanceof BaseTorchBlock) && !EraTechnology.restricted(block.getBlock())
                    && !block.is(Blocks.BREWING_STAND),"Main city era filter");
            }
        }
        check(purpur>50,"Generated city walls");
        var source=end.getChunkSource();
        var sites=new ArrayList<BlockPos>();
        for(int sign:new int[]{-1,1}) {
            search:for(int r=208;r<=480;r+=32)for(int z=-160;z<=160;z+=32) {
                int x=sign*r;
                int y=source.getGenerator().getBaseHeight(x,z,net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,
                    end,source.randomState())-1;
                if(y<40)continue;
                var at=new BlockPos(x,y,z);
                if(end.getBlockState(at).is(Blocks.END_STONE)){sites.add(at);break search;}
            }
        }
        check(sites.size()==2,"Near End islands on both sides "+sites);
        PrimitiveSurvival.LOGGER.info("END_ISLANDS_OK cityPieces={} purpur={} islands={}",start.getPieces().size(),purpur,sites);
    }

    private static void endArrival(ServerLevel end) {
        var landing=ServerLevel.END_SPAWN_POINT.below();
        var floor=landing.below();
        var obsidian=dev.primitivesurvival.world.Geology.ROCKS.get("obsidian");
        for(int visit=0;visit<3;visit++) {
            if(visit==2) end.removeBlock(floor.east(),false);
            if(visit>0) net.minecraft.world.level.levelgen.feature.EndPlatformFeature.createEndPlatform(end,landing,true);
            for(var at:BlockPos.betweenClosed(floor.offset(-2,0,-2),floor.offset(2,0,2)))
                check(end.getBlockState(at).is(obsidian),"Intact arrival floor "+at);
            check(end.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(floor).inflate(5),
                e->e.getItem().is(dev.primitivesurvival.ModItems.OBSIDIAN_PEBBLE)).isEmpty(),"No arrival debris "+visit);
        }
        PrimitiveSurvival.LOGGER.info("END_ARRIVAL_OK floor=25 repeat=true repaired=true pebbles=0");
    }

    private static void dimensionFuel(ServerLevel w,BlockPos pos,Block support) {
        boolean nether=w.dimension()==Level.NETHER;
        var rule=GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER;
        int previous=w.getGameRules().get(rule);
        try {
            w.getGameRules().set(rule,-1,w.getServer());
            w.removeBlock(pos,false);
            w.setBlockAndUpdate(pos.below(),support.defaultBlockState());
            var fire=support==Blocks.NETHERRACK ? Blocks.FIRE.defaultBlockState().setValue(FireBlock.AGE,10)
                : Blocks.SOUL_FIRE.defaultBlockState();
            w.setBlockAndUpdate(pos,fire);
            if(fire.is(Blocks.SOUL_FIRE)) {
                check(w.getBlockState(pos).getLightEmission()==10,"Soul light unchanged");
                check(w.getBlockTicks().hasScheduledTick(pos,Blocks.SOUL_FIRE)!=nether,"Soul fire expiry scheduled");
            }
            fire.tick(w,pos,w.getRandom());
            check(w.getBlockState(pos).is(fire.getBlock())==nether,support+" fire in "+w.dimension());
            for(Block b:List.of(Blocks.FURNACE,Facilities.BLOCKS[Facilities.SMALL],Facilities.BLOCKS[Facilities.LARGE])) {
                w.setBlockAndUpdate(pos,b.defaultBlockState());
                var be=(net.minecraft.world.Container)w.getBlockEntity(pos);
                var rock=new ItemStack(support);
                int fuel=b==Blocks.FURNACE ? 1 : 10;
                check(be.canPlaceItem(fuel,rock)==nether,support+" fuel admission "+b+" "+w.dimension());
                be.setItem(fuel,rock);
                int ember=b==Blocks.FURNACE ? 3 : 11;
                for(int tick=0;tick<16;tick++) {
                    if(tick==1 && nether)be.setItem(fuel+3,new ItemStack(Items.STICK,2));
                    if(tick==3)be.setItem(ember,new ItemStack(dev.primitivesurvival.ModItems.EMBER));
                    if(tick==11 && nether)be.setItem(fuel,new ItemStack(support==Blocks.NETHERRACK?Blocks.SOUL_SOIL:Blocks.NETHERRACK));
                    if(tick==12)be.setItem(ember,ItemStack.EMPTY);
                    if(tick==13)be.setItem(fuel,ItemStack.EMPTY);
                    if(b==Blocks.FURNACE)PrimitiveFurnaces.tick(w,pos,w.getBlockState(pos),(FurnaceBlockEntity)be);
                    else FacilityBlockEntity.tick(w,pos,w.getBlockState(pos),(FacilityBlockEntity)be);
                    check(w.getBlockState(pos).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)==(nether && tick>=3 && tick<12),"Ignition requires embers "+b+" "+tick);
                    boolean blue=nether && tick>=3 && tick<12 && (tick==11 ? support==Blocks.NETHERRACK : support!=Blocks.NETHERRACK);
                    check(w.getBlockState(pos).getValue(dev.primitivesurvival.furnace.NetherHeat.SOUL)==blue,"Soul heat "+b+" "+support+" "+tick);
                    if(tick<11)check(be.getItem(fuel).is(support.asItem()) && be.getItem(fuel).getCount()==1,"Unconsumed rock");
                    check(be.countItem(dev.primitivesurvival.metallurgy.Minerals.ASH)==0,"No ash from infinite fuel");
                    if(nether && tick>0)check(be.getItem(fuel+3).getCount()==2,"Reserve fuel preserved");
                }
                be.clearContent();
            }
        } finally {
            w.getGameRules().set(rule,previous,w.getServer());
            w.removeBlock(pos,false);
            w.removeBlock(pos.below(),false);
        }
    }

    @Override public void runTest(ClientGameTestContext c) {
        TestWorldSave save;
        var positions=new BlockPos[7];
        var merchant=new UUID[1];
        var deadlines=new long[2];
        var shipBox=new BoundingBox[1];
        var buildings=new ArrayList<BoundingBox>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());
            ui.setGenerateStructures(true);ui.setSeed("42");ui.setName("Dimension audit");ui.setAllowCommands(true);}).create()) {
            save=world.getWorldSave();
            world.getConnection().waitForChunksRender();
            c.runOnClient(mc->{
                for(var ore:List.of(Blocks.NETHER_QUARTZ_ORE,Blocks.NETHER_GOLD_ORE)) {
                    var parts=new ArrayList<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart>();
                    mc.getModelManager().getBlockStateModelSet().get(ore.defaultBlockState())
                        .collectParts(net.minecraft.util.RandomSource.create(1),parts);
                    var id=Identifier.parse("minecraft:block/"+net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ore).getPath());
                    for(var face:Direction.values())check(parts.stream().flatMap(part->part.getQuads(face).stream())
                        .anyMatch(quad->quad.materialInfo().sprite().contents().name().equals(id)),
                        "Netherrack matrix "+id+" "+face);
                    PrimitiveSurvival.LOGGER.info("NETHER_ORE_OK texture={} faces=6",id);
                }
            });
            c.runOnClient(mc->{
                for(Block block:List.of(Blocks.FURNACE,Facilities.BLOCKS[Facilities.SMALL],Facilities.BLOCKS[Facilities.LARGE])) {
                    for(var face:Direction.Plane.HORIZONTAL)for(boolean blue:List.of(false,true)) {
                        var state=dev.primitivesurvival.furnace.NetherHeat.state(block.defaultBlockState().setValue(AbstractFurnaceBlock.FACING,face),true,blue);
                        var parts=new ArrayList<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart>();
                        mc.getModelManager().getBlockStateModelSet().get(state).collectParts(net.minecraft.util.RandomSource.create(1),parts);
                        String expected=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath()+"_front_on"+(blue?"_soul":"");
                        check(parts.stream().flatMap(part->part.getQuads(face).stream()).anyMatch(quad->
                            quad.materialInfo().sprite().contents().name().getPath().equals("block/"+expected)),"Flame sprite "+expected+" "+face);
                    }
                }
                PrimitiveSurvival.LOGGER.info("HEAT_MODELS_OK furnaces=3 faces=4 colors=2");
            });
            var mines=new BlockPos[2];
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                mines[0]=p.blockPosition();
                redstone(p,findRedstone(p.level(),Blocks.DEEPSLATE_REDSTONE_ORE),Blocks.DEEPSLATE_REDSTONE_ORE);
                // Move within simulation distance so the remote deposit's item entities are visible.
                var at=mines[1]=findRedstone(p.level(),Blocks.REDSTONE_ORE);
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(at.getX()+.5,150,at.getZ()+.5);
            });
            c.waitTicks(12);
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                redstone(p,mines[1],Blocks.REDSTONE_ORE);
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(mines[0].getX()+.5,mines[0].getY(),mines[0].getZ()+.5);
            });
            c.waitTicks(12);
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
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
            c.waitTicks(65);
            c.waitFor(mc->WorldMaps.ready() && MapMarkers.portals().size()==1,120);
            c.getInput().pressKey(InputConstants.KEY_M);
            c.waitFor(mc->mc.gui.screen() instanceof WorldMapScreen);
            c.waitTicks(4);
            c.takeScreenshot("nether-map");
            c.getInput().pressKey(InputConstants.KEY_M);
            c.waitFor(mc->mc.gui.screen()==null);
            for(var type:List.of(EntityTypes.PIGLIN,EntityTypes.PIGLIN_BRUTE)) {
                var subject=new AbstractPiglin[1];
                world.getServer().runOnServer(server->{
                    var p=world.getConnection().getServerPlayer();
                    var w=p.level();
                    for(var at:BlockPos.betweenClosed(6,140,6,14,140,14)) w.setBlockAndUpdate(at,Blocks.BLACKSTONE.defaultBlockState());
                    p.setGameMode(GameType.CREATIVE);
                    p.teleportTo(12.5,141,10.5);
                    var pig=subject[0]=type.create(w,EntitySpawnReason.COMMAND);
                    pig.setPos(10.5,141,10.5);
                    w.addFreshEntity(pig);
                    pig.getNavigation().moveTo(7.5,141,10.5,1.0);
                    dev.primitivesurvival.tribes.TribeTrade.open(p,(PiglinMarket.Partner)pig);
                });
                c.waitFor(mc->mc.player.containerMenu instanceof TradeMenu);
                for(int side:new int[]{1,-1}){
                    world.getServer().runOnServer(server->world.getConnection().getServerPlayer().teleportTo(10.5+side*2,141,10.5));
                    c.waitTicks(22);
                    world.getServer().runOnServer(server->{
                        var p=world.getConnection().getServerPlayer();
                        var pig=subject[0];
                        check(p.containerMenu instanceof TradeMenu menu && menu.holds((PiglinMarket.Partner)pig),"Live piglin trade");
                        check(!pig.isNoAi() && pig.getNavigation().isDone() && pig.position().distanceToSqr(10.5,141,10.5)<.001,"Merchant holds position");
                        check(Math.abs(net.minecraft.util.Mth.wrapDegrees(pig.getYHeadRot()+90*side))<6
                            && Math.abs(net.minecraft.util.Mth.wrapDegrees(pig.yBodyRot+90*side))<6,"Merchant faces customer "+pig.getYHeadRot()+" "+pig.yBodyRot);
                    });
                }
                world.getServer().runOnServer(server->{
                    var p=world.getConnection().getServerPlayer();
                    p.closeContainer();
                    var pig=subject[0];
                    var inv=((PiglinMarket.Partner)pig).primitive$inventory();
                    check(inv.trader==null && inv.menu==null,"Merchant released on close");
                    pig.getNavigation().moveTo(13.5,141,10.5,1.0);
                });
                c.waitFor(mc->mc.gui.screen()==null);
                c.waitTicks(12);
                world.getServer().runOnServer(server->{
                    var pig=subject[0];
                    check(pig.position().distanceToSqr(10.5,141,10.5)>.01,"Merchant walks after close");
                    pig.discard();
                    world.getConnection().getServerPlayer().teleportTo(10.5,73,10.5);
                    PrimitiveSurvival.LOGGER.info("PIGLIN_TRADE_FACING_OK {} stationary=true turns=true released=true",type);
                });
            }
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var w=p.level();
                var pigs=w.getEntitiesOfClass(AbstractPiglin.class,p.getBoundingBox().inflate(105),e->e.isPersistenceRequired() && e.isAdult());
                PrimitiveSurvival.LOGGER.info("DIMENSION_MERCHANTS {}",pigs);
                check(pigs.size()>=6,"Multiple separated posts");
                check(pigs.stream().allMatch(Mob::hasHome),"Fortress home positions");
                check(pigs.stream().allMatch(g->g.getItemBySlot(EquipmentSlot.LEGS).isEmpty() &&
                    g.getItemBySlot(EquipmentSlot.FEET).isEmpty()),"No lower armor on fortress piglins");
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
                positions[6]=checkNetherSites(w);
                var base=positions[6];
                p.setGameMode(GameType.SPECTATOR);
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,2000,0,false,false));
                p.teleportTo(base.getX()+.5,base.getY()+22,base.getZ()+32);
            });
            c.waitTicks(12);
            c.getInput().lookAt(180,21);
            c.waitTicks(44);
            world.getConnection().waitForChunksRender();
            c.takeScreenshot("citadel");
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var base=positions[6];
                var guards=p.level().getEntitiesOfClass(AbstractPiglin.class,new AABB(base).inflate(29),e->e.isPersistenceRequired());
                PrimitiveSurvival.LOGGER.info("CITADEL guards={}",guards.size());
                check(guards.size()>=24 && guards.stream().filter(g->g.getType()==EntityTypes.PIGLIN).count()>=20,"Wall and courtyard residents");
                check(guards.stream().filter(g->g.hasHome()).allMatch(g->g.getMainHandItem().is(g.getType()==EntityTypes.PIGLIN_BRUTE?
                    dev.primitivesurvival.combat.MetalWeapons.goldAxe():dev.primitivesurvival.combat.MetalWeapons.goldSword())),"Citadel garrison uses gold gear");
                check(guards.stream().allMatch(g->g.getItemBySlot(EquipmentSlot.LEGS).isEmpty() &&
                    g.getItemBySlot(EquipmentSlot.FEET).isEmpty()),"No lower armor on generated piglins");
                p.teleportTo(base.getX()+5.5,base.getY()+4,base.getZ()+18.5);
            });
            c.getInput().lookAt(-123,36);
            c.waitTicks(15);
            c.takeScreenshot("citadel-farm");
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var base=positions[6];
                citadelFlow(p.level(),base);
                p.teleportTo(base.getX()+.5,base.getY()+3,base.getZ()+17);
            });
            c.getInput().lookAt(180,-22);
            c.waitTicks(15);
            c.takeScreenshot("keep");
            world.getServer().runOnServer(server->{
                var base=positions[6];
                world.getConnection().getServerPlayer().teleportTo(base.getX()+.5,base.getY()+4,base.getZ()+8.5);
            });
            c.getInput().lookAt(180,26);
            c.waitTicks(16);
            c.takeScreenshot("gold-plaza");
            world.getServer().runOnServer(server->{
                var base=positions[6];
                world.getConnection().getServerPlayer().teleportTo(base.getX()+.5,base.getY()+4,base.getZ()+36.5);
            });
            c.getInput().lookAt(180,0);
            c.waitTicks(16);
            c.takeScreenshot("gate");
            world.getServer().runOnServer(server->{
                var w=server.getLevel(Level.NETHER);
                var base=positions[6];
                var p=world.getConnection().getServerPlayer();
                p.teleportTo(base.getX()+.5,base.getY()+1,base.getZ()+17.5);
                for(int side:new int[]{-1,1}) {
                    Mob subject=(side<0?EntityTypes.PIGLIN:EntityTypes.PIGLIN_BRUTE).create(w,EntitySpawnReason.COMMAND);
                    subject.setPos(base.getX()+.5+side*.85,base.getY()+1,base.getZ()+14.7);
                    subject.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(side<0?dev.primitivesurvival.combat.MetalWeapons.goldSword():dev.primitivesurvival.combat.MetalWeapons.goldAxe()));
                    subject.setNoAi(true);
                    subject.setYRot(0);
                    subject.setYHeadRot(0);
                    w.addFreshEntity(subject);
                }
            });
            c.waitTicks(8);
            c.getInput().lookAt(180,13);
            c.waitTicks(20);
            if(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris")){
                Palette2858ClientTest.shader(c,Trough2854ClientTest.BLISS);
                c.waitTicks(30);
                c.takeScreenshot("matte-bliss");
                world.getServer().runOnServer(server->{
                    var p=world.getConnection().getServerPlayer();
                    var base=positions[6];
                    for(var subject:p.level().getEntitiesOfClass(AbstractPiglin.class,p.getBoundingBox().inflate(5),mob->mob.isNoAi())){
                        subject.setYRot(90);
                        subject.setYBodyRot(90);
                        subject.setYHeadRot(90);
                    }
                    p.teleportTo(base.getX()-.1,base.getY()+1,base.getZ()+15.95);
                });
                c.waitTicks(8);
                c.getInput().lookAt(169,4);
                c.waitTicks(30);
                c.takeScreenshot("matte-bliss-side");
                Palette2858ClientTest.shader(c,"ComplementaryReimagined_r5.9.3.zip");
                c.waitTicks(25);
                c.takeScreenshot("matte-complementary");
                world.getServer().runOnServer(server->{
                    var base=positions[6];
                    world.getConnection().getServerPlayer().teleportTo(base.getX()+.5,base.getY()+1,base.getZ()+17.5);
                });
                c.waitTicks(8);
            } else c.takeScreenshot("piglins");
            var youngId=new int[1];
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var w=p.level();
                var base=positions[6];
                for(var subject:w.getEntitiesOfClass(AbstractPiglin.class,p.getBoundingBox().inflate(5),mob->mob.isNoAi()))
                    subject.discard();
                for(int side:new int[]{-1,1}) {
                    var pig=EntityTypes.PIGLIN.create(w,EntitySpawnReason.COMMAND);
                    pig.setBaby(side>0);
                    pig.setPos(base.getX()+.5+(side<0?-1.55:1.1),base.getY()+1,base.getZ()+14.4);
                    pig.setNoAi(true);
                    w.addFreshEntity(pig);
                    pig.hurtServer(w,pig.damageSources().genericKill(),10000);
                    var bodies=w.getEntitiesOfClass(dev.primitivesurvival.carcass.CarcassEntity.class,pig.getBoundingBox().inflate(3),b->pig.getUUID().equals(b.source()));
                    check(bodies.size()==1 && bodies.getFirst().baby()==(side>0),"Real piglin death preserves age");
                    if(side>0)youngId[0]=bodies.getFirst().getId();
                }
            });
            c.getInput().lookAt(180,26);
            c.waitTicks(48);
            c.runOnClient(mc->{
                var body=(dev.primitivesurvival.carcass.CarcassEntity)mc.level.getEntity(youngId[0]);
                check(body!=null && body.baby() && body.clientVisual() instanceof AbstractPiglin visual && visual.isBaby(),"Synced baby piglin visual");
            });
            c.takeScreenshot("piglin-bodies");
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var bodies=p.level().getEntitiesOfClass(dev.primitivesurvival.carcass.CarcassEntity.class,p.getBoundingBox().inflate(6));
                check(bodies.size()>=2,"Adult and baby carcasses");
                for(var body:bodies)body.setRemainingFireTicks(100);
            });
            c.waitTicks(10);
            c.runOnClient(mc->{
                var body=(dev.primitivesurvival.carcass.CarcassEntity)mc.level.getEntity(youngId[0]);
                check(body!=null && body.isOnFire(),"Carcass ignition synchronized");
                var state=mc.getEntityRenderDispatcher().getRenderer(body).createRenderState(body,0);
                check(!state.displayFireAnimation && state.boundingBoxWidth==body.getBbWidth()
                    && state.boundingBoxHeight==body.getBbHeight(),"No duplicate flame or resized body");
                PrimitiveSurvival.LOGGER.info("CARCASS_FIRE_OK bounds=true duplicate=false");
            });
            c.takeScreenshot("carcass-fire");
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var w=p.level();
                p.removeEffect(MobEffects.NIGHT_VISION);
                p.setGameMode(GameType.CREATIVE);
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
            c.waitFor(mc->WorldMaps.ready() && MapMarkers.portals().size()==1 && MapMarkers.portals().getFirst().getX()==0,150);
            c.waitTicks(56);
            c.getInput().pressKey(InputConstants.KEY_M);
            c.waitFor(mc->mc.gui.screen() instanceof WorldMapScreen);
            c.waitTicks(4);
            c.takeScreenshot("end-map");
            c.getInput().pressKey(InputConstants.KEY_M);
            c.waitFor(mc->mc.gui.screen()==null);
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var w=p.level();
                endArrival(w);
                mainIsland(w);
                positions[3]=BlockPos.betweenClosedStream(1,w.getMinY(),0,1,w.getMaxY(),0)
                    .filter(at->w.getBlockState(at).is(Blocks.END_PORTAL)).findFirst().orElseThrow().immutable();
                var centerOfExit=positions[3].west();
                for(var cell:BlockPos.betweenClosed(centerOfExit.offset(-4,0,-4),centerOfExit.offset(4,5,4)))
                    check(!(w.getBlockState(cell).getBlock() instanceof BaseTorchBlock),"Torch-free End return portal");
                PrimitiveSurvival.LOGGER.info("END_EXIT_OK torches=0");
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(8.5,109,40.5);
            });
            c.waitTicks(12);
            c.getInput().lookAt(124,13);
            c.waitTicks(30);
            world.getConnection().waitForChunksRender();
            c.takeScreenshot("end-central-city");
            c.getInput().pressKey(InputConstants.KEY_M);
            c.waitFor(mc->mc.gui.screen() instanceof WorldMapScreen);
            c.waitTicks(4);
            c.takeScreenshot("end-exit-marker");
            c.getInput().pressKey(InputConstants.KEY_M);
            c.waitFor(mc->mc.gui.screen()==null);
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var w=p.level();
                shipBox[0]=ship(w,buildings);
                var center=shipBox[0].getCenter();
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
                check(w.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class,
                    AABB.of(shipBox[0]).inflate(1)).isEmpty(),"No framed elytra or empty frame");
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
                for(int i=0;i<2;i++) {
                    var stack=ThrownBottle.tickFlame(new ItemStack(i==0 ? FireBottle.LIT : NetherFlask.LIT),LightingClock.now());
                    deadlines[i]=stack.get(BOTTLE_DEADLINE);
                    p.getInventory().setItem(30+i,stack);
                }
            });
            c.waitFor(mc->mc.level!=null && mc.level.dimension()==Level.OVERWORLD && mc.gui.overlay()==null,900);
        }
        try(var reopened=save.open()) {
            reopened.getServer().runOnServer(server->{
                var nether=server.getLevel(Level.NETHER);
                var restored=locate(nether,BASTION_REMNANT,BlockPos.ZERO);
                check(restored.getPieces().getFirst() instanceof PiglinCitadel stored && stored.base().equals(positions[6]),"Persistent citadel");
                check(!NetherPopulation.hasRoom(nether,EntityTypes.PIGLIN,EntitySpawnReason.NATURAL,positions[6].above(28),nether.getRandom()),"Roof after reload");
                check(DimensionStructures.owned(nether.getChunkAt(positions[1]),positions[1]),"Owned on disk");
                var end=server.getLevel(Level.END);
                check(end.getBlockState(positions[3]).is(Blocks.END_PORTAL),"Active exit on disk");
                var city=end.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(END_CITY).value();
                check(end.getChunk(EndIslands.CITY.x(),EndIslands.CITY.z()).getStartForStructure(city).isValid(),"Saved main island city");
                check(server.overworld().getBlockState(positions[2]).is(Blocks.END_PORTAL),"Active ruins on disk");
                var p=reopened.getConnection().getServerPlayer();
                for(int i=0;i<2;i++) {
                    var saved=p.getInventory().getItem(30+i);
                    check(saved.is(i==0 ? FireBottle.LIT : NetherFlask.LIT)
                        && saved.getOrDefault(BOTTLE_DEADLINE,-1L)==deadlines[i],"Bottle deadline survived reload");
                }
                p.teleportTo(nether,positions[5].getX(),positions[5].getY(),positions[5].getZ(),Set.of(),0,0,true);
            });
            c.waitTicks(55);
            c.waitFor(mc->WorldMaps.ready() && MapMarkers.portals().size()==1,150);
            reopened.getServer().runOnServer(server->{
                var npc=(PiglinMarket.Partner)server.getLevel(Level.NETHER).getEntity(merchant[0]);
                check(npc!=null && npc.stock().getItem(0).isEmpty() && npc.primitive$inventory().savings.countItem(Items.DIAMOND)==2,
                    "Actual trade survives world reload");
                var nether=server.getLevel(Level.NETHER);
                var marker=reopened.getConnection().getServerPlayer().getAttached(dev.primitivesurvival.map.PortalMarkers.NETHER).getFirst();
                nether.removeBlock(marker.below(),false);
                PrimitiveSurvival.LOGGER.info("DIMENSION_DISK_OK inventory=true {}",Arrays.toString(positions));
            });
            c.waitFor(mc->MapMarkers.portals().isEmpty(),150);
            PrimitiveSurvival.LOGGER.info("PORTAL_STICKER_REMOVED_OK");
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                p.setGameMode(GameType.SURVIVAL);
                p.setInvulnerableTime(200);
                p.getInventory().setItem(0,new ItemStack(NetherFlask.BOTTLE));
                p.getInventory().setItem(1,new ItemStack(NetherFlask.LIT));
                p.getInventory().setItem(2,new ItemStack(FireBottle.BOTTLE));
                p.getInventory().setItem(3,new ItemStack(FireBottle.LIT));
                p.inventoryMenu.broadcastChanges();
            });
            c.waitFor(mc->mc.player.getInventory().getItem(0).is(NetherFlask.BOTTLE)
                && mc.player.getInventory().getItem(1).is(NetherFlask.LIT)
                && mc.player.getInventory().getItem(2).is(FireBottle.BOTTLE)
                && mc.player.getInventory().getItem(3).is(FireBottle.LIT),100);
            c.runOnClient(mc->{
                for(int i=0;i<2;i++) {
                    var stack=mc.player.getInventory().getItem(i);
                    check(stack.hasFoil() && stack.getRarity()==Rarity.EPIC,"Synced bottle glint and name color");
                }
            });
            c.setScreen(()->new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
            c.waitTicks(10);
            c.takeScreenshot("nether-fire-bottles");
            c.runOnClient(mc->mc.player.closeContainer());
            c.waitTicks(4);
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                p.getInventory().clearContent();
                p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(NetherFlask.BOTTLE));
                var torch=new ItemStack(dev.primitivesurvival.fire.Torches.ITEM);
                dev.primitivesurvival.fire.Torches.start(torch);
                p.getInventory().setItem(35,torch);
                p.inventoryMenu.broadcastChanges();
            });
            c.waitFor(mc->mc.player.getMainHandItem().is(NetherFlask.BOTTLE) && mc.player.getOffhandItem().isEmpty()
                && mc.player.getInventory().getItem(35).is(dev.primitivesurvival.fire.Torches.ITEM),100);
            c.runOnClient(mc->mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND));
            c.waitFor(mc->mc.player.getMainHandItem().is(NetherFlask.LIT),100);
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                var torch=p.getInventory().getItem(35);
                check(p.getMainHandItem().is(NetherFlask.LIT) && torch.is(dev.primitivesurvival.fire.Torches.ITEM)
                    && torch.getCount()==1,"Real inventory ignition, held="+p.getMainHandItem()+" source="+torch);
                PrimitiveSurvival.LOGGER.info("FLASK_INVENTORY_OK slot=35 torches=1");
            });
            var wall=new BlockPos(4,110,4);
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                var w=p.level();
                p.setGameMode(GameType.CREATIVE);
                for(int x=-6;x<=6;x++) for(int z=-2;z<=8;z++) {
                    w.setBlockAndUpdate(wall.offset(x,-2,z),Blocks.STONE_BRICKS.defaultBlockState());
                    for(int y=-1;y<=4;y++) w.setBlockAndUpdate(wall.offset(x,y,z),Blocks.AIR.defaultBlockState());
                    w.setBlockAndUpdate(wall.offset(x,5,z),Blocks.SHROOMLIGHT.defaultBlockState());
                }
                for(int x=-1;x<=1;x++) for(int y=-1;y<=1;y++)
                    w.setBlockAndUpdate(wall.offset(x,y,0),Blocks.OBSIDIAN.defaultBlockState());
                p.teleportTo(7.5,109,9.5);
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(FireBottle.LIT));
                p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(NetherFlask.LIT));
                p.inventoryMenu.broadcastChanges();
            });
            c.waitFor(mc->mc.level!=null && mc.level.dimension()==Level.NETHER && mc.gui.overlay()==null
                && PortalShape.FRAME.test(mc.level.getBlockState(wall)),100);
            c.getInput().lookAt(149,9);
            reopened.getConnection().waitForChunksRender();
            c.waitTicks(10);
            c.runOnClient(mc->{
                for (var hand:InteractionHand.values())
                    check(dev.primitivesurvival.client.HeldFireWaterClient.point(mc,hand)!=null,"Hand flame at wick "+hand);
            });
            c.takeScreenshot("held-bottles");
            c.runOnClient(mc->mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            c.waitTicks(5);
            c.takeScreenshot("held-bottles-third");
            c.runOnClient(mc->mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                for(var hand:InteractionHand.values())
                    p.getItemInHand(hand).set(BOTTLE_DEADLINE,LightingClock.now()+150);
                p.inventoryMenu.broadcastChanges();
            });
            c.waitFor(mc->mc.player.getMainHandItem().is(FireBottle.BOTTLE)
                && mc.player.getOffhandItem().is(NetherFlask.BOTTLE),50);
            c.waitTicks(10);
            c.runOnClient(mc->{
                for (var hand:InteractionHand.values())
                    check(dev.primitivesurvival.client.HeldFireWaterClient.point(mc,hand)==null,"Unlit wick "+hand);
            });
            var impacts=new java.util.concurrent.atomic.AtomicInteger();
            net.minecraft.client.sounds.SoundEventListener listener=(sound,event,range)->{
                if(sound.getIdentifier().toString().equals("minecraft:item.firecharge.use")) impacts.incrementAndGet();
            };
            c.runOnClient(mc->mc.getSoundManager().addListener(listener));
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                var shot=new NetherFlask(p.level(),p,new ItemStack(NetherFlask.LIT));
                shot.setPos(Vec3.atCenterOf(wall.south(2).below()));
                shot.setDeltaMovement(0,-1,0);
                shot.tick();
            });
            c.waitTicks(6);
            check(impacts.get()==0,"No ignition sound on bare stone");
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                var w=p.level();
                var shot=new NetherFlask(w,p,new ItemStack(NetherFlask.LIT));
                shot.setPos(Vec3.atCenterOf(wall.south()));
                shot.setDeltaMovement(0,0,-1);
                shot.tick();
            });
            c.waitFor(mc->mc.level.getBlockState(wall.south()).is(NetherFlask.FLAME),30);
            c.waitTicks(3);
            c.takeScreenshot("portal-side");
            check(impacts.get()==1,"One impact sound on obsidian, got "+impacts.get());
            c.waitTicks(12);
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                var w=p.level();
                check(w.isEmptyBlock(wall.south()),"Single face expired");
                var shot=new FireBottle(w,p,new ItemStack(FireBottle.LIT));
                shot.setPos(Vec3.atCenterOf(wall.south(2).below()));
                shot.setDeltaMovement(0,-1,0);
                shot.tick();
            });
            c.waitFor(mc->impacts.get()>=2,50);
            c.waitTicks(4);
            c.takeScreenshot("fire-bottle");
            check(impacts.get()==2,"One sound for floor fire");
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                var w=p.level();
                for(int x=-3;x<=3;x++) for(int z=1;z<=5;z++) {
                    var pos=wall.offset(x,-1,z);
                    if(w.getBlockState(pos).is(Blocks.FIRE))w.removeBlock(pos,false);
                }
                var shot=new FireBottle(w,p,new ItemStack(FireBottle.LIT));
                shot.setPos(Vec3.atCenterOf(wall.south()));
                shot.setDeltaMovement(0,0,-1);
                shot.tick();
            });
            c.waitFor(mc->impacts.get()==3,50);
            c.waitTicks(5);
            c.takeScreenshot("fire-bottle-wall");
            c.runOnClient(mc->mc.getSoundManager().removeListener(listener));
            check(impacts.get()==3,"One additional flare per spread, got "+impacts.get());
            PrimitiveSurvival.LOGGER.info("BOTTLE_BURN_OK persisted=true expired=true impactSounds={}",impacts.get());
            PrimitiveSurvival.LOGGER.info("BOTTLE_FACES_OK");
            reopened.getServer().runOnServer(server->{
                for(var world:List.of(server.overworld(),server.getLevel(Level.NETHER),server.getLevel(Level.END)))
                    for(var support:List.of(Blocks.NETHERRACK,Blocks.SOUL_SAND,Blocks.SOUL_SOIL))
                        dimensionFuel(world,new BlockPos(5,world.dimension()==Level.NETHER?112:220,
                            support==Blocks.NETHERRACK?6:support==Blocks.SOUL_SAND?8:10),support);
                PrimitiveSurvival.LOGGER.info("NETHERRACK_OK dimensions=3 materials=3 furnaces=3");
            });
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                p.setGameMode(GameType.SURVIVAL);
                p.getInventory().clearContent();
                var id="primitive_survival:brewing/ultimate";
                var row=dev.primitivesurvival.crafting.RecipeCatalog.all().get(id);
                for(var ingredient:row.getAsJsonArray("materials")) {
                    var item=dev.primitivesurvival.crafting.RecipeCatalog.item(ingredient.getAsJsonObject().get("item").getAsString());
                    p.getInventory().add(new ItemStack(item));
                }
                check(dev.primitivesurvival.crafting.HandCrafting.select(p,id).isEmpty()
                    && dev.primitivesurvival.crafting.HandCrafting.craft(p,id,1,Map.of()).equals("crafted:1"),"Ultimate recipe book craft");
                p.inventoryMenu.broadcastChanges();
            });
            c.waitFor(mc->mc.player.getInventory().contains(s->s.is(dev.primitivesurvival.brewing.BrewingItems.ULTIMATE)),100);
            c.runOnClient(mc->{
                var item=mc.player.getInventory().getNonEquipmentItems().stream()
                    .filter(s->s.is(dev.primitivesurvival.brewing.BrewingItems.ULTIMATE)).findFirst().orElseThrow();
                var dose=item.get(dev.primitivesurvival.ModComponents.HERBAL_DOSE);
                check(dose.herbs().equals(dev.primitivesurvival.brewing.BrewingData.ULTIMATE_HERBS)
                    && dose.effects().stream().anyMatch(e->e.id().equals("minecraft:fire_resistance")),"Complete dose synced");
                PrimitiveSurvival.LOGGER.info("ULTIMATE_WART_OK herbs={} effects={}",dose.herbs(),dose.effects().size());
            });
            var pad=new BlockPos(7,116,9);
            var hit=new BlockHitResult(Vec3.atBottomCenterOf(pad.above()),Direction.UP,pad,false);
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                for(var at:List.of(pad,pad.south(2))) {
                    p.level().setBlockAndUpdate(at,Blocks.STONE.defaultBlockState());
                    for(int i=1;i<=3;i++) p.level().removeBlock(at.above(i),false);
                }
                p.teleportTo(7.5,117,11.5);
                for(var hand:InteractionHand.values()) p.setItemInHand(hand,new ItemStack(Items.REDSTONE,3));
                p.inventoryMenu.broadcastChanges();
            });
            c.waitFor(mc->mc.player.getMainHandItem().is(Items.REDSTONE) && mc.player.getOffhandItem().is(Items.REDSTONE)
                && mc.level.getBlockState(pad).is(Blocks.STONE),100);
            c.runOnClient(mc->{
                for(var hand:InteractionHand.values())
                    check(mc.gameMode.useItemOn(mc.player,hand,hit)==net.minecraft.world.InteractionResult.FAIL
                        && mc.player.getItemInHand(hand).getCount()==3,"Client preserves dust "+hand);
            });
            c.waitTicks(6);
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                for(var hand:InteractionHand.values())
                    check(p.getItemInHand(hand).is(Items.REDSTONE) && p.getItemInHand(hand).getCount()==3
                        && p.level().isEmptyBlock(pad.above()),"Server preserves dust "+hand);
                p.setGameMode(GameType.CREATIVE);
            });
            c.waitFor(mc->mc.player.isCreative(),100);
            c.runOnClient(mc->mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,hit));
            c.waitTicks(6);
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                check(p.level().getBlockState(pad.above()).is(Blocks.REDSTONE_WIRE),"Creative placement received");
                PrimitiveSurvival.LOGGER.info("ERA_PLACEMENT_OK hands=2 preserved=6 creative=true");
                var nether=server.getLevel(Level.NETHER);
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(nether,8.5,148,12,Set.of(),180,9,true);
                var furnaces=List.of(Blocks.FURNACE,Facilities.BLOCKS[Facilities.SMALL],Facilities.BLOCKS[Facilities.LARGE]);
                for(int x=0;x<3;x++)for(int row=0;row<2;row++) {
                    var block=furnaces.get(x);
                    var at=new BlockPos(7+x,148+row,8);
                    nether.setBlockAndUpdate(at,block.defaultBlockState().setValue(AbstractFurnaceBlock.FACING,Direction.SOUTH));
                    var be=(net.minecraft.world.Container)nether.getBlockEntity(at);
                    be.setItem(block==Blocks.FURNACE?1:10,new ItemStack(row==0 ? Items.NETHERRACK : x==1 ? Items.SOUL_SOIL : Items.SOUL_SAND));
                    be.setItem(block==Blocks.FURNACE?3:11,new ItemStack(dev.primitivesurvival.ModItems.EMBER));
                }
            });
            c.waitFor(mc->mc.level!=null && mc.level.dimension()==Level.NETHER && mc.player!=null
                && mc.level.getBlockState(new BlockPos(7,149,8)).getValueOrElse(dev.primitivesurvival.furnace.NetherHeat.SOUL,false),400);
            c.getInput().lookAt(180,10);
            c.waitTicks(30);
            reopened.getConnection().waitForChunksRender();
            c.takeScreenshot("soul-hearths");

        }
    }
}
