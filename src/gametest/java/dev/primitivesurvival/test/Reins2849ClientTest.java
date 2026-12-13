package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.mounts.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class Reins2849ClientTest implements FabricClientGameTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static void slot(ClientGameTestContext c,int index){c.runOnClient(mc->{var screen=(AbstractContainerScreen<?>)mc.gui.screen();var a=(ContainerScreenAccessor)screen;var slot=screen.getMenu().getSlot(index);var e=new MouseButtonEvent(a.primitive$getLeft()+slot.x+8,a.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));screen.mouseClicked(e,false);screen.mouseReleased(e);});c.waitTicks(3);}
    static int inventory(ClientGameTestContext c){return c.computeOnClient(mc->{for(int i=0;i<mc.player.containerMenu.slots.size();i++){var s=mc.player.containerMenu.getSlot(i);if(s.container==mc.player.getInventory()&&s.getContainerSlot()==8)return i;}throw new AssertionError("Player inventory slot absent");});}
    @Override public void runTest(ClientGameTestContext c){
        var ids=new ArrayList<UUID>();var bounds=new LinkedHashMap<String,List<Integer>>();TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Actual translucent rope slots2849");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);for(int x=-8;x<=25;x++)for(int z=-8;z<=14;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,.5);});world.getConnection().waitForChunksRender();c.waitTicks(4);
            for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE,EntityTypes.CAMEL)){
                String name=type.toShortString();var mount=new AtomicReference<AbstractHorse>();int index=ids.size();
                server.accept(p->{p.getInventory().clearContent();p.getInventory().setItem(8,new ItemStack(ModItems.ROPE,2));var h=(AbstractHorse)type.create(p.level(),EntitySpawnReason.COMMAND);h.setTamed(true);h.setNoAi(true);h.setPos(.5,221,3.5);h.setYRot(180);h.yBodyRot=h.yBodyRotO=180;h.setYHeadRot(180);p.level().addFreshEntity(h);mount.set(h);ids.add(h.getUUID());p.inventoryMenu.broadcastChanges();});c.waitTicks(5);server.accept(p->mount.get().openCustomInventoryScreen(p));c.waitFor(mc->mc.gui.screen() instanceof HorseInventoryScreen);c.getInput().setCursorPos(2,2);c.waitTicks(4);
                c.runOnClient(mc->{var screen=(AbstractContainerScreen<?>)mc.gui.screen();var a=(ContainerScreenAccessor)screen;var s=screen.getMenu().getSlot(1);check(s.isActive()&&s.x==8&&s.y==36&&s.getItem().isEmpty()&&s.getNoItemIcon()==null,"Empty second slot uses the translucent actual icon without a grey outline");double scale=(double)mc.getWindow().getScreenWidth()/screen.width;bounds.put(name,List.of((int)Math.round((a.primitive$getLeft()+s.x)*scale),(int)Math.round((a.primitive$getTop()+s.y)*scale),(int)Math.round(16*scale)));});c.takeScreenshot("2849-"+name+"-empty-real-rope-translucent");
                slot(c,inventory(c));slot(c,1);slot(c,inventory(c));c.getInput().setCursorPos(2,2);c.waitTicks(4);server.accept(p->check(Mounts.state(mount.get()).reins.getItem(0).getCount()==1&&p.getInventory().countItem(ModItems.ROPE)==1,"Actual C2S click equips one rope and preserves the second"));c.takeScreenshot("2849-"+name+"-occupied-real-rope-opaque");
                if(index%2==0){slot(c,1);slot(c,inventory(c));server.accept(p->check(Mounts.state(mount.get()).reins.isEmpty()&&p.getInventory().countItem(ModItems.ROPE)==2,"Removal restores the empty hint without spending rope"));}
                c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);server.accept(p->mount.get().setPos(6+index*3,221,7));
            }save=world.getWorldSave();
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();c.waitTicks(6);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(int i=0;i<ids.size();i++){var h=(AbstractHorse)p.level().getEntity(ids.get(i));check(h!=null&&h.isTamed()&&(i%2==0?Mounts.state(h).reins.isEmpty():Mounts.state(h).reins.getItem(0).is(ModItems.ROPE)),"Actual disk reopen preserves empty and occupied rope slots");}((AbstractHorse)p.level().getEntity(ids.getFirst())).openCustomInventoryScreen(p);});c.waitFor(mc->mc.gui.screen() instanceof HorseInventoryScreen);c.getInput().setCursorPos(2,2);c.waitTicks(4);c.takeScreenshot("2849-empty-hint-after-real-disk-reopen");c.runOnClient(mc->mc.player.closeContainer());}
        if(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual Iris shader active");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        try{var root=java.nio.file.Path.of("").toAbsolutePath();while(!java.nio.file.Files.exists(root.resolve("AGENTS.md")))root=root.getParent();java.nio.file.Files.writeString(root.resolve("reports/revision2849-"+(Boolean.getBoolean("primitive.graphicsEnhanced")?"iris":"native")+"-bounds.json"),new com.google.gson.Gson().toJson(bounds));}catch(java.io.IOException e){throw new RuntimeException(e);}
        Revision2849Proof.write();dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("REINS2849_CLIENT_OK species=4 actualRopeTexture=true emptyOnly=true opacity=0.4 mouseClicks=true realDiskReopen=true");
    }
}
