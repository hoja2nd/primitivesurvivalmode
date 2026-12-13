package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
public final class AttackSpeed2810ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){
        var active=new AtomicBoolean();var viewer=new AtomicReference<ServerPlayer>();var npc=new AtomicReference<TribeNpc>();var hits=new ArrayList<Long>();float[] hp={0};
        ServerTickEvents.START_SERVER_TICK.register(s->{if(active.get()){var p=viewer.get();p.setInvulnerableTime(0);p.damageCooldownTime=0;p.setDeltaMovement(0,0,0);hp[0]=p.getHealth();}});
        ServerTickEvents.END_SERVER_TICK.register(s->{if(active.get()){var p=viewer.get();if(p.getHealth()<hp[0])hits.add(p.level().getGameTime());}});
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Player-equivalent tribe weapon intervals2810");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();viewer.set(p);p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);p.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);});
            for(boolean barbarian:new boolean[]{false,true})for(Item item:(barbarian?new Item[]{ModItems.STONE_AXE,ModItems.STONE_SPEAR}:new Item[]{ModItems.STONE_AXE,ModItems.STONE_KNIFE,dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("iron_longsword")})){
                world.getServer().runOnServer(s->{var p=viewer.get();if(npc.get()!=null)npc.get().discard();p.teleportTo(.5,221,2);p.setHealth(200);p.getFoodData().setFoodLevel(20);p.getFoodData().setSaturation(5);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item));var n=Mercenary288Cases.npc(p.level(),barbarian,.5,221,.5);n.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item));n.setNoAi(false);CampLedger.get(p.level()).anger(n.campId(),p.getUUID());n.setTarget(p);npc.set(n);hits.clear();active.set(true);});c.waitTicks(8);c.getInput().lookAt(new BlockPos(0,222,0));c.waitTicks(85);
                world.getServer().runOnServer(s->{active.set(false);var p=viewer.get();var n=npc.get();int expected=Math.max(1,net.minecraft.util.Mth.ceil(p.getCurrentItemAttackStrengthDelay()));check(AttackSpeed2810GameTests.goal(n).attackIntervalTicks()==expected,"Real NPC attribute equals same equipped player full charge");check(hits.size()>=3,"Real native AI repeatedly strikes actual player: "+barbarian+" "+item+" "+hits);for(int i=1;i<hits.size();i++)check(hits.get(i)-hits.get(i-1)==expected,"Real native hit intervals equal player recharge: "+expected+" / "+hits);PrimitiveSurvival.LOGGER.info("ATTACK2810_REAL barbarian={} weapon={} playerRecharge={} hitTicks={}",barbarian,item,expected,hits);});c.takeScreenshot("2810-"+(barbarian?"barbarian":"tribesman")+"-"+BuiltInName(item)+"-player-attack-interval");
            }
        }finally{active.set(false);viewer.set(null);npc.set(null);}
        PrimitiveSurvival.LOGGER.info("ATTACK2810_CLIENT_OK actualNativeAiBothSpecies=true actualPlayerHits=true sameWeaponFullChargeIntervals=true");
    }
    private static String BuiltInName(Item item){return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();}
}
