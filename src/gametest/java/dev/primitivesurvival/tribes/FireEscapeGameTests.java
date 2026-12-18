package dev.primitivesurvival.tribes;

import dev.primitivesurvival.test.Molar2812GameTests;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.*;

public final class FireEscapeGameTests {
    @GameTest public void hazardsAndBarriers(GameTestHelper h){
        var w=h.getLevel();
        var start=h.absolutePos(new BlockPos(2,181,2));
        var npc=Tribes.TYPES.get("pale_tribesman").create(w,EntitySpawnReason.COMMAND);
        npc.setPos(Vec3.atBottomCenterOf(start));
        npc.setOnGround(true);
        for(int x=0;x<=5;x++)for(int z=0;z<=1;z++)
            w.setBlock(start.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);
        w.setBlock(start,Blocks.FIRE.defaultBlockState(),2);
        var obstacle=start.east();
        w.setBlock(obstacle.north(),Blocks.STONE.defaultBlockState(),2);
        for(var hazard:List.of(Blocks.FIRE.defaultBlockState(),Blocks.SOUL_FIRE.defaultBlockState(),
                Blocks.CAMPFIRE.defaultBlockState(),Blocks.LAVA.defaultBlockState(),
                dev.primitivesurvival.fire.BottleWallFire.attached(Direction.NORTH,false),
                dev.primitivesurvival.world.SurfaceResources.SMALL_BRANCH.defaultBlockState()
                        .setValue(dev.primitivesurvival.world.SurfaceCoverBlock.FLAME,1),
                Blocks.OAK_FENCE.defaultBlockState())){
            w.setBlock(obstacle.below(),(hazard.is(Blocks.SOUL_FIRE)?Blocks.SOUL_SOIL:Blocks.STONE).defaultBlockState(),2);
            w.setBlock(obstacle,hazard,2);
            h.assertTrue(w.getBlockState(obstacle)==hazard,Component.literal("Fixture "+hazard));
            h.assertTrue(FireEscapeRoute.available(w),Component.literal("Search budget"));
            var route=FireEscapeRoute.find(npc,w);
            h.assertTrue(route!=null && route.path.getNextNodePos().equals(start.south())
                && route.path.getTarget().distChessboard(start)<=4,Component.literal("First ring bypass "+hazard));
            h.assertTrue(!route.changed(w,true),Component.literal("Stable escape path"));
            var head=start.south().above();
            w.setBlock(head.west(),Blocks.STONE.defaultBlockState(),2);
            w.setBlock(head,dev.primitivesurvival.fire.BottleWallFire.attached(Direction.WEST,false),2);
            h.assertTrue(EscapeCampfireGoal.hot(w.getBlockState(head)),Component.literal("Head fixture"));
            h.assertTrue(route.changed(w,false),Component.literal("Fire at head height invalidates path"));
            w.removeBlock(start.south().above(),false);
        }
        npc.discard();
        h.succeed();
    }

    @GameTest(maxTicks=130) public void evacuation(GameTestHelper h){
        var player=Molar2812GameTests.player(h);
        // Keep the long aisle inside the template's ticking chunk even when the runner
        // randomizes the structure origin at a chunk boundary. Do not add chunk tickets.
        var pos=h.absolutePos(new BlockPos(1,227,1));
        var scene=new Scene(player,new BlockPos((pos.getX()&~15)+2,pos.getY(),(pos.getZ()&~15)+8));
        for(int i=1;i<=110;i++){
            int tick=i;
            h.runAtTickTime(i,()->{
                scene.tick(tick);
                if(tick==110){
                    String result=scene.result();
                    scene.close();
                    player.discard();
                    h.assertTrue(result.isEmpty(),Component.literal(result));
                    h.succeed();
                }
            });
        }
    }

    /** Identical courses on the test server and the integrated client server. */
    public static final class Scene {
        private final ServerLevel world;
        private final ServerPlayer player;
        private final BlockPos base;
        private final List<TribeNpc> actors=new ArrayList<>();
        private final List<String> failures=new ArrayList<>();
        private final Set<Integer> active=new HashSet<>(),finished=new HashSet<>();
        private final Map<Integer,Path> first=new HashMap<>();
        private final LivingEntity enemy;
        private boolean spread,rerouted,opened,passed,escapedSleep,combat,returned,unlocked;
        private int simultaneous,combatStarts;
        private boolean fightingEscape;

