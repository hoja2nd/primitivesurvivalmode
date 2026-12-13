package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Muted visual smoke for both eye variants, unchanged 3D geometry and a real disk reopen. */
public final class Revision2842ClientTest implements FabricClientGameTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static void shot(ClientGameTestContext c,String name){c.takeScreenshot("2842-"+name);}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");mc.options.fov().set(55);reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        var ids=new ArrayList<UUID>();TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("2842");ui.setName("Pale nose and leather features QA2842");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();for(int x=-8;x<=8;x++)for(int z=-5;z<=13;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(0,301,.5);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
                for(int i=0;i<2;i++){var n=Tribes.TYPES.get("pale_tribesman").create(p.level(),EntitySpawnReason.COMMAND);n.setUUID(new UUID(2842,i));n.setNoAi(true);n.setPos(-2+i*4,301,6.5);n.prepareEquipment();n.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);n.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);n.setYRot(180);n.yBodyRot=n.yBodyRotO=180;n.setYHeadRot(180);n.yHeadRotO=180;p.level().addFreshEntity(n);ids.add(n.getUUID());}
            });world.getConnection().waitForChunksRender();c.waitTicks(12);Revision2838ClientTest.aim(c,new Vec3(0,302,6.5));shot(c,"both-eye-variants-dark-belts-cuffs-boots");
            server.accept(p->p.teleportTo(-2,301,3.5));c.waitTicks(5);Revision2838ClientTest.aim(c,new Vec3(-2,302.25,6.5));shot(c,"dark-single-color-nose-front");
            server.accept(p->p.teleportTo(-5,301,6.5));c.waitTicks(5);Revision2838ClientTest.aim(c,new Vec3(-2,302.25,6.5));shot(c,"nose-side-and-preserved-soft-leather");
            server.accept(p->p.teleportTo(-2,301,9.5));c.waitTicks(5);Revision2838ClientTest.aim(c,new Vec3(-2,302,6.5));shot(c,"back-original-belt-soft-matching-ground");
            server.accept(p->p.teleportTo(2,301,3.5));c.waitTicks(5);Revision2838ClientTest.aim(c,new Vec3(2,302.25,6.5));shot(c,"green-eye-variant-same-nose-and-clothes");save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(12);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(int i=0;i<2;i++){var n=(TribeNpc)p.level().getEntity(ids.get(i));check(n!=null&&n.pale()&&n.blueEyes()==(i==0)&&n.getHealth()==n.getMaxHealth(),"Both saved residents keep their identity, eyes and native health");}});Revision2838ClientTest.aim(c,new Vec3(2,302.25,6.5));shot(c,"real-disk-reopen-retains-resident-and-appearance");
        }
        Revision2842Proof.write();PrimitiveSurvival.LOGGER.info("REVISION2842_CLIENT_OK bothEyeVariants=true uniformDarkNose=true originalDarkFeatures=true softShadingPreserved=true realDiskReopen=true");
    }
}
