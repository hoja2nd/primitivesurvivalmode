package dev.primitivesurvival.test;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.combat.MetalWeapons;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
public final class MountedCombatClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 at){var a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(4);}
    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Mounted native sword combat");ui.setAllowCommands(true);}).create()){
            var mount=new AtomicReference<AbstractHorse>();var enemy=new AtomicReference<LivingEntity>();
            for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE)){
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,301,.5);var m=type.create(p.level(),EntitySpawnReason.COMMAND);m.setPos(.5,301,.5);m.setNoAi(true);m.tameWithName(p);m.setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE));p.level().addFreshEntity(m);mount.set(m);p.startRiding(m);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(MetalWeapons.ITEMS.get("iron_longsword")));p.inventoryMenu.broadcastChanges();var e=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);e.setNoAi(true);e.setPos(.5,301,3.3);p.level().addFreshEntity(e);enemy.set(e);});c.waitTicks(30);
                float health=mount.get().getHealth();aim(c,mount.get().getEyePosition());c.runOnClient(mc->check(!(mc.hitResult instanceof EntityHitResult hit)||!hit.getEntity().getUUID().equals(mount.get().getUUID()),"Native crosshair skips the current mount"));c.getInput().pressMouse(1);c.waitTicks(5);world.getServer().runOnServer(s->check(mount.get().getHealth()==health,"An actual downward swing never hurts the current mount"));
                c.waitTicks(25);aim(c,enemy.get().getEyePosition());c.runOnClient(mc->check(mc.hitResult instanceof EntityHitResult hit&&hit.getEntity().getUUID().equals(enemy.get().getUUID()),"Native mounted crosshair reaches the intended enemy through the own-mount filter"));c.getInput().pressMouse(1);c.waitTicks(5);world.getServer().runOnServer(s->check(enemy.get().getHealth()<enemy.get().getMaxHealth()&&mount.get().getHealth()==health,"A real C2S longsword attack damages the enemy and preserves the mount"));c.takeScreenshot("mounted-native-sword-safe-"+type);
                world.getServer().runOnServer(s->{world.getConnection().getServerPlayer().stopRiding();mount.get().discard();enemy.get().discard();});c.waitTicks(4);
            }
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_MOUNTED_SWORD_CLIENT_OK threeSpecies=true nativePicking=true ownMountSkipped=true actualAttackPackets=true enemyDamage=true mountDamageZero=true");
    }
}
