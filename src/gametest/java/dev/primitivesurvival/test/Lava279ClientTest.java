package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Lava279ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static CarcassEntity cow(net.minecraft.server.level.ServerLevel w,Vec3 at){var v=EntityTypes.COW.create(w,EntitySpawnReason.COMMAND);v.setPos(at);return Carcasses.create(w,v);}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(2);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave saved;var ids=new ArrayList<UUID>();var entities=new ArrayList<Integer>();long[] end={0},saveEnd={0};UUID[] persistent={null},control={null};
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Lava carcass disposal279");ui.setAllowCommands(true);}).create()){
            saved=world.getWorldSave();world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(ModItems.STONE_KNIFE));p.inventoryMenu.broadcastChanges();s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
                for(int x=-10;x<=10;x++)for(int z=-6;z<=8;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);
                for(int x=-5;x<=5;x++)for(int z=1;z<=5;z++)p.level().setBlock(new BlockPos(x,301,z),((x==-5||x==5||z==1||z==5)?Blocks.STONE:Blocks.LAVA).defaultBlockState(),2);
                p.teleportTo(.5,301,-3.5);var animal=cow(p.level(),new Vec3(-2.5,301.2,3));ids.add(animal.getUUID());entities.add(animal.getId());
                for(var type:List.of("tribesman","neanderthal")){var n=Tribes.TYPES.get(type).create(p.level(),EntitySpawnReason.COMMAND);n.configure(UUID.randomUUID(),type.equals("neanderthal")?"neanderthal":"woodland",new BlockPos(2,301,3),type.equals("neanderthal"));n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.IRON_SWORD));n.setPos(type.equals("neanderthal")?2:0,301.2,3);var b=Carcasses.create(p.level(),n);ids.add(b.getUUID());entities.add(b.getId());}
                control[0]=cow(p.level(),new Vec3(7,301,3)).getUUID();
            });c.waitFor(mc->mc.player.getY()>300);aim(c,new Vec3(0,301.5,3));c.waitFor(mc->entities.stream().allMatch(id->mc.level.getEntity(id) instanceof CarcassEntity b&&b.isOnFire()));
            world.getServer().runOnServer(s->{var w=world.getConnection().getServerPlayer().level();end[0]=((CarcassEntity)w.getEntity(ids.getFirst())).expires;check(end[0]-w.getGameTime()>150,"Real lava contact leaves nearly ten seconds to observe burning");});
            c.runOnClient(mc->{for(int id:entities){var body=(CarcassEntity)mc.level.getEntity(id);var state=mc.getEntityRenderDispatcher().getRenderer(body).createRenderState(body,0);check(state.displayFireAnimation,"The actual native carcass render state submits a visible flame");}});c.takeScreenshot("279-animal-tribe-barbarian-burning-in-lava");
            c.waitTicks(80);c.takeScreenshot("279-carcasses-still-burning-before-ten-seconds");
            c.waitFor(mc->entities.stream().noneMatch(id->mc.level.getEntity(id)!=null));c.takeScreenshot("279-ten-second-lava-disposal-complete");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.level().getGameTime()>=end[0]&&p.level().getGameTime()<end[0]+10,"Native removal occurs at the original two-hundred-tick endpoint");check(p.level().getEntity(control[0]) instanceof CarcassEntity,"The nearby dry control still has its normal lifetime");check(p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(-5,301,1,5,305,5)).isEmpty(),"Destroyed loot is not dropped back into the world");
                var b=cow(p.level(),new Vec3(-2.5,301.2,3));persistent[0]=b.getUUID();
            });c.waitTicks(5);
            world.getServer().runOnServer(s->{var w=world.getConnection().getServerPlayer().level();var b=(CarcassEntity)w.getEntity(persistent[0]);saveEnd[0]=b.expires;check(saveEnd[0]<w.getGameTime()+200,"A new actual lava contact has started before saving");});c.takeScreenshot("279-second-burning-carcass-before-save");
        }
        try(var world=saved.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var w=world.getConnection().getServerPlayer().level();var b=(CarcassEntity)w.getEntity(persistent[0]);check(b!=null&&b.expires==saveEnd[0]&&b.isOnFire(),"Actual disk reopen preserves the first lava deadline and native fire");});
            c.waitFor(mc->mc.level.entitiesForRendering().iterator().hasNext());c.waitTicks(4);c.takeScreenshot("279-burning-carcass-after-disk-reopen");
            world.getServer().waitFor(s->world.getConnection().getServerPlayer().level().getEntity(persistent[0])==null);c.waitTicks(4);c.takeScreenshot("279-saved-carcass-burns-away-without-refilling-time");
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris actually renders this run with its shader pack");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        }
        PrimitiveSurvival.LOGGER.info("LAVA279_CLIENT_OK realFluidContact=true nativeFlames=true animalTribeBarbarian=true twoHundredTicks=true noLootDrop=true dryControl=true diskReopen=true");
    }
}
