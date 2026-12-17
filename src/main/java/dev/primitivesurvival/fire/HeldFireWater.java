package dev.primitivesurvival.fire;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
/** The server validates the owned hand, nearby rendered point and actual loaded water before changing fuel. */
public final class HeldFireWater {
    public static boolean wet(Level level,Vec3 point){
        var at=BlockPos.containing(point);if(!level.hasChunkAt(at))return false;var fluid=level.getFluidState(at);
        if(fluid.is(FluidTags.WATER)&&point.y<at.getY()+fluid.getHeight(level,at))return true;
        var state=level.getBlockState(at);var trough=dev.primitivesurvival.world.TroughWater.volume(state,at);if(trough!=null&&trough.contains(point))return true;
        return state.is(Blocks.WATER_CAULDRON)&&point.x>at.getX()+.125&&point.x<at.getX()+.875&&point.z>at.getZ()+.125&&point.z<at.getZ()+.875&&point.y>at.getY()+.375&&point.y<at.getY()+(6+state.getValue(LayeredCauldronBlock.LEVEL)*3)/16D;
    }
    public static boolean douse(ServerPlayer player,InteractionHand hand,Vec3 point){
        if(!player.isAlive()||player.isSpectator()||!Double.isFinite(point.x)||!Double.isFinite(point.y)||!Double.isFinite(point.z)||!player.getBoundingBox().inflate(1.5).contains(point)||!wet(player.level(),point))return false;
        var stack=player.getItemInHand(hand);long now=LightingClock.now();
        if(Torches.is(stack)&&Torches.ignition(stack,now)){Torches.start(stack);player.setItemInHand(hand,Torches.extinguish(stack,now));}
        else if(ThrownBottle.isLit(stack))player.setItemInHand(hand,ThrownBottle.extinguish(stack));
        else if(Lanterns.burning(stack,now))Lanterns.extinguishInPlace(stack,now);
        else return false;
        player.getInventory().setChanged();player.inventoryMenu.broadcastChanges();player.level().playSound(null,player.blockPosition(),net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH,net.minecraft.sounds.SoundSource.PLAYERS,.5F,1F);return true;
    }
    public static void receive(ServerPlayer player,JsonObject request){var data=request.getAsJsonObject("held_fire_water");int hand=data.get("hand").getAsInt();if(hand<0||hand>1)return;douse(player,hand==0?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND,new Vec3(data.get("x").getAsDouble(),data.get("y").getAsDouble(),data.get("z").getAsDouble()));}
    private HeldFireWater(){}
}
