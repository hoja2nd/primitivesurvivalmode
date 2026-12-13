package dev.primitivesurvival.test;
import dev.primitivesurvival.tobacco.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
public final class Smoking2822GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    @GameTest public void bothSmokingItemsAllowRiddenSprintAndRetainTheOnFootRestriction(GameTestHelper h){
        var p=Molar2812GameTests.player(h);
        for(var item:new Item[]{Tobacco.PIPE,Tobacco.CIGAR})for(var type:java.util.List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE,EntityTypes.CAMEL)){
            p.stopUsingItem();p.setAttached(Tobacco.LOCK,false);p.setSprinting(false);var horse=(AbstractHorse)type.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setPos(p.position());horse.tameWithName(p);horse.setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE));h.getLevel().addFreshEntity(horse);p.startRiding(horse);var s=Tobacco.ignite(item==Tobacco.PIPE?Tobacco.fill(new ItemStack(item)):new ItemStack(item,4));p.setItemInHand(InteractionHand.MAIN_HAND,s);s.use(p.level(),p,InteractionHand.MAIN_HAND);p.setSprinting(true);s.getItem().onUseTick(p.level(),p,s,199);check(h,p.isSprinting()&&Tobacco.inhaling(p),"Mounted smoking preserves sprint for both items and all supported mounts");p.stopRiding();s.getItem().onUseTick(p.level(),p,s,198);p.setSprinting(true);check(h,!p.isSprinting()&&Tobacco.inhaling(p),"Dismounting restores the original on-foot sprint restriction");p.stopUsingItem();horse.discard();
        }h.succeed();
    }
}
