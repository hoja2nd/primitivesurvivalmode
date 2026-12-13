package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.world.Geology;
import java.util.concurrent.atomic.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

/** Native held mouse mining, prediction, network book smelting and an actual world reopen. */
public final class MiningRevisionClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static void quiet(net.minecraft.client.Minecraft mc){mc.gui.hud.setOverlayMessage(Component.empty(),false);}
    private static boolean message(net.minecraft.client.Minecraft mc){try{var f=net.minecraft.client.gui.Hud.class.getDeclaredField("overlayMessageString");f.setAccessible(true);var text=(Component)f.get(mc.gui.hud);return text!=null&&!text.getString().isEmpty();}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});TestWorldSave save;
        var target=new BlockPos(0,222,0);var hearth=new BlockPos(3,221,0);
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Mining 0.10.6");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var w=p.level();
                for(int x=-5;x<=6;x++)for(int z=-3;z<=8;z++){w.setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),3);for(int y=221;y<=225;y++)w.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
                p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,221,3.5);p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(ModItems.STONE_HAMMER));p.inventoryMenu.broadcastChanges();
            });c.waitTicks(12);
            for(String rock:new String[]{"granite","quartzite","basalt","hornfels"}){
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.level().setBlock(target,Geology.ROCKS.get(rock).defaultBlockState(),3);});c.waitTicks(4);c.getInput().lookAt(target);c.waitTicks(3);c.runOnClient(MiningRevisionClientTest::quiet);
                c.runOnClient(mc->check(mc.hitResult instanceof BlockHitResult hit&&hit.getBlockPos().equals(target),"Actual cursor targets "+rock));
                c.getInput().holdMouse(1);var swung=new AtomicBoolean();
                for(int tick=0;tick<40;tick++){c.waitTicks(1);c.runOnClient(mc->{swung.compareAndSet(false,mc.player.isSwinging());check(mc.gameMode.getDestroyStage()==-1&&!message(mc),"Held forbidden mining has no cracks or restriction message");});}
                c.getInput().releaseMouse(1);c.waitTicks(2);check(swung.get(),"Native swing continues on "+rock);
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(p.level().getBlockState(target).is(Geology.ROCKS.get(rock))&&p.getMainHandItem().getDamageValue()==0,"No forbidden block break or wear");});
                c.takeScreenshot("stone-hammer-no-cracks-"+rock);
            }
            for(Item tool:new Item[]{ModItems.IRON_HAMMER,Items.IRON_PICKAXE})for(Block block:new Block[]{Blocks.STONE,Geology.ROCKS.get("obsidian"),Blocks.GOLD_ORE,Blocks.COPPER_ORE}){
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(tool));p.level().setBlock(target,block.defaultBlockState(),3);p.inventoryMenu.broadcastChanges();});
                c.waitTicks(5);c.getInput().lookAt(target);c.waitTicks(2);c.getInput().holdMouse(1);c.waitTicks(120);c.getInput().releaseMouse(1);c.waitTicks(5);
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(p.level().getBlockState(target).isAir(),"Mouse mines "+block+" with "+tool);check(p.getMainHandItem().getDamageValue()==1,"Mouse mining consumes exactly one wear");
                    var drops=p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(target).inflate(2));
                    boolean rock=block==Blocks.STONE||block==Geology.ROCKS.get("obsidian");
                    Item expected=block==Geology.ROCKS.get("obsidian")?(tool==ModItems.IRON_HAMMER?ModItems.OBSIDIAN_PEBBLE:block.asItem()):block==Blocks.STONE?(tool==ModItems.IRON_HAMMER?ModItems.STONE_PEBBLE:Items.STONE):block==Blocks.GOLD_ORE?Items.GOLD_NUGGET:Items.COPPER_NUGGET;
                    check(have(p,drops,expected)>0,"Actual dropped material "+expected);
                    if(!rock){Item pebble=block==Blocks.GOLD_ORE?ModItems.QUARTZITE_PEBBLE:ModItems.BASALT_PEBBLE;check(have(p,drops,pebble)==(tool==ModItems.IRON_HAMMER?1:0),"Only hammer yields one correct ore-host pebble");}
                    drops.forEach(net.minecraft.world.entity.item.ItemEntity::discard);
                });
            }
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.level().setBlock(hearth,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);var be=(FacilityBlockEntity)p.level().getBlockEntity(hearth);be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,4));});
            for(boolean copper:new boolean[]{false,true}){
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.getInventory().setItem(1,new ItemStack(copper?Items.COPPER_NUGGET:Items.GOLD_NUGGET,9));p.inventoryMenu.broadcastChanges();p.level().getBlockState(hearth).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(hearth),Direction.UP,hearth,false));});
                c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen s&&InventoryRecipeBook.get(s).hasCatalog());
                c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select("primitive_survival:"+(copper?"copper":"gold")+"_ingot"));c.waitTicks(10);c.takeScreenshot("nine-"+(copper?"copper":"gold")+"-nuggets-book-heating");
                c.waitTicks(245);world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var be=(FacilityBlockEntity)p.level().getBlockEntity(hearth);check(be.getItem(9).is(copper?Items.COPPER_INGOT:Items.GOLD_INGOT)&&be.getItem(9).getCount()==1,"Network recipe book heated nine nuggets into one ingot");});
                c.takeScreenshot("heated-"+(copper?"copper":"gold")+"-ingot");
                c.runOnClient(mc->{var screen=(FacilityScreen)mc.gui.screen();var slot=screen.getMenu().getSlot(9);var b=(dev.primitivesurvival.client.mixin.ContainerScreenAccessor)(Object)screen;var event=new net.minecraft.client.input.MouseButtonEvent(b.primitive$getLeft()+slot.x+8,b.primitive$getTop()+slot.y+8,new net.minecraft.client.input.MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});
                world.getServer().waitFor(server->world.getConnection().getServerPlayer().getInventory().contains(stack->stack.is(copper?Items.COPPER_INGOT:Items.GOLD_INGOT)));
                c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);
            }
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var hammer=new ItemStack(ModItems.IRON_HAMMER);hammer.setDamageValue(127);p.getInventory().setItem(2,hammer);p.inventoryMenu.broadcastChanges();});
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual shader active during mining and new recipes");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(p.getInventory().getItem(2).is(ModItems.IRON_HAMMER)&&p.getInventory().getItem(2).getDamageValue()==127&&p.getInventory().getItem(2).getMaxDamage()==500,"Native hammer wear/durability survive actual reopen");check(p.getInventory().contains(s->s.is(Items.COPPER_INGOT)),"Smelted ingot survives actual reopen");});}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_MINING_CLIENT_OK forbiddenRocks=4 nativeSwing=true cracks=false restrictionMessages=false mouseRockOreCases=8 nativeWear=true bookGoldCopper=true saveReopen=true graphics={}",FabricLoader.getInstance().isModLoaded("iris"));
    }
    private static int have(net.minecraft.server.level.ServerPlayer p,java.util.List<net.minecraft.world.entity.item.ItemEntity> drops,Item item){return drops.stream().filter(e->e.getItem().is(item)).mapToInt(e->e.getItem().getCount()).sum()+p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
}
