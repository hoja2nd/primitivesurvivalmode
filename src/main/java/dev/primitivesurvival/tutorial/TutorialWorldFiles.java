package dev.primitivesurvival.tutorial;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipInputStream;

/** Installs the bundled, already-built save once, without replacing any existing save. */
public final class TutorialWorldFiles {
    public static final String FOLDER=TutorialLessons.FOLDER;
    private static final String RECEIPT="primitive-survival-tutorial-v3.installed";
    private TutorialWorldFiles(){}
    public static Optional<Path> install(Path gameDirectory,InputStream archive)throws IOException{
        try(archive){
            Path root=gameDirectory.toAbsolutePath().normalize();
            Path receipt=root.resolve("config").resolve(RECEIPT);
            if(Files.exists(receipt))return Optional.empty();
            Path saves=root.resolve("saves");Files.createDirectories(saves);
            Path temporary=Files.createTempDirectory(saves,".primitive-tutorial-");
            try{
                long bytes=0;int entries=0;boolean region=false;
                try(var zip=new ZipInputStream(Objects.requireNonNull(archive,"Missing tutorial archive"))){
                    for(var entry=zip.getNextEntry();entry!=null;entry=zip.getNextEntry()){
                        if(++entries>4096)throw new IOException("Tutorial archive has too many entries");
                        Path target=temporary.resolve(entry.getName()).normalize();
                        if(!target.startsWith(temporary)||entry.getName().contains("\\"))throw new IOException("Invalid tutorial archive path");
                        if(entry.isDirectory()){Files.createDirectories(target);continue;}
                        Files.createDirectories(target.getParent());
                        try(var out=Files.newOutputStream(target,StandardOpenOption.CREATE_NEW)){
                            byte[] buffer=new byte[8192];int count;
                            while((count=zip.read(buffer))!=-1){bytes+=count;if(bytes>67108864)throw new IOException("Tutorial archive is too large");out.write(buffer,0,count);}
                        }
                        region|=entry.getName().startsWith("dimensions/minecraft/overworld/region/")&&entry.getName().endsWith(".mca");
                    }
                }
                if(!Files.isRegularFile(temporary.resolve("level.dat"))||!region||!Files.isRegularFile(temporary.resolve("primitive-tutorial.json")))throw new IOException("Incomplete tutorial save");
                Path destination=saves.resolve(FOLDER);int suffix=2;
                while(Files.exists(destination))destination=saves.resolve(FOLDER+"-"+suffix++);
                // No REPLACE_EXISTING: even an unrelated save with our preferred name is preserved.
                Files.move(temporary,destination);
                Files.createDirectories(receipt.getParent());
                Files.writeString(receipt,destination.getFileName()+"\n",StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
                return Optional.of(destination);
            }finally{
                // Only the freshly allocated staging directory can be removed here.
                if(Files.exists(temporary))try(var files=Files.walk(temporary)){for(var file:files.sorted(Comparator.reverseOrder()).toList())Files.delete(file);}
            }
        }
    }
}
