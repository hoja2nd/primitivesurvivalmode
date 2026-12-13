package dev.primitivesurvival.brewing;

import dev.primitivesurvival.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.Map;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.*;

public final class PotBrews {
    public static final String CANE_WINE = "cane_wine";
    private static final Map<String, String> FERMENTED = Map.of("ferment_beer", "beer", "ferment_mead", "mead", "ferment_cane_wine", CANE_WINE);
    public static boolean pot(ItemStack s){return s.is(BrewingItems.FILLED_POT);}
    public static PotBrew content(ItemStack s){return s.getOrDefault(ModComponents.POT_BREW,new PotBrew("water",0,0,-1,600,2400));}
    public static int mashTicks(){return BrewingData.data().getAsJsonObject("pot_brewing").get("mash_ticks").getAsInt();}
    public static int fermentTicks(){return BrewingData.data().getAsJsonObject("pot_brewing").get("ferment_ticks").getAsInt();}
    public static int vinegarTicks(PotBrew b){return b.vinegarTotal()>0&&!(FERMENTED.containsValue(b.stage())&&b.vinegarTotal()==b.fermentTotal()*2)?b.vinegarTotal():configuredVinegarTicks(b);}
    private static int configuredVinegarTicks(PotBrew b){return b.fermentTotal()*BrewingData.data().getAsJsonObject("pot_brewing").get("vinegar_time_multiplier").getAsInt();}
    public static long now(Level level){return level instanceof ServerLevel s?s.getServer().overworld().getGameTime():level.getGameTime();}
    public static boolean fermenting(PotBrew b){return FERMENTED.containsKey(b.stage());}
    public static boolean alcohol(ItemStack s){return pot(s)&&FERMENTED.containsValue(content(s).stage());}
    public static boolean drinkable(ItemStack s){return alcohol(s);}
    public static boolean finished(ItemStack s){return alcohol(s)||pot(s)&&content(s).stage().equals("vinegar");}
    public static void set(ItemStack s,PotBrew b){
        s.set(ModComponents.POT_BREW,b);
        s.set(DataComponents.ITEM_MODEL,Identifier.parse("primitive_survival:fired_pot"));
    }
    public static ItemStack create(String stage){var s=new ItemStack(BrewingItems.FILLED_POT);set(s,new PotBrew(stage,stage.equals("ferment_beer")?mashTicks():0,0,-1,mashTicks(),fermentTicks()));return s;}
    public static void start(ItemStack s,Level level){if(pot(s)&&fermenting(content(s))&&content(s).started()==-1){var b=content(s);set(s,b.with(b.stage(),b.mash(),0,now(level)));}}
    public static void tick(ItemStack s,Level level){
        if(!pot(s)||level.isClientSide())return;start(s,level);var b=content(s);
        if(fermenting(b)){int elapsed=elapsed(s,level);if(elapsed>=b.fermentTotal())set(s,b.with(FERMENTED.get(b.stage()),b.mash(),elapsed,b.started()).sour(b.started()+b.fermentTotal(),0,configuredVinegarTicks(b)));
            else if(elapsed/10!=b.ferment()/10)set(s,b.with(b.stage(),b.mash(),elapsed,b.started()));}
        b=content(s);
        if(alcohol(s)){
            // Older finished pots start this new stage on first observation; fresh batches use the exact alcohol deadline.
            long started=b.vinegarStarted()==-1?now(level):b.vinegarStarted();int total=vinegarTicks(b);
            int progress=(int)Math.min(total,Math.max(0,now(level)-started));
            if(b.vinegarStarted()==-1||total!=b.vinegarTotal()||progress>=total||progress/10!=b.vinegar()/10)set(s,b.sour(started,progress,total));
        }
    }
    /** A pot stays in the small hearth through both gauges; fermentation needs no fuel. */
    public static boolean hearth(FacilityBlockEntity hearth,ServerLevel level,boolean heated){
        if(hearth.large())return false;var s=hearth.getItem(4);tick(s,level);tick(hearth.getItem(9),level);
        if(!pot(s)||content(s).stage().equals("water"))return false;
        var b=content(s);
        if(b.stage().equals("mash")&&heated){
            int progress=Math.min(b.mashTotal(),b.mash()+1);
            set(s,progress==b.mashTotal()?b.with("ferment_beer",progress,0,now(level)):b.with("mash",progress,0,-1));
        }
        if(finished(s)&&hearth.getItem(9).isEmpty()){hearth.setItem(9,s);hearth.setItem(4,ItemStack.EMPTY);}
        hearth.setChanged();return true;
    }
    public static ItemStack displayed(FacilityBlockEntity be){return pot(be.getItem(4))?be.getItem(4):pot(be.getItem(9))?be.getItem(9):ItemStack.EMPTY;}
    public static int elapsed(ItemStack s,Level world){var b=content(s);if(FERMENTED.containsValue(b.stage()))return b.fermentTotal();return fermenting(b)&&b.started()!=-1?(int)Math.min(b.fermentTotal(),Math.max(0,now(world)-b.started())):0;}
    public static int vinegarElapsed(ItemStack s,Level world){var b=content(s);return b.stage().equals("vinegar")?vinegarTicks(b):b.vinegarStarted()==-1?0:(int)Math.min(vinegarTicks(b),Math.max(0,now(world)-b.vinegarStarted()));}
    public static boolean fillFromWater(net.minecraft.world.entity.player.Player player,Level level,InteractionHand hand){
        return fillFromWater(player,level,hand,ModItems.FIRED_POT,()->create("water"));
    }
    public static boolean fillFromWater(net.minecraft.world.entity.player.Player player,Level level,InteractionHand hand,net.minecraft.world.item.Item empty,java.util.function.Supplier<ItemStack> filled){
        var held=player.getItemInHand(hand);if(!held.is(empty))return false;
        var from=player.getEyePosition();var to=from.add(player.getViewVector(1).scale(player.blockInteractionRange()));
        var hit=level.clip(new ClipContext(from,to,ClipContext.Block.OUTLINE,ClipContext.Fluid.SOURCE_ONLY,player));
        if(hit.getType()!=HitResult.Type.BLOCK||!level.getFluidState(hit.getBlockPos()).is(net.minecraft.tags.FluidTags.WATER)||!level.mayInteract(player,hit.getBlockPos()))return false;
        if(!level.isClientSide()){
            player.setItemInHand(hand,ItemUtils.createFilledResult(held,player,filled.get()));
            level.playSound(null,player.blockPosition(),net.minecraft.sounds.SoundEvents.BOTTLE_FILL,net.minecraft.sounds.SoundSource.PLAYERS,1,1);
        }return true;
    }
    public static void initialize(){
        UseItemCallback.EVENT.register((p,w,h)->fillFromWater(p,w,h)?InteractionResult.SUCCESS:InteractionResult.PASS);
        ServerTickEvents.END_SERVER_TICK.register(server->{if(server.getTickCount()%10!=0)return;for(var p:server.getPlayerList().getPlayers()){
            for(var slot:p.containerMenu.slots)tick(slot.getItem(),p.level());tick(p.containerMenu.getCarried(),p.level());
            for(int i=0;i<36;i++)tick(p.getInventory().getItem(i),p.level());tick(p.getOffhandItem(),p.level());
        }});
    }
}
