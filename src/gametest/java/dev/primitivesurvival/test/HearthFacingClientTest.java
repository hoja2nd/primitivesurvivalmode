package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.FacilityScreen;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;

/** Eight actual mouse placements, sixteen native baked fronts, menus, heat and real save/reopen. */
public final class HearthFacingClientTest implements FabricClientGameTest {
    private record Placed(BlockPos pos,int station,Direction front) {}
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void aim(ClientGameTestContext c,Vec3 at){
        float[] angles=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());angles[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));angles[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z)));});
        c.getInput().lookAt(angles[0],angles[1]);c.waitTicks(3);
    }
    private static void bakedFront(ClientGameTestContext c,Placed placed,boolean lit){
        c.runOnClient(mc->{
            var state=mc.level.getBlockState(placed.pos());check(state.getValue(BlockStateProperties.HORIZONTAL_FACING)==placed.front()&&state.getValue(BlockStateProperties.LIT)==lit,"Actual synchronized client direction/fire");
            var parts=new ArrayList<BlockStateModelPart>();mc.getModelManager().getBlockStateModelSet().get(state).collectParts(net.minecraft.util.RandomSource.create(1),parts);
            String expected="block/"+Facilities.STATIONS[placed.station()]+"_front"+(lit?"_on":"");int fronts=0;
            for(var direction:Direction.values())for(var part:parts)for(var quad:part.getQuads(direction)){
                if(quad.materialInfo().sprite().contents().name().getPath().equals(expected)){
                    fronts++;check(direction==placed.front()&&quad.direction()==placed.front(),"The actual baked front texture faces the placer, not just the state property");
                }
            }check(fronts==1,"Exactly one front face uses the existing artwork: "+expected);
        });
    }
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;var placed=new ArrayList<Placed>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Hearth placement facing");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,301,-3);for(int x=-8;x<=24;x++)for(int z=-8;z<=36;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.getInventory().clearContent();});
            for(int station:new int[]{Facilities.SMALL,Facilities.LARGE}){
                int row=0;for(var front:List.of(Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST)){
                    var at=new BlockPos((station-Facilities.SMALL)*12,301,row++*9);var item=new Placed(at,station,front);placed.add(item);
                    server.accept(p->{p.teleportTo(at.getX()+.5+front.getStepX()*2.8,301,at.getZ()+.5+front.getStepZ()*2.8);p.getInventory().setItem(0,new ItemStack(Facilities.BLOCKS[station]));p.inventoryMenu.broadcastChanges();});
                    c.waitTicks(5);aim(c,Vec3.atBottomCenterOf(at).add(0,.001,0));
                    c.runOnClient(mc->check(mc.hitResult instanceof BlockHitResult hit&&hit.getBlockPos().equals(at.below())&&hit.getDirection()==Direction.UP,"Native crosshair targets the top of the intended support"));
                    c.getInput().pressMouse(3);world.getServer().waitFor(s->world.getConnection().getServerPlayer().level().getBlockState(at).is(Facilities.BLOCKS[station]));c.waitTicks(3);
                    server.accept(p->check(p.level().getBlockState(at).getValue(BlockStateProperties.HORIZONTAL_FACING)==front&&p.getMainHandItem().isEmpty(),"Real survival placement consumes one hearth and faces player"));
                    bakedFront(c,item,false);aim(c,Vec3.atCenterOf(at));c.takeScreenshot(Facilities.STATIONS[station]+"-"+front.getName()+"-unlit-front");
                    c.getInput().pressMouse(3);c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen screen&&screen.getMenu().station()==station);c.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);c.waitTicks(3);
                    server.accept(p->{var be=(FacilityBlockEntity)p.level().getBlockEntity(at);be.setItem(4,new ItemStack(Items.PAPER,2));be.setItem(9,new ItemStack(Items.GOLD_NUGGET,3));be.burn=5000;be.totalBurn=5000;be.setChanged();});c.waitTicks(4);
                    bakedFront(c,item,true);c.takeScreenshot(Facilities.STATIONS[station]+"-"+front.getName()+"-lit-front");
                }
            }
            if(Boolean.getBoolean("primitive.graphicsEnhanced"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual shader is active during the orientation screenshots");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        }
        try(var world=save.open()){
            c.waitTicks(8);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(var item:placed){
                var state=p.level().getBlockState(item.pos());var be=(FacilityBlockEntity)p.level().getBlockEntity(item.pos());
                check(state.getValue(BlockStateProperties.HORIZONTAL_FACING)==item.front()&&state.getValue(BlockStateProperties.LIT)&&be.burn>0,"Direction and real heat persist after actual reopen");
                check(be.getItem(4).is(Items.PAPER)&&be.getItem(4).getCount()==2&&be.getItem(9).is(Items.GOLD_NUGGET)&&be.getItem(9).getCount()==3,"Both inventories survive actual reopen");be.burn=0;be.setChanged();
            }});c.waitTicks(4);for(var item:placed)bakedFront(c,item,false);c.takeScreenshot("saved-hearth-facing-after-fire-extinguishes");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_HEARTH_FACING_CLIENT_OK actualMousePlacements=8 nativeBakedFronts=16 realMenus=8 ignitionAndExtinguish=true actualReopen=true inventoriesPreserved=true shader={}",Boolean.getBoolean("primitive.graphicsEnhanced"));
    }
}
