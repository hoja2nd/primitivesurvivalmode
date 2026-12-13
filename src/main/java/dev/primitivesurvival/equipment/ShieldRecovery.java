package dev.primitivesurvival.equipment;

import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.item.ItemStack;

/** Native synchronized item cooldown after a successful block, including attached shields. */
public final class ShieldRecovery {
    private static volatile int afterBlockTicks=10;
    public static int afterBlockTicks(){return afterBlockTicks;}
    public static void afterBlock(ServerPlayer player,ItemStack shield){
        if(afterBlockTicks<=0||shield.isEmpty())return;
        // An axe may already have disabled the shield for longer during native block resolution.
        if(!player.getCooldowns().isOnCooldown(shield))player.getCooldowns().addCooldown(shield,afterBlockTicks);
        player.stopUsingItem();
    }
    public static void initialize(){
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.parse("primitive_survival:shield_recovery"),new SimpleReloadListener<Integer>(){
            @Override protected Integer prepare(PreparableReloadListener.SharedState state){
                try(var reader=state.resourceManager().getResourceOrThrow(Identifier.parse("primitive_survival:equipment/shield_recovery.json")).openAsReader()){
                    int ticks=JsonParser.parseReader(reader).getAsJsonObject().get("after_block_ticks").getAsInt();
                    if(ticks<0||ticks>1200)throw new IllegalArgumentException("after_block_ticks must be between 0 and 1200");
                    return ticks;
                }catch(Exception e){throw new IllegalArgumentException("Invalid shield recovery data",e);}
            }
            @Override protected void apply(Integer ticks,PreparableReloadListener.SharedState state){afterBlockTicks=ticks;}
        });
    }
    private ShieldRecovery(){}
}
