package dev.primitivesurvival.client;

import com.google.gson.*;
import dev.primitivesurvival.PrimitiveSurvival;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/** A rendered world distinguishes a startup failure from a later game/shutdown error. */
public final class GraphicsRuntime {
    private static int frames;
    private static boolean reported;
    public static void tick(Minecraft client){
        if(reported||!Boolean.getBoolean("primitive.graphicsEnhanced")||client.player==null||client.gui.overlay()!=null||++frames<60)return;
        reported=true;var loader=FabricLoader.getInstance();boolean iris=loader.isModLoaded("iris"),lod=loader.isModLoaded("distanthorizons"),shaders=false;
        try{if(iris){var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");shaders=(boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null));}}
        catch(ReflectiveOperationException error){PrimitiveSurvival.LOGGER.warn("Unable to read the active Iris shader state",error);}
        if(!iris||!lod){PrimitiveSurvival.LOGGER.error("Enhanced profile is incomplete: iris={} distantHorizons={}",iris,lod);return;}
        try{
            var path=client.gameDirectory.toPath().resolve("config/primitive-graphics-recovery.json");
            if(Files.isRegularFile(path)){
                var saved=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
                if(saved.get("status").getAsString().equals("launching")){
                    saved.addProperty("status","ready");saved.addProperty("renderedWorld",true);saved.addProperty("shadersActive",shaders);saved.addProperty("distantHorizonsLoaded",true);
                    var temporary=path.resolveSibling(path.getFileName()+".tmp");Files.writeString(temporary,saved.toString());Files.move(temporary,path,StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }catch(Exception error){PrimitiveSurvival.LOGGER.warn("Unable to mark the rendered graphics session ready",error);}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_GRAPHICS_RUNTIME_READY iris={} shaders={} distantHorizons={} renderedWorld=true",iris,shaders,lod);
    }
}
