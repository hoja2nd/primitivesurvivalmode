package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
public final class PropertyVisitClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){
        var id=UUID.randomUUID();var stock=new BlockPos(0,301,3);var residents=new ArrayList<TribeNpc>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Each opening one warning, theft only hostility");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{for(int x=-12;x<=12;x++)for(int z=-12;z<=12;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);p.level().setBlock(stock,Blocks.CHEST.defaultBlockState(),3);((Container)p.level().getBlockEntity(stock)).setItem(0,new ItemStack(Items.LEATHER,6));CampLedger.get(p.level()).generated(id,p.level(),stock,"woodland",new CampSites(6,20,1,Map.of("stock",List.of(stock)),Map.of(),CampSites.Raid.EMPTY));for(int i=0;i<3;i++){var n=Tribes.TYPES.get("tribesman").create(p.level(),EntitySpawnReason.COMMAND);n.configure(id,"woodland",stock,false);n.setPos(4+i*2,301,5);n.setNoAi(i>0);n.nextWork=Long.MAX_VALUE;n.nextActivity=Long.MAX_VALUE;p.level().addFreshEntity(n);residents.add(n);}p.setGameMode(GameType.SURVIVAL);p.setHealth(20);p.getFoodData().setFoodLevel(17);p.getInventory().clearContent();});
            for(int visit=0;visit<4;visit++){
                int index=visit;server.accept(p->{p.teleportTo(.5,301,1);residents.getFirst().setPos(5,301,4);residents.getFirst().nextWork=Long.MAX_VALUE;residents.getFirst().nextActivity=Long.MAX_VALUE;});c.waitTicks(4);float[] look=new float[2];c.runOnClient(mc->{var d=Vec3.atCenterOf(stock).subtract(mc.player.getEyePosition());look[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));look[1]=(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance()));});c.getInput().lookAt(look[0],look[1]);c.waitTicks(2);c.getInput().pressMouse(3);c.waitFor(mc->mc.gui.screen() instanceof AbstractContainerScreen<?>);c.waitTicks(3);server.accept(p->check(residents.getFirst().getMoveControl().getSpeedModifier()>=1.4,"Warning approaches using the faster path speed"));boolean[] hit={false};for(int i=0;i<60;i++){c.waitTicks(2);server.accept(p->hit[0]=p.getHealth()==19-index);if(hit[0])break;}check(hit[0],"Opening "+(visit+1)+" delivers exactly its own real one-damage hit");c.waitTicks(24);server.accept(p->check(p.getHealth()==19-index&&!CampLedger.get(p.level()).hostile(id,p.getUUID())&&residents.stream().allMatch(n->n.getTarget()==null),"Repeated inspection never causes combat or extra hits"));c.takeScreenshot("visit-"+(visit+1)+"-one-warning-no-hostility");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);
            }
            server.accept(p->{residents.forEach(n->n.setNoAi(true));p.teleportTo(.5,301,1);});c.getInput().lookAt(0,25);c.waitTicks(3);c.getInput().pressMouse(3);c.waitFor(mc->mc.gui.screen() instanceof AbstractContainerScreen<?>);c.runOnClient(mc->{var screen=(AbstractContainerScreen<?>)mc.gui.screen();var origin=(ContainerScreenAccessor)screen;var slot=screen.getMenu().getSlot(0);var event=new MouseButtonEvent(origin.primitive$getLeft()+slot.x+8,origin.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(4);server.accept(p->{check(p.containerMenu.getCarried().getCount()==6&&CampLedger.get(p.level()).hostile(id,p.getUUID())&&residents.stream().allMatch(n->n.getTarget()==p),"Actual native chest theft, unlike mere inspection, alerts all residents");p.closeContainer();p.setGameMode(GameType.CREATIVE);});c.takeScreenshot("actual-chest-theft-all-residents-target-thief");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_PROPERTY_VISITS_CLIENT_OK fourOpensFourActualHits=true nearestOnly=true noInspectionHostility=true fastApproach=true actualChestTheftAllDefend=true");
    }
}
