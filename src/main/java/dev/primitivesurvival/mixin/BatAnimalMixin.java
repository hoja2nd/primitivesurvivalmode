package dev.primitivesurvival.mixin;

import dev.primitivesurvival.entities.*;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bats use native free-flight steering, not PathfinderMob's walking navigation. */
@Mixin(Bat.class)
public abstract class BatAnimalMixin {
    @Shadow private BlockPos targetPosition;
    @Unique private UUID primitive$threat;
    @Unique private long primitive$nextScan;
    @Inject(method="customServerAiStep",at=@At("HEAD"))
    private void primitive$flee(ServerLevel level,CallbackInfo ci){
        var bat=(Bat)(Object)this;var profile=AnimalAIConfig.get("minecraft:bat");if(profile==null)return;
        LivingEntity threat=primitive$threat==null?null:level.getEntity(primitive$threat) instanceof LivingEntity l?l:null;
        if(threat!=null&&(!threat.isAlive()||threat instanceof Player p&&(p.isSpectator()||p.hasInfiniteMaterials())||bat.distanceToSqr(threat)>=profile.safe()*profile.safe()))threat=null;
        if(level.getGameTime()>=primitive$nextScan){
            primitive$nextScan=level.getGameTime()+profile.scanTicks();
            if(threat==null){double nearest=Double.MAX_VALUE;
                for(var e:level.getEntitiesOfClass(LivingEntity.class,bat.getBoundingBox().inflate(profile.flee()),e->e!=bat&&e.isAlive())){
                    var p=AnimalAIConfig.get(AnimalBrain.id(e));
                    boolean danger=e instanceof Player player&&!player.isSpectator()&&!player.hasInfiniteMaterials()||p!=null&&p.has("predator");
                    double radius=profile.flee()*ScentMasking.multiplier(e,true),distance=bat.distanceToSqr(e);
                    if(danger&&distance<=radius*radius&&distance<nearest&&bat.getSensing().hasLineOfSight(e)){threat=e;nearest=distance;}
                }
            }
        }
        primitive$threat=threat==null?null:threat.getUUID();if(threat==null)return;
        bat.setResting(false);
        var away=bat.position().subtract(threat.position());if(away.horizontalDistanceSqr()<.01)away=new Vec3(1,0,0);away=new Vec3(away.x,0,away.z).normalize();
        // Keep ordinary native flight acceleration and collision. Search a few empty air waypoints only.
        if(targetPosition==null||targetPosition.distSqr(bat.blockPosition())<9||Vec3.atCenterOf(targetPosition).subtract(bat.position()).dot(away)<1){
            for(int dy:new int[]{1,3,-1,5}){var at=BlockPos.containing(bat.position().add(away.scale(12)).add(0,dy,0));if(level.isEmptyBlock(at)&&level.isEmptyBlock(at.above())){targetPosition=at;break;}}
        }
    }
    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void primitive$save(ValueOutput out,CallbackInfo ci){if(primitive$threat!=null)out.putString("PrimitiveBatThreat",primitive$threat.toString());}
    @Inject(method="readAdditionalSaveData",at=@At("TAIL"))
    private void primitive$load(ValueInput in,CallbackInfo ci){try{String s=in.getStringOr("PrimitiveBatThreat","");primitive$threat=s.isEmpty()?null:UUID.fromString(s);}catch(IllegalArgumentException e){primitive$threat=null;}}
}
