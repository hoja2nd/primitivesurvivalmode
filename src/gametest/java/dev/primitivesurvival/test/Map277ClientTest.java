package dev.primitivesurvival.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.map.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.*;
import net.minecraft.util.FormattedCharSequence;

/** Actual native map input, tooltip extraction, completed HUD submissions and disk reopen. */
public final class Map277ClientTest implements FabricClientGameTest {
    public static volatile boolean tracking;
    public static volatile List<String> tooltip=List.of();
    public static volatile List<MapMarkers.Placement> mini=List.of();
    public static volatile int miniWidth,miniDraws;
    public static void tooltip(List<? extends FormattedCharSequence> lines){
        if(!tracking||!(Minecraft.getInstance().gui.screen() instanceof WorldMapScreen))return;
        tooltip=lines.stream().map(line->{var text=new StringBuilder();line.accept((i,style,codepoint)->{text.appendCodePoint(codepoint);return true;});return text.toString();}).toList();
    }
    public static void drawn(int x,int y,int w,int h,double cx,double cz,double scale,int size){
        if(tracking&&size==12&&Minecraft.getInstance().gui.screen()==null){mini=MapMarkers.layout(x,y,w,h,cx,cz,scale,size);miniWidth=w;miniDraws++;}
    }
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static MouseButtonEvent mouse(double x,double y,int button){return new MouseButtonEvent(x,y,new MouseButtonInfo(button,0));}
    private static void click(WorldMapScreen s,double x,double y){var e=mouse(x,y,InputConstants.MOUSE_BUTTON_LEFT);s.mouseClicked(e,false);s.mouseReleased(e);}
    private static void cursor(ClientGameTestContext c,double x,double y){double[] scale={0};c.runOnClient(mc->scale[0]=mc.getWindow().getGuiScale());c.getInput().setCursorPos(x*scale[0],y*scale[0]);c.waitTicks(4);}
    @Override public void runTest(ClientGameTestContext c){
        tracking=true;TestWorldSave saved;var expected=new AtomicReference<List<MapMarkers.Marker>>();double[] first={0,0};
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Single-use map palette and minimap277");ui.setAllowCommands(true);}).create()){
            saved=world.getWorldSave();world.getConnection().waitForChunksRender();c.waitFor(mc->WorldMaps.ready());c.waitTicks(12);
            c.getInput().pressKey(InputConstants.KEY_M);c.waitFor(mc->mc.gui.screen() instanceof WorldMapScreen);
            c.runOnClient(mc->{var s=(WorldMapScreen)mc.gui.screen();check(MapMarkers.Icon.palette().equals(List.of(MapMarkers.Icon.HOME,MapMarkers.Icon.DANGER,MapMarkers.Icon.TREASURE,MapMarkers.Icon.CAVE,MapMarkers.Icon.CAMP,MapMarkers.Icon.CHECK)),"Only home/danger/treasure/cave/camp/green check remain selectable");
                for(int i=0;i<6;i++){var icon=MapMarkers.Icon.palette().get(i);click(s,22,s.mapY()+i*22+10);check(s.selected()==icon,"Each actual left-hand palette choice selects the matching icon");double x=s.mapX()+s.mapWidth()/2.0+(i%3-1)*40,y=s.mapY()+s.mapHeight()/2.0+(i<3?-30:30);click(s,x,y);check(s.selected()==null&&MapMarkers.all().size()==i+1,"One successful placement immediately disables placement");click(s,x+8,y);check(MapMarkers.all().size()==i+1,"A second click without a new palette selection never adds a marker");if(i==0){first[0]=x;first[1]=y;}}
                click(s,22,s.mapY()+5*22+10);var start=mouse(s.mapX()+60,s.mapY()+60,1);s.mouseClicked(start,false);s.mouseDragged(mouse(start.x()+20,start.y(),1),20,0);s.mouseReleased(mouse(start.x()+20,start.y(),1));check(s.selected()==MapMarkers.Icon.CHECK&&MapMarkers.all().size()==6,"A map drag does not place or consume the selected check");s.mouseClicked(mouse(start.x()+20,start.y(),1),false);s.mouseDragged(mouse(start.x(),start.y(),1),-20,0);s.mouseReleased(mouse(start.x(),start.y(),1));click(s,22,s.mapY()+5*22+10);check(s.selected()==null,"Clicking a selected palette icon still cancels it");
                MapMarkers.add(MapMarkers.Icon.WATER,2000,2000);expected.set(MapMarkers.all());check(expected.get().size()==7,"An older saved water annotation remains intact without reintroducing its palette choice");
            });
            cursor(c,22,28+5*22+10);c.waitFor(mc->tooltip.size()==1&&tooltip.getFirst().equals(MapMarkers.Icon.CHECK.label().getString()));c.takeScreenshot("277-six-icons-check-name-only-tooltip");
            cursor(c,first[0],first[1]);c.waitFor(mc->tooltip.size()==3);c.runOnClient(mc->check(tooltip.getLast().equals(net.minecraft.network.chat.Component.translatable("primitive.map.marker.remove").getString()),"Placed marker name, coordinates and removal help stay intact"));c.takeScreenshot("277-placed-marker-keeps-three-tooltip-lines");
            c.getInput().pressKey(InputConstants.KEY_M);c.waitFor(mc->mc.gui.screen()==null);c.waitFor(mc->mini.size()==6);c.runOnClient(mc->{check(miniDraws>0&&mini.stream().map(p->p.marker().icon()).collect(java.util.stream.Collectors.toSet()).equals(new HashSet<>(MapMarkers.Icon.palette())),"The actual native HUD submits all six nearby saved icons, including green check");check(mini.stream().allMatch(p->p.size()==12),"Minimap symbols use a compact twelve-pixel size");});c.takeScreenshot("277-minimap-all-six-saved-icons");
            c.getInput().resizeWindow(1280,900);c.waitTicks(8);c.waitFor(mc->miniWidth==96&&mini.size()==6);c.takeScreenshot("277-minimap-icons-at-larger-window");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();first[0]=p.getX();first[1]=p.getZ();p.teleportTo(p.getX()+200,p.getY(),p.getZ());});c.waitTicks(8);c.waitFor(mc->mini.isEmpty());c.takeScreenshot("277-far-markers-do-not-clamp-onto-minimap-edge");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.teleportTo(first[0],p.getY(),first[1]);});c.waitTicks(8);c.waitFor(mc->mini.size()==6);
        }
        try(var world=saved.open()){
            world.getConnection().waitForChunksRender();c.waitFor(mc->WorldMaps.ready());c.waitFor(mc->mini.size()==6);c.runOnClient(mc->check(MapMarkers.all().equals(expected.get())&&MapMarkers.Icon.palette().size()==6,"Actual disk reopen preserves all saved markers, old types and the six-choice palette"));c.takeScreenshot("277-saved-markers-on-minimap-after-reopen");
            c.getInput().pressKey(InputConstants.KEY_M);c.waitFor(mc->mc.gui.screen() instanceof WorldMapScreen);c.runOnClient(mc->{var s=(WorldMapScreen)mc.gui.screen();check(s.selected()==null,"Opening the map never restores a consumed placement tool");var marker=MapMarkers.all().getFirst();double x=s.mapX()+s.mapWidth()/2.0+(marker.x()-s.centerX())/s.scale(),y=s.mapY()+s.mapHeight()/2.0+(marker.z()-s.centerZ())/s.scale();s.mouseClicked(mouse(x,y,3),false);check(MapMarkers.all().size()==6,"The original placed-marker removal action still works");});c.getInput().pressKey(InputConstants.KEY_M);c.waitFor(mc->mc.gui.screen()==null);c.waitFor(mc->mini.size()==5);c.takeScreenshot("277-removed-full-map-marker-disappears-on-minimap");
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris actually renders the final map run with its shader pack");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        }
        tracking=false;PrimitiveSurvival.LOGGER.info("MAP277_CLIENT_OK palette6=true singleUse=true paletteTooltipNameOnly=true placedTooltipUnchanged=true actualMinimapDraw6=true resized96=true outsideViewClipped=true oldAnnotationsPreserved=true diskReopen=true deleteSync=true");
    }
}
