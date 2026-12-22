package dev.primitivesurvival.difficulty;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.storage.WorldData;
import net.minecraft.world.level.Level;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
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
        ANCIENT(Difficulty.NORMAL), PRIMITIVE(Difficulty.NORMAL), PEACEFUL(Difficulty.PEACEFUL), EASY(Difficulty.EASY), NORMAL(Difficulty.NORMAL), HARD(Difficulty.HARD);
        // Keep every saved name and network ordinal, but expose only these on creation.
        public static final java.util.List<Choice> NEW_WORLD = java.util.List.of(ANCIENT, PRIMITIVE);
        public static Choice founding(Choice choice){return choice.custom()?choice:ANCIENT;}
        public final Difficulty base;
        Choice(Difficulty base){this.base=base;}
        public boolean custom(){return this==ANCIENT||this==PRIMITIVE;}
        private String key(){return this==PRIMITIVE?"primitive.difficulty":"ancient.difficulty";}
        public Component label(){return custom()?Component.translatable(key()+".name"):base.getDisplayName();}
        public Component info(){return custom()?Component.translatable(key()+".info"):base.getInfo();}
        public static Choice of(Difficulty base,boolean custom){
            return custom && base==Difficulty.NORMAL ? ANCIENT : valueOf(base.name());
        }
    }

    public enum Era { ANCIENT, PRIMITIVE }
    public record Profile(Era era,Choice choice){
        public static Profile initial(Choice choice){
            return new Profile(choice==Choice.PRIMITIVE?Era.PRIMITIVE:Era.ANCIENT,choice);
        }
    }
    public interface WorldProfile {
        Profile primitive$profile();
        void primitive$initialize(Profile profile);
    }
    public interface InitialChoice { Choice primitive$initial(); }

    // Read the old rule once when importing a world without a profile. Changing it cannot unlock a world.
    public static final GameRule<Boolean> RULE=GameRuleBuilder.forBoolean(true).category(GameRuleCategory.MOBS)
        .buildAndRegister(Identifier.parse("primitive_survival:primitive_difficulty"));

    public static void lockNew(WorldData data,Choice selected){
        ((WorldProfile)data).primitive$initialize(Profile.initial(Choice.founding(selected)));
    }
    public static void importLegacy(WorldData data,Choice selected){
        var world=(WorldProfile)data;
        if(world.primitive$profile()!=null)return;
        var base=data.isHardcore()?Difficulty.HARD:data.getDifficulty();
        world.primitive$initialize(Profile.initial(base==selected.base?selected:Choice.of(base,false)));
    }
    public static Profile profile(MinecraftServer server){
        return ((WorldProfile)server.getWorldData()).primitive$profile();
    }
    public static boolean active(ServerLevel level){return choice(level.getServer()).custom();}
    public static Choice choice(MinecraftServer server){return profile(server).choice();}
    public static boolean realistic(LevelAccessor level){
        if(level instanceof Level world && world.isClientSide())return clientRealistic();
        var server=level.getServer();
        return server!=null && profile(server).era()==Era.PRIMITIVE;
    }
    // Only client screens and client levels use this mirror. Generation always reads its own WorldData.
    private static volatile Era clientEra=Era.ANCIENT;
    public static void clientEra(Era era){clientEra=era;}
    public static boolean clientRealistic(){return clientEra==Era.PRIMITIVE;}
    private static void send(ServerPlayer player){
        if(ServerPlayNetworking.canSend(player,DifficultyPayloads.State.TYPE)){
            var profile=profile(player.level().getServer());
            ServerPlayNetworking.send(player,new DifficultyPayloads.State(profile.choice().ordinal(),profile.era()));
        }
    }
    public static int locked(net.minecraft.commands.CommandSourceStack source){
        source.sendFailure(Component.translatable("primitive.difficulty.locked"));
        return 0;
    }
    public static void initialize(){
        PayloadTypeRegistry.serverboundPlay().register(DifficultyPayloads.Select.TYPE,DifficultyPayloads.Select.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(DifficultyPayloads.State.TYPE,DifficultyPayloads.State.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DifficultyPayloads.Select.TYPE,(payload,context)->send(context.player()));
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->send(handler.player));
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment)->dispatcher.register(Commands.literal("difficulty")
            .requires(source->source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
            .executes(ctx->{var selected=choice(ctx.getSource().getServer());ctx.getSource().sendSuccess(()->Component.translatable("commands.difficulty.query",selected.label()),false);return selected.base.getId();})
            .then(Commands.literal("primitive").executes(ctx->locked(ctx.getSource())))
            .then(Commands.literal("ancient").executes(ctx->locked(ctx.getSource())))));
    }
}
