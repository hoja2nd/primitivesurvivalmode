package dev.primitivesurvival.world;

import java.util.*;

/** Compact connected subsets within existing host intersections; placement guards neighboring pockets. */
public final class OrePocketPlan {
    private static final int[][] FACES={{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
    public record Point(int x,int y,int z,boolean exposed) {}
    public static List<Point> select(Collection<Point> candidates,int maximum,long seed){
        return select(candidates,maximum,seed,0);
    }
    public static List<Point> select(Collection<Point> candidates,int maximum,long seed,int period){
        var available=new HashMap<String,Point>();
        for(var p:candidates)available.put(key(p.x,p.y,p.z),p);
        if(available.isEmpty())return List.of();
        // Visible seeds precede buried ones. Never place ore outside the old candidate
        // envelope or fill cave air. Border candidates must remain eligible for exposure.
        var order=Comparator.comparing(Point::exposed).reversed().thenComparingLong(p->GeologyPlan.hash(seed,period==0?p.x:Math.floorMod(p.x+period/2,period)-period/2,p.y,p.z));
        Point first=available.values().stream().min(order).orElseThrow();
        var result=new ArrayList<Point>();var queue=new PriorityQueue<Point>(order);queue.add(first);available.remove(key(first.x,first.y,first.z));
        while(!queue.isEmpty()&&result.size()<maximum){
            var p=queue.remove();result.add(p);
            for(int[] d:FACES){var next=available.remove(key(p.x+d[0],p.y+d[1],p.z+d[2]));if(next!=null)queue.add(next);}
        }
        return List.copyOf(result);
    }
    private static String key(int x,int y,int z){return x+","+y+","+z;}
}
