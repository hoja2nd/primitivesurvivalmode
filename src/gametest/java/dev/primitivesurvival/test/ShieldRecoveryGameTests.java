package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.equipment.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.GameType;

public final class ShieldRecoveryGameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;
    }
    private static ItemStack instantShield(){
        var item=new ItemStack(ModItems.PRIMITIVE_SHIELD);var b=item.get(DataComponents.BLOCKS_ATTACKS);
        // Isolate recovery from native five-tick raising; the actual client tests keep native data.
        item.set(DataComponents.BLOCKS_ATTACKS,new BlocksAttacks(0,b.disableCooldownScale(),b.damageReductions(),b.itemDamage(),b.bypassedBy(),b.blockSound(),b.disableSound()));return item;
    }
    @GameTest public void successfulBlockLowersShieldAndRecoversAtExactlyTenTicks(GameTestHelper h){
        check(h,ShieldRecovery.afterBlockTicks()==10,"Data defines 0.5 seconds of recovery");
        for(int mode=0;mode<3;mode++){
            var p=player(h);p.setYRot(0);p.setYHeadRot(0);
            var hand=mode==1?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND;
            if(mode==0){ArmShield.set(p,instantShield());ArmShield.start(p);}else{p.setItemInHand(hand,instantShield());p.startUsingItem(hand);}
            var shield=p.getUseItem();var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);wolf.setPos(p.position().add(0,0,2));
            check(h,p.applyItemBlocking(h.getLevel(),p.damageSources().mobAttack(wolf),4)==4,"Frontal damage is blocked");
            check(h,!p.isUsingItem()&&p.getCooldowns().isOnCooldown(shield)&&shield.getDamageValue()==5,"Success lowers shield, starts native cooldown and preserves native wear");
            check(h,p.applyItemBlocking(h.getLevel(),p.damageSources().mobAttack(wolf),4)==0,"A second attack during recovery is not blocked");
            for(int t=0;t<9;t++)p.getCooldowns().tick();
            check(h,p.getCooldowns().isOnCooldown(shield),"Recovery remains active through tick nine");
            if(mode==0){ArmShield.start(p);check(h,!p.isUsingItem(),"Attachment cannot restart during cooldown");}
            p.getCooldowns().tick();check(h,!p.getCooldowns().isOnCooldown(shield),"Recovery expires at tick ten");
        }h.succeed();
    }
    @GameTest public void unblockedOrZeroDamageDoesNotTriggerRecovery(GameTestHelper h){
        var p=player(h);ArmShield.set(p,instantShield());ArmShield.start(p);p.setYRot(0);p.setYHeadRot(0);var shield=ArmShield.get(p);
        var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);wolf.setPos(p.position().add(0,0,-2));
        check(h,p.applyItemBlocking(h.getLevel(),p.damageSources().mobAttack(wolf),4)==0,"Rear attack is outside the shield arc");
        check(h,p.applyItemBlocking(h.getLevel(),p.damageSources().mobAttack(wolf),0)==0,"Zero damage is not a successful block");
        check(h,p.isUsingItem()&&!p.getCooldowns().isOnCooldown(shield)&&shield.getDamageValue()==0,"Neither miss lowers, cools down or wears the shield");h.succeed();
    }
    @GameTest public void recoveryDoesNotShortenNativeAxeDisable(GameTestHelper h){
        var p=player(h);var shield=new ItemStack(ModItems.PRIMITIVE_SHIELD);p.setItemInHand(InteractionHand.MAIN_HAND,shield);p.startUsingItem(InteractionHand.MAIN_HAND);
        shield.get(DataComponents.BLOCKS_ATTACKS).disable(h.getLevel(),p,5,shield);ShieldRecovery.afterBlock(p,shield);
        for(int t=0;t<99;t++)p.getCooldowns().tick();check(h,p.getCooldowns().isOnCooldown(shield),"Native axe disable remains active for 100 ticks");p.getCooldowns().tick();check(h,!p.getCooldowns().isOnCooldown(shield),"Native disable duration remains unchanged");h.succeed();
    }
}
