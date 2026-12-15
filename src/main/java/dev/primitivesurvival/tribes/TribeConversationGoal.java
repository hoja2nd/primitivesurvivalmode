package dev.primitivesurvival.tribes;
import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** Give a conversation its own native movement/look ownership until that menu releases the NPC. */
public final class TribeConversationGoal extends Goal {
    private final TribeNpc npc;
    public TribeConversationGoal(TribeNpc npc){this.npc=npc;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
    @Override public boolean canUse(){return npc.conversationPlayer()!=null;}
    @Override public boolean canContinueToUse(){return canUse();}
    @Override public boolean requiresUpdateEveryTick(){return true;}
    @Override public void tick(){
        var p=npc.conversationPlayer();
        if(p!=null) faceCustomer(npc,p);
    }
    public static void faceCustomer(Mob npc,Player p){
        npc.getNavigation().stop();npc.getMoveControl().setWait();npc.setZza(0);npc.setXxa(0);
        var motion=npc.getDeltaMovement();npc.setDeltaMovement(0,motion.y,0);
        float yaw=(float)(Mth.atan2(p.getZ()-npc.getZ(),p.getX()-npc.getX())*180/Math.PI)-90;
        npc.setYRot(Mth.rotLerp(.3F,npc.getYRot(),yaw));npc.yBodyRot=npc.getYRot();
        npc.getLookControl().setLookAt(p,40,40);
    }
}
