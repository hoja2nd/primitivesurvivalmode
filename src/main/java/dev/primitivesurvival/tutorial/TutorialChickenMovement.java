package dev.primitivesurvival.tutorial;

import java.util.EnumSet;
import dev.primitivesurvival.entities.AnimalBrainAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.level.pathfinder.Path;

/** Random reachable interior destinations replace all exit-directed panic/avoidance for this bird. */
public final class TutorialChickenMovement extends Goal {
    private final Chicken bird;
    private int chooseAfter;
    public TutorialChickenMovement(Chicken bird){this.bird=bird;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
    public static void install(Chicken bird){var goals=((AnimalBrainAccess)bird).primitive$goals();if(goals.getAvailableGoals().stream().noneMatch(g->g.getGoal() instanceof TutorialChickenMovement))goals.addGoal(-1,new TutorialChickenMovement(bird));}
    @Override public boolean canUse(){return bird.isAlive()&&bird.level() instanceof ServerLevel world&&TutorialRooms.modern(world)&&bird.entityTags().contains(TutorialNature.CHICKEN);}
    @Override public boolean canContinueToUse(){return canUse();}
    @Override public boolean requiresUpdateEveryTick(){return true;}
    @Override public void start(){chooseAfter=0;bird.getNavigation().stop();}
    @Override public void stop(){bird.getNavigation().stop();}
    @Override public void tick(){
        var threat=bird.level().getNearestPlayer(bird,6);boolean panic=threat!=null||bird.hurtTime>0;
        if(--chooseAfter>0&&!bird.getNavigation().isDone())return;
        Path fallback=null;
        for(int attempt=0;attempt<24;attempt++){
            var at=new BlockPos(52+bird.getRandom().nextInt(15),TutorialLessons.Y,-4+bird.getRandom().nextInt(9));
            if(at.distToCenterSqr(bird.position())<4)continue;
            var path=bird.getNavigation().createPath(at,0);if(path==null||!path.canReach())continue;
            if(fallback==null)fallback=path;
            if(threat!=null&&at.distToCenterSqr(threat.position())<Math.max(9,bird.distanceToSqr(threat)))continue;
            bird.getNavigation().moveTo(path,panic?1.4:1);chooseAfter=panic?20+bird.getRandom().nextInt(25):60+bird.getRandom().nextInt(60);return;
        }
        if(fallback!=null)bird.getNavigation().moveTo(fallback,panic?1.4:1);chooseAfter=20;
    }
}
