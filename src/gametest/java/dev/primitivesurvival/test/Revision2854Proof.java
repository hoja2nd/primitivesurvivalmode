package dev.primitivesurvival.test;
import java.util.*;
final class Revision2854Proof {
    static void write(String mode){try{
        var loader=Trough2854ClientTest.class.getClassLoader();var json=new com.google.gson.JsonObject();var classes=new com.google.gson.JsonObject();
        for(String name:List.of("dev/primitivesurvival/tribes/TribeNpc.class","dev/primitivesurvival/client/TabletScreens.class")){var root=java.nio.file.Path.of(loader.getResource(name).toURI());for(int i=0;i<name.split("/").length;i++)root=root.getParent();var base=root;try(var paths=java.nio.file.Files.walk(root)){for(var file:paths.filter(p->p.toString().endsWith(".class")).toList())classes.addProperty(base.relativize(file).toString().replace('\\','/'),Revision2838ClientTest.sha(java.nio.file.Files.readAllBytes(file)));}}
        var resources=new com.google.gson.JsonObject();String table="data/primitive_survival/world/log_troughs.json";var names=new ArrayList<String>();names.add(table);
        try(var in=loader.getResourceAsStream(table)){var rows=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonArray();for(var row:rows)for(String suffix:List.of("single","left","middle","right","left_2","right_2"))names.add("assets/primitive_survival/models/block/"+row.getAsJsonObject().get("id").getAsString().split(":")[1]+"_"+suffix+".json");}
        for(String name:names)try(var in=loader.getResourceAsStream(name)){resources.addProperty(name,Revision2838ClientTest.sha(in.readAllBytes()));}
        json.add("classes",classes);json.add("resources",resources);var root=java.nio.file.Path.of("").toAbsolutePath();while(!java.nio.file.Files.exists(root.resolve("AGENTS.md")))root=root.getParent();java.nio.file.Files.writeString(root.resolve("reports/revision2854-client-"+mode+"-proof.json"),new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(json));
    }catch(Exception e){throw new RuntimeException(e);}}
}
