package dev.primitivesurvival.client;
import java.util.*;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
public final class PipeMotion {
    public static void anchor(com.mojang.blaze3d.vertex.PoseStack pose,org.joml.Matrix4fc view,org.joml.Vector3f target,boolean steady){
        var inverse=new org.joml.Matrix4f(view).mul(pose.last().pose()).invert();
        if(steady){
            pose.mulPose(inverse);
            // Iris 1.11 puts walking/hurt bob in its GPU projection, outside this pose stack.
            if(irisHandActive()){
                var mc=net.minecraft.client.Minecraft.getInstance();var bob=new com.mojang.blaze3d.vertex.PoseStack();var camera=mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;var nativeBob=(dev.primitivesurvival.client.mixin.PipeCameraBobAccessor)mc.gameRenderer;
                nativeBob.primitive$hurtBob(camera,bob);if(mc.options.bobView().get())nativeBob.primitive$walkBob(camera,bob);
                pose.mulPose(bob.last().pose().invert(new org.joml.Matrix4f()));
            }
        }else inverse.transformPosition(target);
        pose.translate(target.x,target.y,target.z);
    }
    private static boolean irisSearched;
    private static Object irisHand;
    private static java.lang.reflect.Method irisActive;
    private static boolean irisHandActive(){
        if(!irisSearched){irisSearched=true;if(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris"))try{var type=Class.forName("net.irisshaders.iris.pathways.HandRenderer");irisHand=type.getField("INSTANCE").get(null);irisActive=type.getMethod("isActive");}catch(ReflectiveOperationException|LinkageError ignored){}}
        if(irisActive!=null)try{return (boolean)irisActive.invoke(irisHand);}catch(ReflectiveOperationException ignored){}return false;
    }
    private static final Map<Player,float[]> LAST=new WeakHashMap<>();
    private static final Map<Player,float[]> DISCARDED=new WeakHashMap<>();
    public static float progress(Player p,HumanoidArm arm,float delta){
        int n=arm==HumanoidArm.RIGHT?0:1;var a=LAST.computeIfAbsent(p,k->new float[]{-1000,-1000});float time=p.tickCount+delta;
        var toss=DISCARDED.computeIfAbsent(p,k->new float[]{-1000,-1000});var hand=arm==p.getMainArm()?net.minecraft.world.InteractionHand.MAIN_HAND:net.minecraft.world.InteractionHand.OFF_HAND;var stack=p.getItemInHand(hand);
        if(dev.primitivesurvival.tobacco.Cigars.is(stack)&&stack.has(dev.primitivesurvival.tobacco.Cigars.DISCARD)){toss[n]=time;return -(float)Math.sin(dev.primitivesurvival.tobacco.Cigars.discard(stack)*Math.PI/2);}
        if(time-toss[n]<6)return -Math.clamp(1-(time-toss[n])/6,0,1);
        if(p.isUsingItem()&&p.getUsedItemHand().asArm(p.getMainArm())==arm&&dev.primitivesurvival.tobacco.Tobacco.is(p.getUseItem())){a[n]=time;return Math.clamp((p.getTicksUsingItem()+delta)/6,0,1);}
        float t=Math.clamp(1-(time-a[n])/6,0,1);return t*t*(3-2*t);
    }
}
