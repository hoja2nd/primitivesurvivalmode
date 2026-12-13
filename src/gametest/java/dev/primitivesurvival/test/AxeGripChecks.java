package dev.primitivesurvival.test;

import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

final class AxeGripChecks {
    private static Vector3f vector(JsonArray v){return new Vector3f(v.get(0).getAsFloat(),v.get(1).getAsFloat(),v.get(2).getAsFloat());}
    private static ItemTransform transform(JsonObject data){return new ItemTransform(vector(data.getAsJsonArray("rotation")),vector(data.getAsJsonArray("translation")).div(16),vector(data.getAsJsonArray("scale")));}
    static void verify(ClientGameTestContext context){context.runOnClient(c->{try{
        JsonObject nativeDisplay;
        try(var reader=c.getResourceManager().getResourceOrThrow(Identifier.parse("minecraft:models/item/handheld.json")).openAsReader()){nativeDisplay=JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("display");}
        for(String name:new String[]{"axe_grip","native_axe_grip"}){
            JsonObject display;
            try(var reader=c.getResourceManager().getResourceOrThrow(Identifier.parse("primitive_survival:models/item/"+name+".json")).openAsReader()){display=JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("display");}
            if(display.size()!=4)throw new AssertionError("Axe GUI/ground/fixed overrides are prohibited");
            for(var entry:display.entrySet()){
                String key=entry.getKey();boolean left=key.endsWith("lefthand");var data=entry.getValue().getAsJsonObject();var original=nativeDisplay.getAsJsonObject(key);
                var actual=new PoseStack();transform(data).apply(left,actual.last());var nativePose=new PoseStack();transform(original).apply(left,nativePose.last());
                var axis=actual.last().pose().transformDirection(new Vector3f(1,1,0)).normalize();var originalAxis=nativePose.last().pose().transformDirection(new Vector3f(1,1,0)).normalize();
                if(axis.distance(originalAxis)>2e-6)throw new AssertionError("Axe haft must retain its natural native direction, not an end-over-end reversal: "+key);
                var edge=actual.last().pose().transformDirection(new Vector3f(1,-1,0)).normalize();var oldEdge=nativePose.last().pose().transformDirection(new Vector3f(1,-1,0)).normalize();
                if(edge.dot(oldEdge)>-.99999F)throw new AssertionError("Axe cutting face must roll over beneath the spine");
                if(key.startsWith("firstperson_")){
                    if(!data.get("translation").equals(JsonParser.parseString("[-4,4,1.13]"))||!data.get("scale").equals(original.get("scale")))throw new AssertionError("Axe first person keeps native size with a readable inset head");
                }else{
                    float size=name.equals("axe_grip")?32:16,gx=name.equals("axe_grip")?7.5F:3.5F,gy=name.equals("axe_grip")?25.5F:12.5F;
                    if(actual.last().pose().transformPosition(gx/size,1-gy/size,.5F,new Vector3f()).length()>2e-6)throw new AssertionError("Axe hand must grip the actual wood pixel");
                }
            }
        }
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PRIMITIVE_AXE_GRIP nativeHaftDirection=true cuttingFaceRolled=true firstPersonNativeScaleAndInsetHead=true thirdPersonWoodGrip=true bothHands=true");
    }catch(java.io.IOException e){throw new AssertionError(e);}});}
}
