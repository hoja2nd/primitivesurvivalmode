package dev.primitivesurvival.difficulty;

import dev.primitivesurvival.ModComponents;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;

/** Availability only. No ID, saved inventory or shared registry is rewritten. */
public final class EraContent {
    private static final Set<String> EXOTIC=Set.of(
        "netherrack","soul_sand","soul_soil","soul_fire","ancient_debris","ghast_tear","magma_cream","magma_block",
        "glowstone","glowstone_dust","shroomlight","crying_obsidian","respawn_anchor","lodestone","recovery_compass",
        "ender_pearl","ender_eye","ender_chest","end_rod","end_crystal","dragon_head","dragon_egg","dragon_breath",
        "elytra","wither_rose","conduit","heart_of_the_sea","beacon","enchanted_book","enchanting_table","experience_bottle",
        "brewing_stand","potion","splash_potion","lingering_potion","tipped_arrow","totem_of_undying","fire_charge",
        "deepslate_redstone_ore","repeater","comparator","dried_ghast","happy_ghast_spawn_egg","zombified_piglin_spawn_egg",
        "ender_dragon_spawn_egg","piglin_banner_pattern","allay_spawn_egg","sniffer_spawn_egg","sniffer_egg","music_disc_pigstep","music_disc_tears",
        "weeping_vines","twisting_vines","glow_ink_sac","glow_squid_spawn_egg","glow_item_frame");
    private static final String[] PREFIXES={"netherite_","nether_wart","nether_brick","red_nether_brick","chiseled_nether_brick",
        "cracked_nether_brick","nether_sprouts","nether_gold_","nether_quartz_","nether_star","redstone","blaze_","soul_",
        "end_stone","end_portal","end_gateway","chorus_","popped_chorus_","purpur_","shulker","crimson_","warped_",
        "stripped_warped_","stripped_crimson_","piglin_","ghast_","magma_cube_","enderman_","endermite_",
        "strider_","hoglin_","zoglin_","wither_","sculk","enchanted_golden_","ominous_","breeze_","wind_charge"};
    public static boolean hidden(Identifier id){
        String path=id.getPath();
        if(id.getNamespace().equals("primitive_survival"))
            return path.contains("netherite")||path.endsWith("nether_flask")||path.contains("nether_wart")
                ||path.equals("portal_flame")||path.contains("crimson_")||path.contains("warped_");
        if(!id.getNamespace().equals("minecraft"))return false;
        if(EXOTIC.contains(path)||path.endsWith("_shulker_box")||path.endsWith("_harness"))return true;
        for(String prefix:PREFIXES)if(path.startsWith(prefix))return true;
        return false;
    }
    public static boolean hidden(ItemStack stack){
        if(stack.isEmpty())return false;
        if(stack.isEnchanted())return true;
        if(stack.getItem() instanceof net.minecraft.world.item.SpawnEggItem){
            var type=net.minecraft.world.item.SpawnEggItem.getType(stack);
            if(type!=null && type.getCategory()==net.minecraft.world.entity.MobCategory.MONSTER
                    && BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals("minecraft"))return true;
        }
        if(hidden(BuiltInRegistries.ITEM.getKey(stack.getItem())))return true;
        if("nether_flask".equals(stack.get(ModComponents.TABLET_LESSON)))return true;
        var dose=stack.get(ModComponents.HERBAL_DOSE);
        return dose!=null&&dose.herbs().contains("nether_wart");
    }
    public static boolean denied(LevelAccessor level,ItemStack stack){
        return PrimitiveDifficulty.realistic(level)&&hidden(stack);
    }
    public static void initialize(){
        // Also cover a player who returns to survival after an administrator visit or a respawn.
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(!PrimitiveDifficulty.realistic(server.overworld()))return;
            for(var player:server.getPlayerList().getPlayers()){
                var dimension=player.level().dimension();
                if((dimension!=Level.NETHER && dimension!=Level.END)||player.isCreative()||player.isSpectator()||!player.isAlive())continue;
                var home=server.overworld();
                var spawn=home.getRespawnData().pos();
                player.teleport(new TeleportTransition(home,Vec3.atBottomCenterOf(player.adjustSpawnLocation(home,spawn)),
                        Vec3.ZERO,0,0,TeleportTransition.DO_NOTHING));
            }
        });
        UseItemCallback.EVENT.register((player,level,hand)->denied(level,player.getItemInHand(hand))?InteractionResult.FAIL:InteractionResult.PASS);
        UseBlockCallback.EVENT.register((player,level,hand,hit)->{
            if(!PrimitiveDifficulty.realistic(level))return InteractionResult.PASS;
            var state=level.getBlockState(hit.getBlockPos());
            return hidden(player.getItemInHand(hand))||state.is(Blocks.END_PORTAL_FRAME)||state.is(Blocks.ENCHANTING_TABLE)
                ||state.is(Blocks.BREWING_STAND)||state.is(Blocks.ENDER_CHEST)?InteractionResult.FAIL:InteractionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player,level,hand,entity,hit)->denied(level,player.getItemInHand(hand))?InteractionResult.FAIL:InteractionResult.PASS);
    }
    private EraContent(){}
}
