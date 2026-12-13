package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
final class Carcass2818ClientCases {
    static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    static List<UUID> run(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server){
        var bodies=new ArrayList<CarcassEntity>();double[] low=new double[6],high=new double[6],speed=new double[6];Arrays.fill(low,9999);Arrays.fill(high,-9999);
        server.accept(p->{p.setGameMode(GameType.CREATIVE);for(var at:BlockPos.betweenClosed(new BlockPos(40,300,13),new BlockPos(60,304,29)))p.level().setBlock(at,(at.getY()==300?Blocks.STONE:Blocks.WATER).defaultBlockState(),2);for(String species:List.of("minecraft:cow","minecraft:turtle","minecraft:dolphin","minecraft:bat","primitive_survival:tribesman","primitive_survival:neanderthal")){var b=Carcasses.TYPE.create(p.level(),EntitySpawnReason.COMMAND);b.species(species);b.setPos(43.5+(bodies.size()%3)*6,301,18.5+(bodies.size()/3)*7);b.expires=p.level().getGameTime()+6000;b.setItem(0,new ItemStack(Items.EMERALD,3));p.level().addFreshEntity(b);bodies.add(b);}p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(51,309,12);});c.waitTicks(170);c.getInput().lookAt(0,30);c.takeScreenshot("2818-all-six-corpses-half-submerged");
        for(int t=0;t<22;t++){c.waitTicks(10);server.accept(p->{for(int i=0;i<6;i++){var b=bodies.get(i);low[i]=Math.min(low[i],b.getY());high[i]=Math.max(high[i],b.getY());speed[i]=Math.max(speed[i],Math.abs(b.getDeltaMovement().y));}});if(t==5||t==15)c.takeScreenshot("2818-slow-small-water-wave-"+t);}
        server.accept(p->{for(int i=0;i<6;i++){var b=bodies.get(i);check(Math.abs(b.getY()-(305-1D/9-b.getBoundingBox().getYsize()/2))<.04&&high[i]-low[i]>.002&&high[i]-low[i]<.04&&speed[i]<.003,"Actual half-submerged slow wave "+b.species()+" range="+(high[i]-low[i])+" speed="+speed[i]);}PrimitiveSurvival.LOGGER.info("CARCASS2818_WATER_OK ranges={} verticalSpeed={}",Arrays.toString(java.util.stream.IntStream.range(0,6).mapToDouble(i->high[i]-low[i]).toArray()),Arrays.toString(speed));var b=bodies.getFirst();p.teleportTo(b.getX()-.3,b.getY(),b.getZ());});double[] x={0};server.accept(p->x[0]=bodies.getFirst().getX());c.waitTicks(12);server.accept(p->{var b=bodies.getFirst();check(b.getX()>x[0]&&b.getX()<x[0]+.4&&b.getItem(0).getCount()==3,"Actual player water contact moves the corpse only a short distance");p.teleportTo(51,309,12);});c.waitTicks(5);c.takeScreenshot("2818-gentle-short-water-contact-push");
        server.accept(p->{for(var at:BlockPos.betweenClosed(new BlockPos(62,300,17),new BlockPos(68,300,25)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);var b=Carcasses.TYPE.create(p.level(),EntitySpawnReason.COMMAND);b.species("minecraft:cow");b.setYRot(90);b.setPos(64.5,300.4,21.5);b.expires=p.level().getGameTime()+6000;p.level().addFreshEntity(b);bodies.add(b);p.teleportTo(64.5,305,17);});c.waitTicks(35);server.accept(p->{var b=bodies.getLast();check(b.onGround()&&b.getY()>=301&&!p.level().getBlockCollisions(b,b.getBoundingBox().deflate(.0001)).iterator().hasNext(),"An initially buried rotated corpse rests above the actual ground");});c.getInput().lookAt(0,40);c.takeScreenshot("2818-rotated-corpse-recovers-above-ground");
        return bodies.subList(0,6).stream().map(CarcassEntity::getUUID).toList();
    }
    static void reopened(ServerPlayer p,List<UUID> ids){p.level().getChunkAt(new BlockPos(49,301,21));for(var id:ids){var b=(CarcassEntity)p.level().getEntity(id);check(b!=null&&b.getItem(0).getCount()==3&&Math.abs(b.getY()-(305-1D/9-b.getBoundingBox().getYsize()/2))<.05,"Half-submerged corpse position and inventory survive actual disk reopen: "+id+" body="+b+(b==null?"":" y="+b.getY()+" height="+b.getBoundingBox().getYsize()+" loot="+b.getItem(0)));}}
}
