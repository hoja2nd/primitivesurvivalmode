package dev.primitivesurvival.tobacco;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
/** A stack contains one active cigar; its unused siblings remain ordinary stackable cigars. */
public final class Cigars {
    public static final int FULL=PipeFuel.FULL*2,DISCARD_TICKS=12,STAGES=8;
    public static final DataComponentType<Long> DISCARD=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Tobacco.id("cigar_discard_until"),DataComponentType.<Long>builder().ignoreSwapAnimation().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final DataComponentType<Long> TOKEN=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Tobacco.id("cigar_active_token"),DataComponentType.<Long>builder().ignoreSwapAnimation().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static void initialize(){}
    public static boolean is(ItemStack s){return s.is(Tobacco.CIGAR);}
    public static boolean active(ItemStack s){return is(s)&&(Tobacco.fuel(s).units()>0||s.has(DISCARD));}
    public static float discard(ItemStack s){return is(s)&&s.has(DISCARD)?Math.clamp(1-(s.get(DISCARD)-Tobacco.now())/(float)DISCARD_TICKS,0,1):0;}
    public static int stage(int remaining){return Math.clamp((FULL-remaining)*STAGES/FULL,0,STAGES-1);}
    public static void fresh(ItemStack s){s.remove(DISCARD);s.remove(TOKEN);s.set(Tobacco.FUEL,PipeFuel.EMPTY);s.set(DataComponents.ITEM_MODEL,Tobacco.id("cigar"));}
    public static boolean update(ItemStack s,int extra){
        if(!is(s))return false;long now=Tobacco.now();
        if(s.has(DISCARD)){
            if(now>=s.get(DISCARD)){s.shrink(1);if(!s.isEmpty())fresh(s);}
            else s.set(DataComponents.ITEM_MODEL,Tobacco.id("cigar_lit_7"));
            return true;
        }
        var old=Tobacco.fuel(s);
        // Old saves can carry a different last update tick on each unused stack.
        if(old.units()==0){
            if(!old.equals(PipeFuel.EMPTY)||s.has(TOKEN)||!Tobacco.id("cigar").equals(s.get(DataComponents.ITEM_MODEL)))fresh(s);
            return true;
        }
        var next=old.advance(now,extra);if(!next.equals(old))s.set(Tobacco.FUEL,next);
        if(old.lit()&&next.units()==0){s.set(DISCARD,now+DISCARD_TICKS);s.set(DataComponents.ITEM_MODEL,Tobacco.id("cigar_lit_7"));}
        else s.set(DataComponents.ITEM_MODEL,Tobacco.id(next.lit()?"cigar_lit_"+stage(next.units()):next.units()>0?"cigar_unlit_"+stage(next.units()):"cigar"));
        return true;
    }
}
