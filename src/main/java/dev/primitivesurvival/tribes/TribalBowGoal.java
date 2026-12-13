package dev.primitivesurvival.tribes;
import java.util.EnumSet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.BowItem;

/** Native player bow use state drives both the arm pose and the pulling item models. */
public final class TribalBowGoal extends Goal {
    static final int RANGE = 16;
    private static final int DRAW_TICKS = 20, RECOVERY_TICKS = 20;
    static final int SHOT_TICKS = DRAW_TICKS + RECOVERY_TICKS;
    private final TribeNpc npc;private int visible,cooldown;
    public TribalBowGoal(TribeNpc npc){this.npc=npc;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
    @Override public boolean canUse(){return !npc.drinkingMedicine()&&npc.ranged()&&npc.canPursue(npc.getTarget())&&npc.hasArrows();}
    @Override public boolean canContinueToUse(){return canUse();}
    @Override public boolean requiresUpdateEveryTick(){return true;}
    @Override public void start(){npc.setAggressive(true);visible=0;cooldown=0;}
    @Override public void stop(){npc.setAggressive(false);if(!npc.drinkingMedicine())npc.stopUsingItem();visible=0;}
    @Override public void tick(){
        var target=npc.getTarget();if(target==null)return;boolean sees=npc.getSensing().hasLineOfSight(target);visible=sees?visible+1:Math.min(-1,visible-1);npc.getLookControl().setLookAt(target,30,30);
        if(npc.distanceToSqr(target)>RANGE*RANGE||visible<20)npc.getNavigation().moveTo(target,1.1);else npc.getNavigation().stop();
        if(npc.isUsingItem()){if(visible < -60)npc.stopUsingItem();else if(sees&&npc.getTicksUsingItem()>=DRAW_TICKS){float power=BowItem.getPowerForTime(npc.getTicksUsingItem());npc.stopUsingItem();npc.performRangedAttack(target,power);cooldown=RECOVERY_TICKS;}}
        else if(--cooldown<=0&&visible>=20)npc.startUsingItem(InteractionHand.MAIN_HAND);
    }
}
