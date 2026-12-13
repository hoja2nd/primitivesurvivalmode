package dev.primitivesurvival.difficulty;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.gamerules.*;

/** A saved profile on top of native Normal; native difficulty IDs and save codecs stay intact. */
public final class PrimitiveDifficulty {
    public enum Choice {
        PRIMITIVE(Difficulty.NORMAL), PEACEFUL(Difficulty.PEACEFUL), EASY(Difficulty.EASY), NORMAL(Difficulty.NORMAL), HARD(Difficulty.HARD);
        public final Difficulty base;
        Choice(Difficulty base){this.base=base;}
        public Component label(){return this==PRIMITIVE?Component.translatable("primitive.difficulty.name"):base.getDisplayName();}
        public Component info(){return this==PRIMITIVE?Component.translatable("primitive.difficulty.info"):base.getInfo();}
        public static Choice of(Difficulty base,boolean primitive){return base==Difficulty.NORMAL&&primitive?PRIMITIVE:switch(base){case PEACEFUL->PEACEFUL;case EASY->EASY;case NORMAL->NORMAL;case HARD->HARD;};}
    }
    public static final GameRule<Boolean> RULE=GameRuleBuilder.forBoolean(true).category(GameRuleCategory.MOBS)
        .buildAndRegister(Identifier.parse("primitive_survival:primitive_difficulty"));
    private static final Map<MinecraftServer,Choice> READY=new WeakHashMap<>();
    private static final Set<MinecraftServer> CHANGING=Collections.newSetFromMap(new IdentityHashMap<>());
    public static boolean active(ServerLevel level){return level.getDifficulty()==Difficulty.NORMAL&&level.getServer().getGameRules().get(RULE);}
    public static Choice choice(MinecraftServer server){return Choice.of(server.getWorldData().getDifficulty(),server.getGameRules().get(RULE));}
    public static boolean canChange(ServerPlayer player){var s=player.level().getServer();return !s.getWorldData().isDifficultyLocked()&&!s.getWorldData().isHardcore()&&(s.isSingleplayerOwner(player.nameAndId())||player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));}
    public static boolean set(MinecraftServer server,Choice choice){
        if(server.getWorldData().isDifficultyLocked()||server.getWorldData().isHardcore())return false;
        CHANGING.add(server);
        try {server.setDifficulty(choice.base,true);server.getGameRules().set(RULE,choice==Choice.PRIMITIVE,server);}
        finally {CHANGING.remove(server);}
        sync(server);return true;
    }
    /** Native commands and packets continue to select the four ordinary difficulties. */
    public static void nativeChanged(MinecraftServer server){
        if(!READY.containsKey(server)||CHANGING.contains(server))return;
        server.getGameRules().set(RULE,false,server);sync(server);
    }
    private static void send(ServerPlayer player){if(ServerPlayNetworking.canSend(player,DifficultyPayloads.State.TYPE))ServerPlayNetworking.send(player,new DifficultyPayloads.State(choice(player.level().getServer()).ordinal()));}
    private static void sync(MinecraftServer server){READY.put(server,choice(server));server.getPlayerList().getPlayers().forEach(PrimitiveDifficulty::send);}
    public static void initialize(){
        PayloadTypeRegistry.serverboundPlay().register(DifficultyPayloads.Select.TYPE,DifficultyPayloads.Select.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(DifficultyPayloads.State.TYPE,DifficultyPayloads.State.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DifficultyPayloads.Select.TYPE,(payload,context)->{
            int value=payload.value();if(value>=0&&value<Choice.values().length&&canChange(context.player()))set(context.player().level().getServer(),Choice.values()[value]);else send(context.player());
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server->{
            READY.put(server,choice(server));
            // The launcher's former default was Peaceful. Migrate that default once; an
            // explicit vanilla selection writes RULE=false and is retained on later runs.
            if(dev.primitivesurvival.TestingRules.testProfile()&&server.getGameRules().get(RULE)&&server.getWorldData().getDifficulty()==Difficulty.PEACEFUL)set(server,Choice.PRIMITIVE);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{READY.remove(server);CHANGING.remove(server);});
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->send(handler.player));
        ServerTickEvents.END_SERVER_TICK.register(server->{if(READY.containsKey(server)&&READY.get(server)!=choice(server))sync(server);});
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment)->dispatcher.register(Commands.literal("difficulty")
            .requires(source->source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
            .executes(ctx->{var selected=choice(ctx.getSource().getServer());ctx.getSource().sendSuccess(()->Component.translatable("commands.difficulty.query",selected.label()),false);return selected.base.getId();})
            .then(Commands.literal("primitive").executes(ctx->{
                if(!set(ctx.getSource().getServer(),Choice.PRIMITIVE)){ctx.getSource().sendFailure(Component.translatable("primitive.difficulty.locked"));return 0;}
                ctx.getSource().sendSuccess(()->Component.translatable("commands.difficulty.success",Choice.PRIMITIVE.label()),true);return 1;
            }))));
    }
}
