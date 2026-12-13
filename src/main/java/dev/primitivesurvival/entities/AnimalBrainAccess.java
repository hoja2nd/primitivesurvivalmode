package dev.primitivesurvival.entities;
import net.minecraft.world.entity.ai.goal.GoalSelector;
public interface AnimalBrainAccess {
    AnimalBrain primitive$brain();
    void primitive$brain(AnimalBrain brain);
    GoalSelector primitive$goals();
    GoalSelector primitive$targets();
}
