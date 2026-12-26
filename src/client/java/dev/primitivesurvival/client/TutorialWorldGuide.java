package dev.primitivesurvival.client;

import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import com.google.gson.JsonParser;
import dev.primitivesurvival.tutorial.TutorialLessons;
import dev.primitivesurvival.tutorial.TutorialNature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelResource;

/** Persistent native task instructions; completion removes them instead of showing a success toast. */
public final class TutorialWorldGuide {
    private static Object previousServer;
    private static int schema;
    private static int current=-1;
    private static int phase;
    private static TutorialToast toast;
    private static void hide(){if(toast!=null)toast.hide();toast=null;current=-1;}
    public static void tick(Minecraft client){
        var server=client.getSingleplayerServer();
        if(server!=previousServer){
            hide();previousServer=server;schema=0;
            if(server!=null){var marker=server.getWorldPath(LevelResource.ROOT).resolve("primitive-tutorial.json");
                if(Files.isRegularFile(marker))try(var reader=Files.newBufferedReader(marker,StandardCharsets.UTF_8)){schema=JsonParser.parseReader(reader).getAsJsonObject().get("schema").getAsInt();}catch(Exception ignored){}
            }
        }
        dev.primitivesurvival.tutorial.TutorialRooms.clientModern(schema==3);
        if((schema!=2&&schema!=3)||client.player==null||client.level==null)return;
        if(client.gui.screen() instanceof FacilityScreen screen&&screen.getMenu().large()){
            // On compact screens the toast obscures the upper row of results.
            hide();
            return;
        }
        var lesson=TutorialLessons.at(client.player.getX(),client.player.getY(),client.player.getZ());
        if(lesson==null||schema==3&&lesson.index()>=dev.primitivesurvival.tutorial.TutorialFinale.COUNT||(schema==3?TutorialNature.phase(client.level,lesson)==7:lesson.completed(client.level))){hide();return;}
        int nextPhase=schema==3?TutorialNature.phase(client.level,lesson):lesson.submitted(client.level)?1:0;
        boolean ready=nextPhase==1;
        if(current!=lesson.index()||phase!=nextPhase||toast==null){
            hide();current=lesson.index();phase=nextPhase;
            toast=new TutorialToast(client.font,TutorialToast.Icons.RECIPE_BOOK,Component.literal(schema==3?TutorialNature.title(lesson.index(),nextPhase):ready?"발판을 밟으세요":lesson.title()),Component.literal(schema==3?TutorialNature.instruction(lesson.index(),nextPhase):ready?"통 앞의 발판을 밟아\n다음 방으로 이동하세요.":lesson.instruction()),false,0){
                @Override public Object getToken(){return TutorialWorldGuide.class;}
            };
        }
        if(client.gui.toastManager().getToast(TutorialToast.class,TutorialWorldGuide.class)==null)client.gui.toastManager().addToast(toast);
    }
}
