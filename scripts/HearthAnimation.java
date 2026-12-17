import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Author the moving pixels in the two fireboxes. The original fronts supply frame zero and all masonry. */
public final class HearthAnimation {
    private static final Path ROOT=Path.of(System.getProperty("project.root","."),"src/main/resources/assets/primitive_survival/textures");
    private static final String META="{\n  \"animation\": {\n    \"frametime\": 10,\n    \"interpolate\": true\n  }\n}\n";

    // Small hearth: six tips, eight middle pixels, and the six gaps between stationary coals.
    private static final String[] SMALL={
        "314212 15153460 44786354 765876 3",
        "215113 12462541 35687563 654887 4",
        "142031 15341450 46765874 775686 3",
        "031051 14313651 56546784 867578 2",
        "102141 13423530 47557865 786767 4",
        "213310 15354321 36876554 678865 5",
        "321402 16462440 45887563 767686 3"
    };
    // Large hearth: 6 x 5 opening. Dots are the unlit recess, never brick or mortar.
    private static final String[] LARGE={
        "..r... ..or.. rroorr ro**or r*o**o",
        ".r.... .or.r. .o*ror ro*o*o o**o*r",
        "....r. .r..o. ror.or oo*o*r r*o**o",
        "...rr. r..or. orro*r r*oo*o o**o*r",
        "....r. ..r.or .rooor ro**oo o*o**r",
        "..r... .ro..r .o*roo oo*o*r r**o*o",
        "...r.. .r.or. .or*ro rooo*r ro**or"
    };
    private static final int[] HEAT={0,3,6,9,14,19,26,30,35};
    private static BufferedImage read(Path path) throws IOException {
        return Objects.requireNonNull(ImageIO.read(path.toFile()),path.toString());
    }
    public static void main(String[] args) throws IOException {
        boolean check=List.of(args).contains("--check");
        var palette=read(ROOT.resolve("palettes/hearth_flame.png"));
        var blue=read(ROOT.resolve("palettes/hearth_soul.png"));
        var soul=new HashMap<Integer,Integer>();
        for(int i=0;i<palette.getWidth();i++)soul.put(palette.getRGB(i,0),blue.getRGB(i,0));
        for(boolean small:List.of(true,false)){
            String id=(small?"small":"large")+"_hearth_front_on";
            var base=read(ROOT.resolve("block/"+id+".png"));
            for(boolean cold:List.of(false,true)){
                var image=new BufferedImage(16,128,BufferedImage.TYPE_INT_ARGB);
                for(int frame=0;frame<8;frame++){
                    String pixels=frame==0?"":(small?SMALL:LARGE)[frame-1].replace(" ","");
                    int index=0;
                    for(int y=0;y<16;y++)for(int x=0;x<16;x++){
                        int color=base.getRGB(x,y);
                        if(frame>0){
                            if(small && x>=4 && x<=11 && y>=9 && y<=13 && soul.containsKey(color)){
                                color=palette.getRGB(HEAT[pixels.charAt(index++)-'0'],0);
                            } else if(!small && x>=5 && x<=10 && y>=8 && y<=12){
                                color=switch(pixels.charAt(index++)){
                                    case '.' -> base.getRGB(5,8);
                                    case 'r' -> palette.getRGB(10,0);
                                    case 'o' -> palette.getRGB(23,0);
                                    case '*' -> palette.getRGB(33,0);
                                    default -> throw new AssertionError();
                                };
                            }
                        }
                        image.setRGB(x,y+16*frame,cold?soul.getOrDefault(color,color):color);
                    }
                    if(index!=pixels.length())throw new AssertionError("Opening changed: "+id);
                }
                var path=ROOT.resolve("hearth/"+id+(cold?"_soul":"")+".png");
                var meta=Path.of(path+".mcmeta");
                if(check){
                    var actual=read(path);
                    if(actual.getWidth()!=16 || actual.getHeight()!=128 || !Files.readString(meta).replace("\r\n","\n").equals(META))
                        throw new AssertionError(path);
                    for(int y=0;y<128;y++)for(int x=0;x<16;x++)
                        if(actual.getRGB(x,y)!=image.getRGB(x,y))throw new AssertionError(path+" "+x+","+y);
                }else{
                    Files.createDirectories(path.getParent());
                    ImageIO.write(image,"png",path.toFile());
                    Files.writeString(meta,META);
                }
            }
        }
        System.out.println("HEARTH_ANIMATION_OK 2 hearths, 2 flame palettes, 8 frames, 10 ticks, interpolated");
    }
}
