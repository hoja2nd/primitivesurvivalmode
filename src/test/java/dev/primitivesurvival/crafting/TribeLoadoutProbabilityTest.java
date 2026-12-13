package dev.primitivesurvival.crafting;

import dev.primitivesurvival.tribes.TribeLoadouts;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TribeLoadoutProbabilityTest {
    @Test void newArmorRateIsThreePercentWithTheOriginalPieceAndMetalMix(){
        var random=new Random(287);int count=0;int[] pieces=new int[4],metals=new int[4];var names=List.of("bronze","brass","iron","gold");
        for(int i=0;i<200000;i++){
            var id=new UUID(random.nextLong(),random.nextLong());var roll=TribeLoadouts.roll(id);
            if(i<20)assertEquals(roll,TribeLoadouts.roll(id));
            if(roll.armor()){count++;pieces[roll.pieces()]++;metals[names.indexOf(roll.armorMetal())]++;assertTrue(roll.metal());}
        }
        assertTrue(count>5600&&count<6400,"Observed armor count: "+count);
        for(int i=1;i<=3;i++)assertTrue(pieces[i]>count*.29&&pieces[i]<count*.38);
        assertTrue(metals[0]>count*.35&&metals[0]<count*.45);for(int i=1;i<4;i++)assertTrue(metals[i]>count*.16&&metals[i]<count*.24);
    }
}
