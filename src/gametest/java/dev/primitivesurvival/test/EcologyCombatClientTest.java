package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.world.Geology;
import dev.primitivesurvival.world.SurfaceResources;
import dev.primitivesurvival.metallurgy.Facilities;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
public final class EcologyCombatClientTest implements FabricClientGameTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    @Override public void runTest(ClientGameTestContext context){
        try(var world=context.worldBuilder().adjustSettings(ui->{ui.setName("Ecology combat and art");ui.setAllowCommands(true);ui.setDifficulty(net.minecraft.world.Difficulty.NORMAL);}).create()){
            world.getConnection().waitForChunksRender();var center=new AtomicReference<BlockPos>();var animal=new AtomicReference<WildAnimal>();var target=new AtomicReference<net.minecraft.world.entity.animal.Animal>();
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getAbilities().invulnerable=false;p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);p.setHealth(20);p.getInventory().clearContent();
                var at=new BlockPos(Math.floorDiv(p.blockPosition().getX(),16)*16+8,p.blockPosition().getY()+30,Math.floorDiv(p.blockPosition().getZ(),16)*16+8);center.set(at);
                for(int x=-26;x<=26;x++)for(int z=-26;z<=26;z++){p.level().setBlock(at.offset(x,0,z),Blocks.STONE.defaultBlockState(),2);for(int y=1;y<15;y++)p.level().setBlock(at.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);}
                p.teleportTo(at.getX()+.5,at.getY()+1,at.getZ()+.5);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ModItems.GRANITE_PEBBLE));
                var cow=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);cow.setNoAi(true);cow.setPos(p.position().add(1,0,0));p.level().addFreshEntity(cow);target.set(cow);
            });
            context.waitTicks(30);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var cow=target.get();float health=cow.getHealth();p.setOnGround(true);p.attack(cow);check(Math.abs(health-cow.getHealth()-3)<.001,"Actual charged granite attack deals three damage");check(p.getAttackStrengthScale(0)<.1,"Actual attack resets cooldown");cow.discard();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ModItems.CHERT_FLAKE));
                var next=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);next.setNoAi(true);next.setPos(p.position().add(1,0,0));p.level().addFreshEntity(next);target.set(next);
            });
            context.waitTicks(30);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var cow=target.get();float health=cow.getHealth();p.setOnGround(true);p.attack(cow);check(Math.abs(health-cow.getHealth()-3)<.001,"Actual charged flake attack deals three damage");check(Math.abs(p.getAttributeValue(Attributes.ATTACK_SPEED)-3)<.001,"Actual flake attack speed is three per second");cow.discard();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ItemStack.EMPTY);});
            for(String species:new String[]{"deer","boar","bear","aurochs"}){
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setHealth(20);p.teleportTo(center.get().getX()+.5,center.get().getY()+1,center.get().getZ()+.5);var mob=Wildlife.TYPES.get(species).create(p.level(),EntitySpawnReason.COMMAND);mob.setPos(p.position().add(0,0,5));p.level().addFreshEntity(mob);animal.set(mob);});
                context.waitTicks(20);
                world.getServer().runOnServer(server->{var mob=animal.get();check(mob.behavior.equals(switch(species){case "deer"->"flee";case "boar","bear"->"attack";default->"attack";}),"Live animal behavior "+species+" was "+mob.behavior);
                    if(species.equals("boar"))mob.hurtServer((net.minecraft.server.level.ServerLevel)mob.level(),mob.damageSources().playerAttack(world.getConnection().getServerPlayer()),1);
                    if(species.equals("bear")){var p=world.getConnection().getServerPlayer();p.teleportTo(mob.getX()+1,mob.getY(),mob.getZ());}
                });
                if(species.equals("boar")||species.equals("bear")){context.waitTicks(10);world.getServer().runOnServer(server->check(animal.get().behavior.equals("attack"),"Provoked or approached animal attacks"));}
                world.getServer().runOnServer(server->animal.get().discard());
            }
            var guard=new AtomicReference<TribeNpc>();var hunterAi=new AtomicReference<TribeNpc>();
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setHealth(20);var at=center.get();p.teleportTo(at.getX()+.5,at.getY()+1,at.getZ()+10.5);
                check(!new Tribes.CampFeature().place(p.level(),p.level().getChunkSource().getGenerator(),net.minecraft.util.RandomSource.create(0),at),"Retired hostile camp never places");
                for(int dx=-7;dx<=7;dx++)for(int dz=-7;dz<=7;dz++)p.level().setBlock(at.offset(dx,0,dz),Blocks.GRASS_BLOCK.defaultBlockState(),2);
                check(BetaCampFeature.placeCamp(p.level(),at.above(),"woodland",net.minecraft.util.RandomSource.create(0)),"New neutral camp fits a valid clear site");
                var npcs=p.level().getEntitiesOfClass(TribeNpc.class,new AABB(at).inflate(12));check(npcs.size()==4,"Generated camp contains four new members");guard.set(npcs.stream().filter(n->!n.ranged()).findFirst().orElseThrow());
                for(var npc:npcs)if(npc!=guard.get())npc.setNoAi(true);
                for(int i=0;i<Facilities.BLOCKS.length;i++)p.level().setBlock(at.offset(-12+i*3,1,7),Facilities.BLOCKS[i].defaultBlockState(),3);
            });
            context.waitTicks(25);context.getInput().lookAt(center.get().offset(0,2,2));context.takeScreenshot("new-facilities-and-neutral-tribal-camp");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var npc=guard.get();check(npc.getTarget()==null&&npc.tradeAllowed(p),"Ordinary camp stays neutral to an approaching survival player");
                npc.hurtServer(p.level(),npc.damageSources().playerAttack(p),1);check(npc.getTarget()==p&&npc.hostile(p),"Provocation changes only the independent camp relation");
                p.teleportTo(npc.getX()+70,npc.getY(),npc.getZ());
            });context.waitTicks(25);
            world.getServer().runOnServer(server->{var npc=guard.get();check(npc.getTarget()==null,"Defender stops beyond player chase distance");var home=npc.getHomePosition();npc.setPos(home.getX()+26,home.getY(),home.getZ());
                var p=world.getConnection().getServerPlayer();p.setHealth(20);p.teleportTo(home.getX()+.5,home.getY(),home.getZ()+10.5);npc.setNoAi(true);
                var hunter=Tribes.TYPES.get("neanderthal").create(p.level(),EntitySpawnReason.COMMAND);hunter.configure(java.util.UUID.randomUUID(),"neanderthal",p.blockPosition(),true);hunter.setPos(p.position().add(8,0,0));p.level().addFreshEntity(hunter);hunterAi.set(hunter);
            });
            context.waitTicks(100);world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(hunterAi.get().getTarget()==p&&(p.getHealth()<20||!p.level().getEntitiesOfClass(dev.primitivesurvival.combat.JavelinEntity.class,p.getBoundingBox().inflate(12)).isEmpty()),"Neanderthal AI targets and throws an existing stone javelin at a survival player");});

        }
        long exposedTotal=0;
        for(long seed:new long[]{2632026,42,-314159}){
            try(var world=context.worldBuilder().adjustSettings(ui->{ui.setName("Geology seed "+seed);ui.setSeed(Long.toString(seed));ui.setWorldType(ui.getNormalPresetList().getFirst());}).create()){
                world.getConnection().waitForChunksRender();var counts=new long[7];
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var level=p.level();int cx=p.blockPosition().getX()>>4,cz=p.blockPosition().getZ()>>4;long started=System.nanoTime();
                    for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){var chunk=level.getChunk(cx+dx,cz+dz);var pos=new BlockPos.MutableBlockPos();for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=-59;y<96;y++){
                        pos.set((cx+dx)*16+x,y,(cz+dz)*16+z);var state=chunk.getBlockState(pos);if(state.is(Blocks.STONE))counts[4]++;if(Geology.ROCKS.containsValue(state.getBlock()))counts[0]++;if(state.isAir()&&y<32)counts[1]++;if(Geology.ORES.containsValue(state.getBlock())){counts[2]++;for(var direction:Direction.values())if(level.isEmptyBlock(pos.relative(direction))){counts[3]++;break;}}
                    }
                        for(int x=0;x<16;x++)for(int z=0;z<16;z++){int xx=(cx+dx)*16+x,zz=(cz+dz)*16+z;int top=level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,xx,zz);for(int y=top;y>=Math.max(level.getMinY(),top-28);y--){var state=chunk.getBlockState(new BlockPos(xx,y,zz));if(state.is(SurfaceResources.CHERT))counts[5]++;if(state.is(SurfaceResources.STONE)||state.is(SurfaceResources.GRANITE)||state.is(SurfaceResources.QUARTZITE)||state.is(SurfaceResources.HORNFELS)||state.is(SurfaceResources.BASALT))counts[6]++;}}
                    }
                    long scanElapsed=(System.nanoTime()-started)/1000000;long genStart=System.nanoTime();for(int gx=0;gx<2;gx++)for(int gz=0;gz<2;gz++)level.getChunk(cx+32+gx,cz+32+gz);System.out.println("WORLDGEN_TIMING seed="+seed+" newChunks=4 millis="+(System.nanoTime()-genStart)/1000000);System.out.println("GEOLOGY_SCAN seed="+seed+" chunks=25 rocks="+counts[0]+" ordinaryStone="+counts[4]+" caveAir="+counts[1]+" ore="+counts[2]+" exposedOre="+counts[3]+" scanMs="+scanElapsed);check(counts[0]+counts[4]>0&&counts[1]>0,"Natural world retains its solid crust and original caves; rare hosts need not occur in every spawn patch");
                    System.out.println("STARTER_STONES seed="+seed+" chert="+counts[5]+" hardStrikers="+counts[6]);check(counts[5]>=2&&counts[6]>=2,"Each real spawn sample provides both knapping material and hard stone strikers");
                });exposedTotal+=counts[3];
            }
        }
        check(exposedTotal>0,"Mineral veins are exposed to naturally generated caves across the sampled seeds");
    }
}
