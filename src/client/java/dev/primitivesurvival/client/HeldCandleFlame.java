package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3fc;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Native candle flame rooted in the wrapping; only its anchor follows the item's tilt. */
public final class HeldCandleFlame implements SpecialModelRenderer<Float> {
    public static final Identifier TEXTURE=Identifier.withDefaultNamespace("textures/particle/flame.png");
    public static final Vector3fc ROOT=new Vector3f(20.5F/32,19.5F/32,.5F);
    public static final float WIDTH=1.35F,HEIGHT=1.25F;
    private final boolean firstPerson;
    private final ModelPart plane;
    private final Identifier texture;
    private final int tint;
    private final Vector3fc root;private final float width,height;
    private HeldCandleFlame(boolean firstPerson){this(firstPerson,ROOT,WIDTH,HEIGHT);}
    public HeldCandleFlame(boolean firstPerson,Vector3fc root,float width,float height){
        this(firstPerson,root,width,height,TEXTURE,-1);
    }
    HeldCandleFlame(boolean firstPerson,Vector3fc root,float width,float height,Identifier texture,int tint){
        this.texture=texture;
        this.tint=tint;
        this.firstPerson=firstPerson;
        this.root=new Vector3f(root);this.width=width;this.height=height;
        var mesh=new MeshDefinition();
        // Cuboid side UVs wrap/clamp beyond a particle sprite. Four front-only quads
        // keep every view in the original 0..8 UV square, including the reverse side.
        for(int side=0;side<4;side++)mesh.getRoot().addOrReplaceChild("flame"+side,
            CubeListBuilder.create().texOffs(0,0).addBox(-4,0,0,8,8,0,java.util.Set.of(net.minecraft.core.Direction.NORTH)),
            PartPose.rotation(0,side*(float)Math.PI/2,0));
        plane=LayerDefinition.create(mesh,8,8).bakeRoot();
    }
    @Override public Float extractArgument(ItemStack stack){var client=Minecraft.getInstance();client.getTextureManager().getTexture(texture);var world=client.level;return world==null?0F:(float)(world.getGameTime()%1000);}
    public static void place(PoseStack p,float phase,boolean firstPerson,Matrix4fc activeView,Matrix4fc cameraView){
        placeAt(p,phase,firstPerson,activeView,cameraView,ROOT,WIDTH,HEIGHT);
    }
    public static void placeAt(PoseStack p,float phase,boolean firstPerson,Matrix4fc activeView,Matrix4fc cameraView,Vector3fc root,float width,float height){
        var anchor=p.last().pose().transformPosition(root,new Vector3f());
        float itemScale=p.last().pose().transformDirection(1,0,0,new Vector3f()).length();
        var guiUp=GuiFlameFrame.up();var up=guiUp==null?new Vector3f(0,1,0):guiUp;
        if(firstPerson&&guiUp==null){
            // Native hands submit in world axes; Iris submits them in view space.
            // Express the same world-up direction in whichever frame is actually drawing this hand.
            cameraView.transformDirection(up);new Matrix4f(activeView).invert().transformDirection(up);up.normalize();
        }
        p.setIdentity();p.translate(anchor.x,anchor.y,anchor.z);
        p.rotate(new Quaternionf().rotationTo(new Vector3f(0,1,0),up));
        float flicker=1+.025F*(float)Math.sin(phase*1.7);
        p.scale(itemScale*width*flicker,itemScale*height*flicker,itemScale*width*flicker);
        p.translate(0,.5,0);p.scale(1,-1,1);
    }
    @Override public void submit(Float phase,PoseStack p,SubmitNodeCollector c,int light,int overlay,boolean foil,int outline){
        submitScaled(phase,1,p,c,light,overlay,foil,outline);
    }
    public void submitScaled(Float phase,float amount,PoseStack p,SubmitNodeCollector c,int light,int overlay,boolean foil,int outline){
        submitScaledAt(phase,amount,root,p,c,light,overlay,foil,outline);
    }
    public void submitScaledAt(Float phase,float amount,Vector3fc anchor,PoseStack p,SubmitNodeCollector c,int light,int overlay,boolean foil,int outline){
        if(amount<=0)return;if(HeldFireWaterClient.capture(p,new Vector3f(anchor),height,amount,phase==null?0:phase))return;
        p.pushPose();var camera=Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
        placeAt(p,phase==null?0:phase,firstPerson,com.mojang.blaze3d.systems.RenderSystem.getModelViewStack(),camera.viewRotationMatrix,anchor,width*amount,height*amount);
        c.submitModelPart(plane,p,RenderTypes.entityCutout(texture),15728880,overlay,null,tint,outline);p.popPose();
    }
    @Override public void getExtents(Consumer<Vector3fc> out){
        // Held-only geometry can turn independently of the body. Bound every upright orientation.
        for(int x:new int[]{-1,1})for(int y:new int[]{-1,1})for(int z:new int[]{-1,1})out.accept(new Vector3f(root).add(x,y,z));
    }
    public record Unbaked(boolean firstPerson) implements SpecialModelRenderer.Unbaked<Float> {
        public static final MapCodec<Unbaked> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Codec.BOOL.optionalFieldOf("first_person",false).forGetter(Unbaked::firstPerson)).apply(i,Unbaked::new));
        @Override public MapCodec<Unbaked> type(){return CODEC;}
        @Override public HeldCandleFlame bake(SpecialModelRenderer.BakingContext context){return new HeldCandleFlame(firstPerson);}
    }
}
