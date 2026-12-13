package dev.primitivesurvival.test;
import java.util.*;
final class Revision2859Proof {
    static void write(String mode){try{
        var loader=Revision2859ClientTest.class.getClassLoader();var json=new com.google.gson.JsonObject();var classes=new com.google.gson.JsonObject();
        for(String name:List.of("dev/primitivesurvival/PrimitiveSurvival.class","dev/primitivesurvival/client/TabletScreens.class")){var root=java.nio.file.Path.of(loader.getResource(name).toURI());for(int i=0;i<name.split("/").length;i++)root=root.getParent();var base=root;try(var paths=java.nio.file.Files.walk(root)){for(var file:paths.filter(p->p.toString().endsWith(".class")).toList())classes.addProperty(base.relativize(file).toString().replace('\\','/'),Revision2838ClientTest.sha(java.nio.file.Files.readAllBytes(file)));}}
        var resources=new com.google.gson.JsonObject();var root=java.nio.file.Path.of(loader.getResource("primitive_survival.mixins.json").toURI()).getParent();var base=root;try(var paths=java.nio.file.Files.walk(root)){for(var file:paths.filter(java.nio.file.Files::isRegularFile).toList())resources.addProperty(base.relativize(file).toString().replace('\\','/'),Revision2838ClientTest.sha(java.nio.file.Files.readAllBytes(file)));}
        json.add("classes",classes);json.add("resources",resources);root=java.nio.file.Path.of("").toAbsolutePath();while(!java.nio.file.Files.exists(root.resolve("AGENTS.md")))root=root.getParent();java.nio.file.Files.writeString(root.resolve("reports/revision2859-client-"+mode+"-proof.json"),new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(json));
    }catch(Exception e){throw new RuntimeException(e);}}
}
