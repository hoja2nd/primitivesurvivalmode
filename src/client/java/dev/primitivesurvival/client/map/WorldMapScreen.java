package dev.primitivesurvival.client.map;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

public final class WorldMapScreen extends Screen {
    private double centerX,centerZ,scale,pressX,pressY;
    private boolean pressed,dragged;
    private MapMarkers.Icon selected;
    public WorldMapScreen(){super(Component.translatable("primitive.map.title"));}
    public int mapX(){return 38;}public int mapY(){return 28;}
    public int mapWidth(){return width-mapX()-12;}public int mapHeight(){return height-74;}
    private double midX(){return mapX()+mapWidth()/2.0;}private double midY(){return mapY()+mapHeight()/2.0;}
    private boolean inside(double x,double y){return x>=mapX()&&x<mapX()+mapWidth()&&y>=mapY()&&y<mapY()+mapHeight();}
    private int paletteStep(){return Math.min(22,mapHeight()/MapMarkers.Icon.palette().size());}
    @Override protected void init(){
        if(scale==0){var map=WorldMaps.projection();scale=map==null?1:Math.max(map.width()/(double)mapWidth(),map.height()/(double)mapHeight());center();}
        addRenderableWidget(Button.builder(Component.translatable("primitive.map.center"),b->center()).bounds(width/2-106,height-24,100,20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),b->onClose()).bounds(width/2+6,height-24,100,20).build());
    }
    private void center(){if(minecraft.player!=null){centerX=minecraft.player.getX();centerZ=minecraft.player.getZ();}}
    public double scale(){return scale;}public double centerX(){return centerX;}public double centerZ(){return centerZ;}
    public MapMarkers.Icon selected(){return selected;}
    public double worldX(double x){double result=centerX+(x-midX())*scale;var map=WorldMaps.projection();return map==null?result:map.foldX(result);}
    public double worldZ(double y){return centerZ+(y-midY())*scale;}
    private double pixelX(MapMarkers.Marker marker){var map=WorldMaps.projection();return midX()+(map==null?marker.x()-centerX:map.shortestDeltaX(centerX,marker.x()))/scale;}
    private double pixelY(MapMarkers.Marker marker){return midY()+(marker.z()-centerZ)/scale;}
    private MapMarkers.Marker hovered(double x,double y){
        if(!inside(x,y))return null;MapMarkers.Marker result=null;double best=81;
        for(var m:MapMarkers.all()){double d=Math.pow(pixelX(m)-x,2)+Math.pow(pixelY(m)-y,2);if(d<best){best=d;result=m;}}return result;
    }
    private static void icon(GuiGraphicsExtractor g,MapMarkers.Icon icon,int x,int y){g.blit(RenderPipelines.GUI_TEXTURED,icon.texture(),x,y,0,0,16,16,16,16);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xFF171B20);g.centeredText(font,WorldMaps.title(),width/2,8,0xFFF0E8D3);
        WorldMaps.drawFull(g,mapX(),mapY(),mapWidth(),mapHeight(),centerX,centerZ,scale);
        g.enableScissor(mapX(),mapY(),mapX()+mapWidth(),mapY()+mapHeight());
        if(selected!=null&&inside(mx,my)&&!dragged)icon(g,selected,mx-8,my-8);
        g.disableScissor();
        for(int i=0;i<MapMarkers.Icon.palette().size();i++){
            var type=MapMarkers.Icon.palette().get(i);
            int y=mapY()+i*paletteStep();boolean hover=mx>=12&&mx<34&&my>=y&&my<y+paletteStep();
            g.fill(11,y,35,y+paletteStep()-1,selected==type?0xFFFFE06A:hover?0xFFB3BEC9:0xFF56606A);
            g.fill(12,y+1,34,y+paletteStep()-2,selected==type?0xFF594926:0xFF252B32);icon(g,type,15,y+(paletteStep()-16)/2);
            if(hover)g.setTooltipForNextFrame(font,type.label(),mx,my);
        }
        String coordinates=WorldMaps.location(worldX(mx),worldZ(my));int coordX=width-12-font.width(coordinates);
        g.text(font,font.plainSubstrByWidth(Component.translatable("primitive.map.markers_help").getString(),Math.max(0,coordX-24)),12,height-40,0xFFDDDDDD,false);
        g.text(font,coordinates,coordX,height-40,0xFFFFE06A,false);
        var hover=hovered(mx,my);if(hover!=null&&!pressed)g.setTooltipForNextFrame(font,List.of(hover.icon().label().getVisualOrderText(),Component.literal(WorldMaps.location(hover.x(),hover.z())).getVisualOrderText(),Component.translatable("primitive.map.marker.remove").getVisualOrderText()),mx,my);
        if(MapMarkers.all().size()>=MapMarkers.LIMIT&&selected!=null&&inside(mx,my))g.setTooltipForNextFrame(font,Component.translatable("primitive.map.marker.limit",MapMarkers.LIMIT),mx,my);
        super.extractRenderState(g,mx,my,delta);
    }
    @Override public boolean keyPressed(KeyEvent event){if(WorldMaps.OPEN.matches(event)||minecraft.options.keyInventory.matches(event)){onClose();return true;}return super.keyPressed(event);}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(!inside(x,y))return super.mouseScrolled(x,y,horizontal,vertical);
        double old=scale;scale=Math.clamp(scale*Math.pow(1.4,-vertical),.5,256);centerX+=(x-midX())*(old-scale);centerZ+=(y-midY())*(old-scale);clamp();return true;
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        if(super.mouseClicked(event,twice))return true;
        if(event.button()==InputConstants.MOUSE_BUTTON_LEFT&&event.x()>=11&&event.x()<35){
            int index=(int)((event.y()-mapY())/paletteStep());if(event.y()>=mapY()&&index>=0&&index<MapMarkers.Icon.palette().size()){var icon=MapMarkers.Icon.palette().get(index);selected=selected==icon?null:icon;pressed=false;return true;}
        }
        if(!inside(event.x(),event.y()))return false;
        if(event.button()==InputConstants.MOUSE_BUTTON_RIGHT){var marker=hovered(event.x(),event.y());if(marker!=null)MapMarkers.remove(marker);return true;}
        if(event.button()==InputConstants.MOUSE_BUTTON_LEFT){pressed=true;dragged=false;pressX=event.x();pressY=event.y();return true;}return false;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){
        if(event.button()==InputConstants.MOUSE_BUTTON_LEFT&&pressed){
            if(!dragged&&Math.hypot(event.x()-pressX,event.y()-pressY)>3){dragged=true;dx=event.x()-pressX;dy=event.y()-pressY;}
            if(dragged){centerX-=dx*scale;centerZ-=dy*scale;clamp();}return true;
        }return super.mouseDragged(event,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event){
        if(event.button()==InputConstants.MOUSE_BUTTON_LEFT&&pressed){
            if(!dragged&&selected!=null&&inside(event.x(),event.y())&&MapMarkers.add(selected,worldX(event.x()),worldZ(event.y())))selected=null;
            pressed=false;dragged=false;return true;
        }return super.mouseReleased(event);
    }
    private void clamp(){var map=WorldMaps.projection();if(map!=null){centerX=map.foldX(centerX);centerZ=Math.clamp(centerZ,-map.height()/2.0,map.height()/2.0);}}
    @Override public void onClose(){WorldMaps.save();super.onClose();}
    @Override public boolean isPauseScreen(){return false;}
}
