package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.world.Geology;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

public final class Halite2850ClientTest implements FabricClientGameTest {
    static final BlockPos AT=new BlockPos(0,221,3);
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static int powder(ServerPlayer p){int count=p.getInventory().countItem(Minerals.HALITE);var bag=MaterialPouch.get(p);for(int i=0;i<bag.getContainerSize();i++)if(bag.getItem(i).is(Minerals.HALITE))count+=bag.getItem(i).getCount();return count;}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;var retained=new AtomicInteger();var counts=new ArrayList<Integer>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Halite powder without matrix2850");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);dev.primitivesurvival.appearance.PlayerAppearance.accept(p,dev.primitivesurvival.appearance.AppearanceProfile.DEFAULT);for(int x=-7;x<=7;x++)for(int z=-7;z<=12;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,.5);});world.getConnection().waitForChunksRender();
            var tools=List.of(ModItems.STONE_HAMMER,ModItems.IRON_HAMMER,Items.STONE_PICKAXE,Items.IRON_PICKAXE,Items.IRON_PICKAXE,Items.IRON_PICKAXE);
            for(int index=0;index<tools.size();index++){int i=index;var item=tools.get(i);server.accept(p->{p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.removeAllEffects();p.teleportTo(.5,221,.5);p.level().getEntitiesOfClass(ItemEntity.class,new AABB(AT).inflate(5)).forEach(ItemEntity::discard);var tool=new ItemStack(item);if(item==ModItems.STONE_HAMMER){tool.set(net.minecraft.core.component.DataComponents.MAX_DAMAGE,192);tool.set(ModComponents.STONE_MATERIAL,"granite");}if(i>=4)tool.enchant(p.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(i==4?Enchantments.SILK_TOUCH:Enchantments.FORTUNE),i==4?1:3);p.setItemInHand(InteractionHand.MAIN_HAND,tool);p.level().setBlock(AT,Geology.ORES.get("halite_ore").defaultBlockState(),3);p.inventoryMenu.broadcastChanges();});c.waitTicks(5);Revision2838ClientTest.aim(c,Vec3.atCenterOf(AT));c.getInput().holdMouse(1);try{c.waitFor(mc->mc.level.getBlockState(AT).isAir());}finally{c.getInput().releaseMouse(1);}c.waitTicks(2);
                server.accept(p->{var drops=p.level().getEntitiesOfClass(ItemEntity.class,new AABB(AT).inflate(5));check(drops.size()==1&&drops.getFirst().getItem().is(Minerals.HALITE),"Actual held mining drops powder alone; no host pebble");int count=drops.getFirst().getItem().getCount();check(count>=4&&count<=9&&p.getMainHandItem().getDamageValue()==1,"Requested quantity and one native tool wear: case="+i+" count="+count+" damage="+p.getMainHandItem().getDamageValue()+" stack="+p.getMainHandItem());counts.add(count);retained.set(count);dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("HALITE2850_MINE case={} count={} wear=1 onlyPowder=true",i,count);});c.takeScreenshot("2850-halite-powder-only-case-"+i);server.accept(p->p.teleportTo(.5,221,3.5));c.waitTicks(18);server.accept(p->check(powder(p)==retained.get(),"Exactly the dropped powder is collected"));
            }save=world.getWorldSave();
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();c.waitTicks(5);world.getServer().runOnServer(s->check(powder(world.getConnection().getServerPlayer())==retained.get(),"Actual disk reopen retains the exact harvested powder quantity"));c.getInput().pressKey(o->o.keyInventory);c.waitTicks(4);c.takeScreenshot("2850-halite-powder-after-real-disk-reopen");c.runOnClient(mc->mc.player.closeContainer());}
        if(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual Iris shader active");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        Revision2850Proof.write();dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("HALITE2850_CLIENT_OK actualHeldMining=6 counts={} noMatrix=true wearPreserved=true collected=true realDiskReopen=true",counts);
    }
}
