package dev.primitivesurvival.client;

import dev.primitivesurvival.difficulty.*;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty.Choice;
import java.lang.ref.WeakReference;
import java.util.*;
import java.util.function.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.network.chat.*;
import net.minecraft.world.Difficulty;

/** Keep the native widgets, lock state and layout; add the saved fifth profile to their cycle. */
public final class PrimitiveDifficultyClient {
    private record Binding(Supplier<Choice> read,Consumer<Choice> write) {}
    private static final Map<CycleButton<?>,Binding> BUTTONS=new WeakHashMap<>();
    private static final Map<WorldOptionsScreen,Choice[]> PENDING=new WeakHashMap<>();
    private static Choice current=Choice.PRIMITIVE;
    public static Choice current(){return current;}
    public static boolean bound(CycleButton<?> button){return BUTTONS.containsKey(button);}
    public static MutableComponent label(CycleButton<?> button){return Component.translatable("options.difficulty").append(": ").append(BUTTONS.get(button).read.get().label());}
    public static void tooltip(CycleButton<?> button){var binding=BUTTONS.get(button);if(binding!=null&&button.active)button.setTooltip(Tooltip.create(binding.read.get().info()));}
    public static boolean cycle(CycleButton<?> button,int step){
        var binding=BUTTONS.get(button);if(binding==null)return false;
        var choice=Choice.values()[Math.floorMod(binding.read.get().ordinal()+step,Choice.values().length)];
        binding.write.accept(choice);refresh(button);return true;
    }
    @SuppressWarnings("unchecked") private static void refresh(CycleButton<?> button){var b=BUTTONS.get(button);if(b!=null)((CycleButton<Difficulty>)button).setValue(b.read.get().base);}
    public static CycleButton<Difficulty> worldCreation(CycleButton<Difficulty> button,WorldCreationUiState state){
        var ref=new WeakReference<>(state);
        BUTTONS.put(button,new Binding(()->{var ui=ref.get();return ui==null?Choice.PRIMITIVE:Choice.of(ui.getDifficulty(),ui.getGameRules().get(PrimitiveDifficulty.RULE));},choice->{
            var ui=ref.get();if(ui==null)return;ui.getGameRules().set(PrimitiveDifficulty.RULE,choice==Choice.PRIMITIVE,null);ui.setDifficulty(choice.base);ui.onChanged();
        }));refresh(button);return button;
    }
    public static CycleButton<Difficulty> inGame(CycleButton<Difficulty> button,WorldOptionsScreen screen){
        PENDING.putIfAbsent(screen,new Choice[]{current,current});var ref=new WeakReference<>(screen);
        BUTTONS.put(button,new Binding(()->{var s=ref.get();return s==null?current:PENDING.get(s)[1];},choice->{var s=ref.get();if(s!=null){PENDING.get(s)[1]=choice;((dev.primitivesurvival.client.mixin.DifficultyOptionsAccess)s).primitive$updateApplyState();}}));refresh(button);return button;
    }
    public static boolean changed(WorldOptionsScreen screen){var p=PENDING.get(screen);return p!=null&&p[0]!=p[1];}
    public static void apply(WorldOptionsScreen screen){var p=PENDING.get(screen);if(p!=null&&p[0]!=p[1]){ClientPlayNetworking.send(new DifficultyPayloads.Select(p[1].ordinal()));p[0]=p[1];}}
    public static List<CycleButton<?>> buttons(ContainerEventHandler root){var result=new ArrayList<CycleButton<?>>();collect(root,result);return result;}
    private static void collect(ContainerEventHandler root,List<CycleButton<?>> result){for(var child:root.children()){if(child instanceof CycleButton<?> button&&bound(button))result.add(button);if(child instanceof ContainerEventHandler nested)collect(nested,result);}}
    public static void initialize(){
        ClientPlayNetworking.registerGlobalReceiver(DifficultyPayloads.State.TYPE,(payload,context)->{int n=payload.value();if(n>=0&&n<Choice.values().length){current=Choice.values()[n];PENDING.values().forEach(p->{if(p[0]==p[1]){p[0]=current;p[1]=current;}});}});
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{current=Choice.PRIMITIVE;BUTTONS.clear();PENDING.clear();});
        ClientTickEvents.END_CLIENT_TICK.register(client->{if(client.gui.screen()!=null)buttons(client.gui.screen()).forEach(PrimitiveDifficultyClient::refresh);});
    }
}