        private BlockPos start(int i){return base.above(i*9);}
        private void block(BlockPos pos,Block block){world.setBlock(pos,block.defaultBlockState(),2);}
        private void floor(BlockPos pos){block(pos.below(),Blocks.STONE);}
        private TribeNpc actor(int i,String id,boolean trading){
            var pos=start(i);
            var n=Tribes.TYPES.get(id).create(world,EntitySpawnReason.COMMAND);
            n.configure(UUID.randomUUID(),"woodland",pos,false);
            n.setPos(Vec3.atBottomCenterOf(pos));
            n.setOnGround(true);
            n.nextActivity=n.nextWork=Long.MAX_VALUE;
            world.addFreshEntity(n);
            if(trading)n.acquireTrader(player);
            actors.add(n);
            return n;
        }

        // Hot margins leave a walkable aisle but no cool refuge until the far end.
        private void aisle(int i,int distance,boolean bypass){
            var at=start(i);
            for(int x=0;x<=distance+1;x++){
                int y=i==3?Math.min(2,x):0;
                var p=at.offset(x,y,0);
                floor(p);
                if(bypass)floor(p.south());
                if(x<=distance-2)for(var side:List.of(p.north(),p.south(bypass?2:1))){
                    block(side.below(),Blocks.MAGMA_BLOCK);
                    for(int k=0;k<3;k++)block(side.above(k),Blocks.STONE);
                }
                if(i==2 && x<=3)block(p.above(3),Blocks.STONE);
                if(i==3 && x>0 && x<=2)
                    world.setBlock(p.below(),Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.EAST),2);
            }
        }

        public Scene(ServerPlayer player,BlockPos base){
            this.player=player;
            world=player.level();
            this.base=base;
            aisle(0,6,true);
            aisle(1,11,true);
            aisle(2,6,false);
            aisle(3,5,false);
            block(start(0).east(3),Blocks.FIRE);
            for(int y=0;y<=2;y++)block(start(2).west().above(y),Blocks.STONE);
            var door=Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.EAST);
            world.setBlock(start(2).east(3),door,2);
            world.setBlock(start(2).east(3).above(),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);
            for(int i=0;i<4;i++)actor(i,i==1?"pale_tribesman":"tribesman",true);

            // One burning cell to the east versus two to the west. No diagonal exits.
            for(int x=-4;x<=4;x++)floor(start(4).east(x));
            for(int dx:new int[]{-2,-1,1})block(start(4).east(dx),Blocks.FIRE);
            for(Direction dir:List.of(Direction.NORTH,Direction.SOUTH)){
                floor(start(4).relative(dir));
                block(start(4).relative(dir),Blocks.FIRE);
            }
            actor(4,"neanderthal",true);

