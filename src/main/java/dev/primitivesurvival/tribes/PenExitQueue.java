package dev.primitivesurvival.tribes;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Only one resident approaches a narrow gate; other exiting residents wait inside. */
public final class PenExitQueue {
    private static final Map<ServerLevel,Map<BlockPos,Entry>> QUEUES=new IdentityHashMap<>();
    private static final class Entry {UUID owner;final Map<UUID,Long> people=new LinkedHashMap<>();}
    public static void initialize(){net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s->QUEUES.clear());}
    private static Entry current(ServerLevel world,PenNavigation.Pen pen){var map=QUEUES.computeIfAbsent(world,k->new HashMap<>());var entry=map.computeIfAbsent(pen.gate(),k->new Entry());entry.people.entrySet().removeIf(e->e.getValue()<world.getGameTime()||!(world.getEntity(e.getKey()) instanceof TribeNpc n)||!n.isAlive());if(!entry.people.containsKey(entry.owner))entry.owner=null;return entry;}
    public static void join(TribeNpc n,PenNavigation.Pen pen){current((ServerLevel)n.level(),pen).people.put(n.getUUID(),n.level().getGameTime()+100);}
    public static boolean acquire(TribeNpc n,PenNavigation.Pen pen){join(n,pen);var entry=current((ServerLevel)n.level(),pen);if(entry.owner==null)entry.owner=entry.people.keySet().iterator().next();return entry.owner.equals(n.getUUID());}
    public static boolean pending(ServerLevel world,PenNavigation.Pen pen){var map=QUEUES.get(world);return map!=null&&map.containsKey(pen.gate())&&!current(world,pen).people.isEmpty();}
    public static void leave(TribeNpc n,PenNavigation.Pen pen){var map=QUEUES.get((ServerLevel)n.level());if(map==null)return;var entry=map.get(pen.gate());if(entry==null)return;entry.people.remove(n.getUUID());if(n.getUUID().equals(entry.owner))entry.owner=null;if(entry.people.isEmpty())map.remove(pen.gate());}
    private PenExitQueue(){}
}
