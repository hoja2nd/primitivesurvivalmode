package dev.primitivesurvival.tribes;

import dev.primitivesurvival.combat.WeaponMeleeGoal;

/** Native pursuit and strikes, with the same full-charge duration as a player's attack-speed attribute. */
public final class TribalMeleeGoal extends WeaponMeleeGoal {
    private final TribeNpc npc;
    public TribalMeleeGoal(TribeNpc npc){super(npc,npc.barbarian()?1.15:1.4);this.npc=npc;}
    @Override public boolean canUse(){return !npc.drinkingMedicine()&&!npc.ranged()&&npc.canPursue(npc.getTarget())&&super.canUse();}
    @Override public boolean canContinueToUse(){return !npc.drinkingMedicine()&&!npc.ranged()&&npc.canPursue(npc.getTarget());}
}