            floor(start(5));
            actor(5,"tribesman",true);
            for(int i=6;i<=8;i++)for(int x=-3;x<=3;x++)for(int z=-2;z<=2;z++)floor(start(i).offset(x,0,z));
            block(start(6).east(),Blocks.CAMPFIRE);
            actor(6,"pale_tribesman",true);
            var bed=dev.primitivesurvival.equipment.FiberBed.BLOCK.defaultBlockState().setValue(BedBlock.FACING,Direction.EAST);
            world.setBlock(start(7).west(),bed.setValue(BedBlock.PART,BedPart.FOOT),2);
            world.setBlock(start(7),bed.setValue(BedBlock.PART,BedPart.HEAD),2);
            var sleeper=actor(7,"tribesman",false);
            sleeper.startSleeping(start(7));
            if(!sleeper.isSleeping())failures.add("sleep setup");
            var warrior=actor(8,"neanderthal",false);
            var opponent=Tribes.TYPES.get("tribesman").create(world,EntitySpawnReason.COMMAND);
            opponent.configure(UUID.randomUUID(),"woodland",start(8).east(3),false);
            opponent.setNoAi(true);
            enemy=opponent;
            enemy.setPos(Vec3.atBottomCenterOf(start(8).east(3)));
            world.addFreshEntity(enemy);
            warrior.setTarget(enemy);
            for(int i:new int[]{0,1,2,3,4,5,8})block(start(i),Blocks.FIRE);
            block(start(7).above(),Blocks.FIRE);
        }

        public void tick(int tick){
            int moving=0;
            for(int i=0;i<actors.size();i++){
                var n=actors.get(i);
                var at=start(i);
                var path=n.getNavigation().getPath();
                if(i==8){
                    if(n.escapingFire && !fightingEscape){
                        combatStarts++;
                        if(combatStarts>1)failures.add("Repeated escape tick="+tick+" position="+n.position().subtract(Vec3.atBottomCenterOf(at))+" behavior="+n.behavior+" target="+(n.getTarget()==enemy));
                    }
                    fightingEscape=n.escapingFire;
                }
                if(n.escapingFire){
                    moving++;
                    active.add(i);
                    if(path!=null && !path.isDone())first.putIfAbsent(i,path);
                    if(i==8 && n.getTarget()==enemy)combat=true;
                }else if(active.contains(i))finished.add(i);
                if(i==1 && !spread && n.escapingFire && n.getX()>at.getX()+1.2){
                    block(at.east(5),Blocks.FIRE);
                    spread=true;
                }
                if(i==1 && spread && path!=null && path!=first.get(1))rerouted=true;
                if(i<2 && n.getBoundingBox().intersects(new AABB(at.east(i==0?3:5))))passed=true;
                if(i==2 && world.getBlockState(at.east(3)).getOptionalValue(DoorBlock.OPEN).orElse(false))opened=true;
                if(i==5 && tick==20){
                    unlocked=!n.escapingFire && n.trading() && !active.contains(i);
                    for(int x=1;x<=3;x++)floor(at.east(x));
                }
                if(i==7 && !n.isSleeping() && !EscapeCampfireGoal.exposed(n))escapedSleep=true;
                if(i==0 && finished.contains(i) && n.conversationPlayer()==player && n.getNavigation().isDone()
                        && n.getDeltaMovement().horizontalDistanceSqr()<1e-6)returned=true;
            }
            simultaneous=Math.max(simultaneous,moving);
        }

        public String result(){
            for(int i=0;i<actors.size();i++){
                var n=actors.get(i);
                if(!n.isAlive() || n.escapingFire)failures.add("not released "+i+" health="+n.getHealth()+" active="+n.escapingFire);
                if(i==8 && (combatStarts!=1 || !finished.contains(i)))failures.add("combat starts "+combatStarts);
                if(i<=5 && !finished.contains(i))failures.add("no escape "+i);
                if(i<=5 && n.getX()<start(i).getX()+new int[]{6,11,6,5,3,2}[i])failures.add("short "+i);
            }
            if(first.get(0)==null || first.get(0).getTarget().getX()!=start(0).getX()+6)failures.add("8 ring");
            if(first.get(1)==null || first.get(1).getTarget().getX()!=start(1).getX()+11)failures.add("16 ring");
            if(first.get(4)==null || !first.get(4).getTarget().equals(start(4).east(3)))failures.add("least damage");
            if(!spread || !rerouted || passed)failures.add("detour spread="+spread+" reroute="+rerouted+" crossed="+passed);
            if(!opened || actors.get(3).getY()<start(3).getY()+1.9)failures.add("door="+opened+" stairs");
            if(!unlocked || !escapedSleep || !combat || !returned || simultaneous<4 || active.contains(6))
                failures.add("retry="+unlocked+" sleep="+escapedSleep+" combat="+combat+" resumed="+returned+" concurrent="+simultaneous+" active="+active);
            if(failures.isEmpty())return "";
            for(int i=0;i<actors.size();i++)failures.add(i+" "+actors.get(i).position().subtract(Vec3.atBottomCenterOf(start(i)))+" target="+(first.containsKey(i)?first.get(i).getTarget().subtract(start(i)):"none"));
            return String.join(" / ",failures);
        }

        public void close(){actors.forEach(TribeNpc::discard);enemy.discard();}
    }
}
