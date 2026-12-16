package dev.primitivesurvival.client.map;

import com.google.gson.*;
import dev.primitivesurvival.map.PortalMarkers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import dev.primitivesurvival.PrimitiveSurvival;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Personal annotations, separate from terrain tiles and scoped to world UUID + exact dimension. */
public final class MapMarkers {
    public enum Icon {
        HOME,DANGER,TREASURE,MINE,CAVE,CAMP,FARM,WATER,CHECK;
        // Retain old saved annotations; retired choices no longer appear in the palette.
        private static final List<Icon> PALETTE=List.of(HOME,DANGER,TREASURE,CAVE,CAMP,CHECK);
        public static List<Icon> palette(){return PALETTE;}
        public Identifier texture(){return Identifier.parse("primitive_survival:textures/gui/map/"+name().toLowerCase(Locale.ROOT)+".png");}
        public Component label(){return Component.translatable("primitive.map.marker."+name().toLowerCase(Locale.ROOT));}
    }
    public record Marker(Icon icon,double x,double z){}
    public record Placement(Marker marker,int x,int y,int size){}
    public static final int LIMIT=512;
    private static final List<Marker> markers=new ArrayList<>();
    private static Path path;private static boolean failedLoad;
    public static List<Marker> all(){return List.copyOf(markers);}
    public static List<Placement> layout(int x,int y,int width,int height,double centerX,double centerZ,double scale,int size){
        var result=new ArrayList<Placement>();var projection=WorldMaps.projection();
        for(var marker:markers){
            double dx=projection==null?marker.x()-centerX:projection.shortestDeltaX(centerX,marker.x());
            int px=(int)Math.round(x+width/2.0+dx/scale)-size/2,py=(int)Math.round(y+height/2.0+(marker.z()-centerZ)/scale)-size/2;
            if(px+size>x&&py+size>y&&px<x+width&&py<y+height)result.add(new Placement(marker,px,py,size));
        }
        return List.copyOf(result);
    }
    public static void draw(net.minecraft.client.gui.GuiGraphicsExtractor graphics,int x,int y,int width,int height,double centerX,double centerZ,double scale,int size){
        graphics.enableScissor(x,y,x+width,y+height);
        for(var placement:layout(x,y,width,height,centerX,centerZ,scale,size))
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,placement.marker().icon().texture(),placement.x(),placement.y(),0,0,size,size,16,16,16,16);
        // Fixed pins have no edit hitbox and never count against the personal sticker budget.
        boolean end=net.minecraft.client.Minecraft.getInstance().level.dimension()==Level.END;
        for(var portal:portals()){
            int px=x+width/2+(int)Math.round((portal.getX()+.5-centerX)/scale);
            int py=y+height/2+(int)Math.round((portal.getZ()+.5-centerZ)/scale);
            if(px<x-8 || px>x+width+8 || py<y-10 || py>y+height+10)continue;
            drawPortal(graphics,px,py,end);
        }
        graphics.disableScissor();
    }
    public static List<BlockPos> portals(){
        var client=net.minecraft.client.Minecraft.getInstance();
        if(!WorldMaps.ready() || client.player==null)return List.of();
        if(client.level.dimension()==Level.NETHER)return client.player.getAttachedOrElse(PortalMarkers.NETHER,List.of());
        var exit=client.player.getAttached(PortalMarkers.EXIT);
        return client.level.dimension()==Level.END && exit!=null ? List.of(exit) : List.of();
    }
    private static final Identifier NETHER_PIN=Identifier.parse("primitive_survival:textures/gui/map/nether_portal.png");
    private static void drawPortal(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,boolean end){
        if(!end) {
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,NETHER_PIN,x-8,y-10,0,0,16,20,16,20);
            return;
        }
        // Square bedrock rim with clipped corners and a raised central pillar.
        for(int row=0;row<EXIT_ROWS.length;row++) {
            var line=EXIT_ROWS[row];
            for(int col=0;col<line.length();) {
                char pixel=line.charAt(col);
                int from=col++;
                while(col<line.length() && line.charAt(col)==pixel)col++;
                if(pixel!='.')g.fill(x-8+from,y-10+row,x-8+col,y-9+row,EXIT_COLORS[pixel-'0']);
            }
        }
    }

    private static final int[] EXIT_COLORS={
        0xFF14111E,0xFF35323E,0xFF605E69,0xFF93939B,0xFFCDCDD2,
        0xFF080C1D,0xFF153344,0xFF66E9D5,0xFFDBFCFF,0xFF9678D5
    };
    private static final String[] EXIT_ROWS={
        ".......000.......",
        "......04330......",
        "......03210......",
        "......02120......",
        ".000000341000000.",
        "04323403210324330",
        "03211201320112320",
        "02167503210695130",
        "03255901205865210",
        "02386550005575230",
        "03156695575655120",
        "02355655655586230",
        "03265557596555210",
        "04323423323432340",
        "02131213121213210",
        ".000000000000000."
    };
    public static void close(){path=null;markers.clear();failedLoad=false;}
    public static void load(Path folder,String dimension){
        close();path=folder.resolve("markers-"+Base64.getUrlEncoder().withoutPadding().encodeToString(dimension.getBytes(StandardCharsets.UTF_8))+".json");
        if(!Files.exists(path))return;
        try{
            if(Files.size(path)>262144)throw new java.io.IOException("Marker file exceeds 256 KiB");
            var rows=JsonParser.parseString(Files.readString(path,StandardCharsets.UTF_8)).getAsJsonArray();
            for(var row:rows){
                if(markers.size()==LIMIT)break;
                try{var o=row.getAsJsonObject();var icon=Icon.valueOf(o.get("icon").getAsString());double x=o.get("x").getAsDouble(),z=o.get("z").getAsDouble();if(valid(x,z))markers.add(new Marker(icon,x,z));}catch(RuntimeException ignored){}
            }
        }catch(Exception e){failedLoad=true;PrimitiveSurvival.LOGGER.warn("Map markers could not load: {}",e.getMessage());}
    }
    private static boolean valid(double x,double z){return Double.isFinite(x)&&Double.isFinite(z)&&Math.abs(x)<=30000000&&Math.abs(z)<=30000000;}
    public static boolean add(Icon icon,double x,double z){
        if(path==null||icon==null||!valid(x,z)||markers.size()>=LIMIT)return false;
        markers.add(new Marker(icon,x,z));save();return true;
    }
    public static void remove(Marker marker){if(markers.remove(marker))save();}
    private static void save(){
        try{
            Files.createDirectories(path.getParent());
            if(failedLoad&&Files.exists(path)){Files.copy(path,path.resolveSibling(path.getFileName()+".bak"),StandardCopyOption.REPLACE_EXISTING);failedLoad=false;}
            var rows=new JsonArray();for(var m:markers){var o=new JsonObject();o.addProperty("icon",m.icon().name());o.addProperty("x",m.x());o.addProperty("z",m.z());rows.add(o);}
            var temp=path.resolveSibling(path.getFileName()+".tmp");Files.writeString(temp,new GsonBuilder().setPrettyPrinting().create().toJson(rows),StandardCharsets.UTF_8);
            try{Files.move(temp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);}
        }catch(java.io.IOException e){PrimitiveSurvival.LOGGER.warn("Map markers could not save",e);}
    }
    private MapMarkers(){}
}
