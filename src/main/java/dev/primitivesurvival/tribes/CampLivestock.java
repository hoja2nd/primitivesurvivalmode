package dev.primitivesurvival.tribes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.primitivesurvival.entities.*;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.ai.goal.Goal;

/** Persistent camp ownership; calm livestock still roam, return, breed and defend normally. */
public final class CampLivestock {
    public static final class Ownership {
        final UUID camp;final BlockPos pen;long nextFeed;boolean installed,registered,tack;
        Ownership(String camp,BlockPos pen,long feed,boolean tack){this.camp=UUID.fromString(camp);this.pen=pen.immutable();nextFeed=feed;this.tack=tack;}
        static final Codec<Ownership> CODEC=RecordCodecBuilder.create(i->i.group(Codec.STRING.fieldOf("camp").forGetter(v->v.camp.toString()),BlockPos.CODEC.fieldOf("pen").forGetter(v->v.pen),Codec.LONG.optionalFieldOf("feed",0L).forGetter(v->v.nextFeed),Codec.BOOL.optionalFieldOf("tack",false).forGetter(v->v.tack)).apply(i,Ownership::new));
    }
    public static final AttachmentType<Ownership> TYPE=AttachmentRegistry.create(Identifier.parse("primitive_survival:camp_livestock"),b->b.persistent(Ownership.CODEC));
    public static Ownership get(Entity animal){return animal.getAttached(TYPE);}
    public static UUID owner(Entity animal){var state=get(animal);return state==null?null:state.camp;}
    public static void assign(Animal animal,UUID camp,BlockPos pen){animal.setAttached(TYPE,new Ownership(camp.toString(),pen,0,false));equip(animal);}
    private static void equip(Animal animal){
        var own=get(animal);if(own==null||own.tack||animal.level().isClientSide())return;own.tack=true;
        if(animal instanceof AbstractHorse horse&&dev.primitivesurvival.mounts.Mounts.supports(horse)){
            horse.setTamed(true);var reins=dev.primitivesurvival.mounts.Mounts.state(horse).reins;
            if(!horse.isSaddled()&&reins.getItem(0).isEmpty())reins.setItem(0,new net.minecraft.world.item.ItemStack(dev.primitivesurvival.ModItems.ROPE));
        }
    }
    public static boolean friendly(Entity animal,LivingEntity other){var camp=owner(animal);return camp!=null&&other instanceof TribeNpc npc&&camp.equals(npc.campId());}
    public static void initialize(){
        ServerEntityEvents.ENTITY_LOAD.register((e,w)->{if(e instanceof Animal a&&get(a)!=null)install(a);});
        ServerLivingEntityEvents.AFTER_DEATH.register((e,s)->{var own=get(e);if(own!=null&&e.level() instanceof ServerLevel w){
            if(s.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)CampProperty.anger(player,own.camp);
            CampLedger.get(w).animal(own.camp,e.getUUID(),false);
        }});
    }
    public static void install(Animal animal){
        equip(animal);
        var own=get(animal);if(own==null||own.installed)return;own.installed=true;
        ((AnimalBrainAccess)animal).primitive$goals().addGoal(3,new Goal(){
            long next;
            {setFlags(EnumSet.of(Flag.MOVE));}
            @Override public boolean canUse(){
                if(!(animal.level() instanceof ServerLevel world)||animal.getTarget()!=null||!world.hasNearbyAlivePlayer(animal.getX(),animal.getY(),animal.getZ(),TribeData.get().sleep()))return false;
                var brain=AnimalBrain.get(animal);if(brain!=null&&brain.state()!=AnimalBrain.State.ROAM)return false;
                var camp=CampLedger.get(world).get(own.camp);if(camp==null)return false;
                if(!own.registered){if(Boolean.FALSE.equals(camp.sites().livestock().get(animal.getUUID().toString()))){animal.discard();return false;}CampLedger.get(world).animal(own.camp,animal.getUUID(),true);own.registered=true;}
                if(camp.destroyed()||animal.isVehicle())return false;
                return own.pen.distToCenterSqr(animal.position())>16;
            }
            @Override public boolean canContinueToUse(){return canUse();}
            @Override public void tick(){
                long now=animal.level().getGameTime();if(now<next)return;next=now+40;
                var path=animal.getNavigation().createPath(own.pen,1);
                animal.getNavigation().moveTo(path,1);
            }
        });
    }
    /** Retained for old callers; ownership does not enable NPC caretaking. */
    public static boolean guide(Animal animal,TribeNpc caretaker,BlockPos destination){return false;}
    public static void steerMount(TribeNpc rider,BlockPos destination){}
}
