package dev.primitivesurvival.client;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.tutorial.TutorialWorldFiles;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

/** Adds an optional save to the ordinary world list; never opens or creates a server. */
public final class TutorialWorldInstaller {
    public static void initialize(){
        ClientLifecycleEvents.CLIENT_STARTED.register(client->{
            var archive=TutorialWorldInstaller.class.getResourceAsStream(dev.primitivesurvival.tutorial.TutorialLessons.ARCHIVE);
            if(archive==null){PrimitiveSurvival.LOGGER.warn("Bundled tutorial save is missing");return;}
            try{TutorialWorldFiles.install(client.gameDirectory.toPath(),archive).ifPresent(path->PrimitiveSurvival.LOGGER.info("Optional tutorial world installed: {}",path.getFileName()));}
            catch(java.io.IOException e){PrimitiveSurvival.LOGGER.error("Could not install optional tutorial world; existing saves are preserved",e);}
        });
    }
}
