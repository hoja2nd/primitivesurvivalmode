package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.equipment.ArmShield;
import dev.primitivesurvival.fire.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
public final class OffhandBeltGameTests {
    private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.setPos(Vec3.atBottomCenterOf(h.absolutePos(new net.minecraft.core.BlockPos(2,2,2))));return p;}
    @GameTest public void legacySeparateShieldMigratesOnceWithoutOverwritingAnOccupiedOffhand(GameTestHelper h){
        var p=player(h);var old=new ItemStack(ModItems.PRIMITIVE_SHIELD);old.setDamageValue(7);old.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("my old shield"));p.setAttached(ArmShield.TYPE,old);
        var saved=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,p.registryAccess());p.saveWithoutId(saved);var loaded=player(h);loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,loaded.registryAccess(),saved.buildResult()));ArmShield.migrate(loaded);
        check(h,ItemStack.matches(loaded.getOffhandItem(),old)&&loaded.getAttachedOrCreate(ArmShield.TYPE).isEmpty(),"Native saved legacy data restores the actual old worn/named shield into the empty offhand once");ArmShield.migrate(loaded);check(h,loaded.getInventory().getNonEquipmentItems().stream().noneMatch(s->s.is(ModItems.PRIMITIVE_SHIELD)),"Repeated migration cannot duplicate the shield into inventory");
        var other=player(h);other.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Torches.ITEM));other.setAttached(ArmShield.TYPE,old);ArmShield.migrate(other);ArmShield.migrate(other);
        check(h,other.getOffhandItem().is(Torches.ITEM)&&other.getInventory().getNonEquipmentItems().stream().filter(s->ItemStack.isSameItemSameComponents(s,old)).mapToInt(ItemStack::getCount).sum()==1,"Occupied offhand survives; old shield is returned to ordinary inventory exactly once");h.succeed();
    }
    @GameTest public void fullInventoryMigrationDropsOnlyTheOldShieldAndRetainsNativeHandOwnership(GameTestHelper h){
        var p=player(h);for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Torches.ITEM));p.setAttached(ArmShield.TYPE,new ItemStack(ModItems.PRIMITIVE_SHIELD));ArmShield.migrate(p);ArmShield.migrate(p);
        var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(5),e->e.getItem().is(ModItems.PRIMITIVE_SHIELD));check(h,drops.stream().mapToInt(e->e.getItem().getCount()).sum()==1&&p.getOffhandItem().is(Torches.ITEM)&&p.getAttachedOrCreate(ArmShield.TYPE).isEmpty(),"Full inventory preserves the current offhand and drops the legacy shield once, without loss");drops.forEach(e->e.discard());
        p.getInventory().clearContent();ArmShield.set(p,new ItemStack(ModItems.PRIMITIVE_SHIELD));var recipe=RecipeCatalog.resolve("primitive_survival:rope",RecipeCatalog.all().get("primitive_survival:rope"),true);check(h,HandCrafting.snapshot(p,recipe).stream().filter(s->s.item().equals("primitive_survival:primitive_shield")).mapToInt(s->s.count()).sum()==1,"Crafting sees the physical offhand once and never duplicates it through the retired shield cell");h.succeed();
    }
    @GameTest public void beltIsOneDerivedDisplayOfTheFiniteStowedBurningLantern(GameTestHelper h){
        var p=player(h);long now=dev.primitivesurvival.fire.LightingClock.now();var lamp=Lanterns.ignite(Lanterns.refill(new ItemStack(Lanterns.ITEM),now),now);p.getInventory().setItem(9,lamp);BeltLanterns.refresh(p);var display=BeltLanterns.display(p);
        check(h,ItemStack.matches(display,lamp)&&p.getInventory().getItem(9)==lamp&&lamp.getCount()==1,"The belt is derived from one real stowed lamp, with the same deadline and no moved/consumed item");BeltLanterns.refresh(p);check(h,p.getAttachedOrCreate(BeltLanterns.DISPLAY)==display,"Unchanged fuel deadline does not resynchronize every tick");
        p.getInventory().setItem(9,ItemStack.EMPTY);p.setItemInHand(InteractionHand.MAIN_HAND,lamp);BeltLanterns.refresh(p);check(h,BeltLanterns.display(p).isEmpty(),"Held lamp renders in the hand instead of also appearing on the belt");p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);dev.primitivesurvival.storage.MaterialPouch.get(p).setItem(0,lamp);BeltLanterns.refresh(p);check(h,!BeltLanterns.display(p).isEmpty(),"Stowed material-pouch lamp also retains its actual ownership");lamp.set(ModComponents.LANTERN_DEADLINE,now-1);BeltLanterns.refresh(p);check(h,BeltLanterns.display(p).isEmpty(),"Expired fuel stops the belt display without manufacturing or deleting its item");h.succeed();
    }
}
