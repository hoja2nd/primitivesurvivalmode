package dev.primitivesurvival.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import dev.primitivesurvival.painting.*;
import java.util.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Edits a single server-authorized face. Bresenham fills gaps between sampled mouse positions. */
public final class PaintingScreen extends Screen {
    public final PaintingClient.Key key;
    private List<Integer> pixels;private final Set<Integer> pending=new LinkedHashSet<>();
    private int selected=-1,last=-1,ticks,page;private boolean pressed;
    public PaintingScreen(PaintingClient.Key key,PaintedChunk.Face face){super(Component.translatable("primitive.paint.title"));this.key=key;pixels=new ArrayList<>(face.pixels());}
    private int cell(){return Math.max(4,Math.min(14,(height-112)/16));}private int size(){return cell()*16;}private int x(){return (width-size())/2;}private int y(){return 34;}
    private int at(double mx,double my){return mx>=x()&&mx<x()+size()&&my>=y()&&my<y()+size()?(int)((my-y())/cell())*16+(int)((mx-x())/cell()):-1;}
    public void update(PaintingClient.Key k,PaintedChunk.Face face){if(key.equals(k))pixels=new ArrayList<>(face.pixels());}
    private void dot(int n){
        if(n<0||pixels.get(n)==selected||pending.contains(n))return;
        if(selected>=0&&PaintingClient.PALETTE.getOrDefault(selected,0)<=pending.size())return;
        // Display only server-accepted paint: exhausted or stale supplies never flash a rejected pixel.
        pending.add(n);
    }
    private void line(int from,int to){if(to<0){last=-1;return;}if(from<0){dot(to);last=to;return;}int x0=from%16,y0=from/16,x1=to%16,y1=to/16,dx=Math.abs(x1-x0),sx=x0<x1?1:-1,dy=-Math.abs(y1-y0),sy=y0<y1?1:-1,err=dx+dy;while(true){dot(y0*16+x0);if(x0==x1&&y0==y1)break;int e=2*err;if(e>=dy){err+=dy;x0+=sx;}if(e<=dx){err+=dx;y0+=sy;}}last=to;}
    private void flush(){if(pending.isEmpty())return;var j=new JsonObject();j.addProperty("colour",selected);var a=new JsonArray();pending.forEach(a::add);j.add("stroke",a);PaintingClient.request(j);pending.clear();}
    @Override public void tick(){if(minecraft.player==null||minecraft.level==null||!minecraft.level.getBlockState(key.pos()).is(Painting.SURFACES)||!Painting.dryFace(minecraft.level,key.pos(),key.face())||minecraft.player.distanceToSqr(Vec3.atCenterOf(key.pos()))>64){pending.clear();onClose();return;}if(++ticks%2==0)flush();}
    @Override public boolean isPauseScreen(){return false;}
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){if(minecraft.options.keyInventory.matches(event)){onClose();return true;}return super.keyPressed(event);}
    @Override public void onClose(){flush();var j=new JsonObject();j.addProperty("close",true);PaintingClient.request(j);super.onClose();}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){if(e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)return super.mouseClicked(e,twice);int n=at(e.x(),e.y());if(n>=0){pressed=true;line(-1,n);return true;}int top=y()+size()+10;int cols=columns(),index=(int)((e.x()-x())/20)+(int)((e.y()-top)/20)*cols;if(e.x()>=x()&&e.x()<x()+cols*20&&e.y()>=top&&e.y()<top+40&&index>=0&&index<palette().size()){flush();selected=palette().get(index);return true;}return super.mouseClicked(e,twice);}
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){flush();int pages=Math.max(1,(PaintingClient.PALETTE.size()+capacity()-1)/capacity());page=Math.floorMod(page+(vertical>0?-1:1),pages);return true;}
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){if(e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&pressed){line(last,at(e.x(),e.y()));return true;}return super.mouseDragged(e,dx,dy);}
    @Override public boolean mouseReleased(MouseButtonEvent e){if(e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT){pressed=false;last=-1;flush();return true;}return super.mouseReleased(e);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xdd17191c);g.centeredText(font,title,width/2,12,0xffeee5d2);g.fill(x()-2,y()-2,x()+size()+2,y()+size()+2,0xffa18e72);
        var sprite=minecraft.getModelManager().getBlockStateModelSet().getParticleMaterial(minecraft.level.getBlockState(key.pos())).sprite();g.blitSprite(RenderPipelines.GUI_TEXTURED,sprite,x(),y(),size(),size());
        for(int n=0;n<256;n++){int px=x()+n%16*cell(),py=y()+n/16*cell();if(pixels.get(n)>=0)g.fill(px,py,px+cell(),py+cell(),0xff000000|pixels.get(n));}
        int n=at(mx,my);if(n>=0){int px=x()+n%16*cell(),py=y()+n/16*cell();g.fill(px,py,px+cell(),py+1,0xffffffff);g.fill(px,py,px+1,py+cell(),0xffffffff);}
        int top=y()+size()+10,index=0;for(int colour:palette()){int px=x()+20*(index%columns()),py=top+20*(index/columns());index++;g.fill(px-1,py-1,px+17,py+17,selected==colour?0xffffffff:0xff555555);g.fill(px,py,px+16,py+16,colour<0?0xff777777:0xff000000|colour);if(colour<0)eraser(g,px+2,py+3);if(mx>=px&&mx<px+16&&my>=py&&my<py+16)g.setTooltipForNextFrame(font,Component.translatable(colour<0?"primitive.paint.erase":"primitive.paint.remaining",PaintingClient.PALETTE.getOrDefault(colour,0)),mx,my);}
        g.centeredText(font,Component.translatable("primitive.paint.help"),width/2,top+44,0xffc7bdab);

    }
    private static void eraser(GuiGraphicsExtractor g,int x,int y){
        String[] rows={"     dddd   ","    dppppd  ","   dpppppsd ","  dpppppssd "," dpppppssd  ","dwwwppssd   ","dwwwwssd    "," dwwssd     ","  dssd      ","   dd       "};
        for(int py=0;py<rows.length;py++)for(int px=0;px<rows[py].length();px++){int color=switch(rows[py].charAt(px)){case 'd'->0xff454047;case 'p'->0xffd2939d;case 's'->0xffa26b7c;case 'w'->0xffeee3cc;default->0;};if(color!=0)g.fill(x+px,y+py,x+px+1,y+py+1,color);}
    }
    private int columns(){return Math.max(2,size()/20);}private int capacity(){return columns()*2-1;}
    private List<Integer> palette(){var out=new ArrayList<Integer>();out.add(-1);var colours=new ArrayList<>(PaintingClient.PALETTE.keySet());int pages=Math.max(1,(colours.size()+capacity()-1)/capacity());page=Math.floorMod(page,pages);int start=page*capacity();out.addAll(colours.subList(Math.min(start,colours.size()),Math.min(start+capacity(),colours.size())));return out;}
}
