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

/** Keep the native widgets, lock state and layout; bind selection only during creation. */
public final class PrimitiveDifficultyClient {
    private record Binding(Supplier<Choice> read,Consumer<Choice> write) {}
    private static final Map<CycleButton<?>,Binding> BUTTONS=new WeakHashMap<>();
    private static final Map<WorldCreationUiState,Choice> INITIAL=new WeakHashMap<>();
    private static Choice current=Choice.ANCIENT;
    public static Choice current(){return current;}
    public static boolean bound(CycleButton<?> button){return BUTTONS.containsKey(button);}
    public static MutableComponent label(CycleButton<?> button){return Component.translatable("options.difficulty").append(": ").append(BUTTONS.get(button).read.get().label());}
    public static void tooltip(CycleButton<?> button){var binding=BUTTONS.get(button);if(binding!=null&&button.active)button.setTooltip(Tooltip.create(binding.read.get().info()));}
    public static boolean cycle(CycleButton<?> button,int step){
        var binding=BUTTONS.get(button);if(binding==null)return false;
        if(!button.active)return true;
        var choice=Choice.values()[Math.floorMod(binding.read.get().ordinal()+step,Choice.values().length)];
        binding.write.accept(choice);refresh(button);return true;
    }
    @SuppressWarnings("unchecked") private static void refresh(CycleButton<?> button){var b=BUTTONS.get(button);if(b!=null)((CycleButton<Difficulty>)button).setValue(b.read.get().base);}
    public static Choice initial(WorldCreationUiState ui){
        var selected=INITIAL.getOrDefault(ui,Choice.ANCIENT);
        return ui.getDifficulty()==selected.base ? selected : Choice.of(ui.getDifficulty(),false);
    }
    public static void select(WorldCreationUiState ui,Choice choice){
        INITIAL.put(ui,choice);
        ui.getGameRules().set(PrimitiveDifficulty.RULE,choice.custom(),null);
        ui.setDifficulty(choice.base);
        ui.onChanged();
    }
    public static CycleButton<Difficulty> worldCreation(CycleButton<Difficulty> button,WorldCreationUiState state){
        var ref=new WeakReference<>(state);
        BUTTONS.put(button,new Binding(()->ref.get()==null?Choice.ANCIENT:initial(ref.get()),choice->{
            var ui=ref.get();if(ui!=null)select(ui,choice);
        }));refresh(button);return button;
    }
    public static CycleButton<Difficulty> inGame(CycleButton<Difficulty> button,WorldOptionsScreen screen){
        button.active=false;
        BUTTONS.put(button,new Binding(()->current,choice->{}));refresh(button);return button;
    }
    public static List<CycleButton<?>> buttons(ContainerEventHandler root){var result=new ArrayList<CycleButton<?>>();collect(root,result);return result;}
    private static void collect(ContainerEventHandler root,List<CycleButton<?>> result){for(var child:root.children()){if(child instanceof CycleButton<?> button&&bound(button))result.add(button);if(child instanceof ContainerEventHandler nested)collect(nested,result);}}
    public static void initialize(){
        ClientPlayNetworking.registerGlobalReceiver(DifficultyPayloads.State.TYPE,(payload,context)->{
            int n=payload.value();
            if(n<0||n>=Choice.values().length)return;
            current=Choice.values()[n];
            PrimitiveDifficulty.clientEra(payload.era());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{
            current=Choice.ANCIENT;PrimitiveDifficulty.clientEra(PrimitiveDifficulty.Era.ANCIENT);BUTTONS.clear();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client->{if(client.gui.screen()!=null)buttons(client.gui.screen()).forEach(PrimitiveDifficultyClient::refresh);});
    }
}
