package dev.primitivesurvival.tribes;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/** Native pursuit and strikes, with the same full-charge duration as a player's attack-speed attribute. */
public final class TribalMeleeGoal extends MeleeAttackGoal {
    private final TribeNpc npc;
    private long lastAttack=Long.MIN_VALUE;
    public TribalMeleeGoal(TribeNpc npc){super(npc,npc.barbarian()?1.15:1.4,true);this.npc=npc;}
    @Override public boolean canUse(){return !npc.drinkingMedicine()&&!npc.ranged()&&npc.canPursue(npc.getTarget())&&super.canUse();}
    @Override public boolean canContinueToUse(){return !npc.drinkingMedicine()&&!npc.ranged()&&npc.canPursue(npc.getTarget());}
    public int attackIntervalTicks(){return Math.max(1,Mth.ceil((float)(20.0/npc.getAttributeValue(Attributes.ATTACK_SPEED))));}
    @Override protected int getAttackInterval(){return attackIntervalTicks();}
    @Override protected void resetAttackCooldown(){lastAttack=npc.level().getGameTime();}
    @Override protected boolean isTimeToAttack(){return npc.getAttributeValue(Attributes.ATTACK_SPEED)>0&&(lastAttack==Long.MIN_VALUE||npc.level().getGameTime()-lastAttack>=getAttackInterval());}
    @Override protected int getTicksUntilNextAttack(){return lastAttack==Long.MIN_VALUE?0:(int)Math.max(0,getAttackInterval()-(npc.level().getGameTime()-lastAttack));}
}
