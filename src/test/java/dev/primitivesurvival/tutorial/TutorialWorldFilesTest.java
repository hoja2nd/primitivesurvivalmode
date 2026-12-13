package dev.primitivesurvival.tutorial;

import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class TutorialWorldFilesTest {
    @TempDir Path root;
    private static InputStream archive(String... names)throws IOException{
        var bytes=new ByteArrayOutputStream();try(var zip=new ZipOutputStream(bytes)){
            for(var name:names){zip.putNextEntry(new ZipEntry(name));zip.write(new byte[]{1,2,3});zip.closeEntry();}
        }return new ByteArrayInputStream(bytes.toByteArray());
    }
    private static InputStream complete()throws IOException{return archive("level.dat","dimensions/minecraft/overworld/region/r.0.0.mca","primitive-tutorial.json");}
    @Test void installsOnceAndKeepsPlayerChangesEvenAfterWorldDeletion()throws Exception{
        var world=TutorialWorldFiles.install(root,complete()).orElseThrow();
        Files.writeString(world.resolve("level.dat"),"player changes");
        assertTrue(TutorialWorldFiles.install(root,complete()).isEmpty());
        assertEquals("player changes",Files.readString(world.resolve("level.dat")));
        Files.delete(world.resolve("level.dat"));
        assertTrue(TutorialWorldFiles.install(root,complete()).isEmpty());
        assertFalse(Files.exists(world.resolve("level.dat")));
    }
    @Test void preservesUnrelatedSaveWithThePreferredName()throws Exception{
        var existing=root.resolve("saves/"+TutorialWorldFiles.FOLDER);Files.createDirectories(existing);Files.writeString(existing.resolve("level.dat"),"original");
        assertEquals(TutorialWorldFiles.FOLDER+"-2",TutorialWorldFiles.install(root,complete()).orElseThrow().getFileName().toString());
        assertEquals("original",Files.readString(existing.resolve("level.dat")));
    }
    @Test void incompleteAndEscapingArchivesNeverPublishOrWriteOutsideStaging()throws Exception{
        assertThrows(IOException.class,()->TutorialWorldFiles.install(root,archive("level.dat")));
        assertThrows(IOException.class,()->TutorialWorldFiles.install(root,archive("../../escaped.txt")));
        assertFalse(Files.exists(root.resolve("escaped.txt")));
        try(var files=Files.list(root.resolve("saves"))){assertEquals(0,files.count());}
        assertTrue(TutorialWorldFiles.install(root,complete()).isPresent());
    }
}
