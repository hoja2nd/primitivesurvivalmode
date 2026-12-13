package dev.primitivesurvival.tribes;

import com.mojang.serialization.MapCodec;
import java.util.*;
import net.fabricmc.fabric.api.biome.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.Feature;

public final class Tribes {
    public static final Map<String,EntityType<TribeNpc>> TYPES=new LinkedHashMap<>();
    public static final Map<String,net.minecraft.world.item.Item> EGGS=new LinkedHashMap<>();
    private static final Map<net.minecraft.server.level.ServerLevel,Set<BlockPos>> OLD_CANDIDATES=new IdentityHashMap<>();
    public static void initialize(){
        TribeData.initialize();RoamingTraders.initialize();CampStandard.initialize();TribeTrade.initialize();CampStructure.initialize();CampLivestock.initialize();CampLife.initialize();MercenaryRecall.initialize();
        for(String name:new String[]{"tribe_guard","tribe_hunter","tribe_warrior","tribesman","neanderthal","pale_tribesman"}){
            var id=Identifier.parse("primitive_survival:"+name);boolean barbarian=name.equals("neanderthal");
            var type=Registry.register(BuiltInRegistries.ENTITY_TYPE,id,EntityType.Builder.of(TribeNpc::new,MobCategory.MISC).sized(barbarian?.78F:.6F,barbarian?1.65F:name.equals("pale_tribesman")?EntityTypes.VINDICATOR.getDimensions().height():1.8F).clientTrackingRange(8).build(ResourceKey.create(Registries.ENTITY_TYPE,id)));
            TYPES.put(name,type);FabricDefaultAttributeRegistry.register(type,Mob.createMobAttributes().add(Attributes.MAX_HEALTH,barbarian?30:24).add(Attributes.MOVEMENT_SPEED,.25).add(Attributes.ATTACK_DAMAGE,barbarian?3:2).add(Attributes.ATTACK_SPEED,4).add(Attributes.KNOCKBACK_RESISTANCE,barbarian?.35:0).add(Attributes.FOLLOW_RANGE,60));
            if(name.equals("tribesman")||name.equals("pale_tribesman")||barbarian){var egg=Identifier.parse("primitive_survival:"+name+"_spawn_egg");EGGS.put(name,Registry.register(BuiltInRegistries.ITEM,egg,new net.minecraft.world.item.SpawnEggItem(new net.minecraft.world.item.Item.Properties().setId(ResourceKey.create(Registries.ITEM,egg)).spawnEgg(type))));}
        }
        // The old feature/type IDs stay parsable. They no longer create camps or living enemies.
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Identifier.parse("primitive_survival:tribal_camp"),CampFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Identifier.parse("primitive_survival:beta_camp"),BetaCampFeature.CODEC);
        // Old feature IDs remain readable; new settlements use native multi-chunk structure pieces.
        ServerEntityEvents.ENTITY_LOAD.register((entity,world)->{
            if(entity instanceof TribeNpc old&&old.legacy()){removeLegacyCamp(world,old.getHomePosition().offset(0,0,-2));old.discard();}
            else if(entity instanceof TribeNpc npc){CampLife.invalidateRoster(world,npc.campId());npc.prepareEquipment();if(npc.hired())MercenaryRoster.get(world).remember(npc,world);}
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity,world)->{
            if (!(entity instanceof TribeNpc npc)) return;
            CampLife.invalidateRoster(world,npc.campId());
            if (!npc.hired()) return;
            var roster = MercenaryRoster.get(world);
            if (entity.getRemovalReason() != null && entity.getRemovalReason().shouldDestroy()) roster.release(npc.getUUID());
            else if (npc.isAlive()) roster.remember(npc,world);
        });
        // Old camps always occupied the center of one chunk. This also retires intact camps
        // whose defenders were already killed, without searching terrain or requesting chunks.
        ServerChunkEvents.CHUNK_LOAD.register((world,chunk,loaded)->{
            int roof=chunk.getHeight(Heightmap.Types.WORLD_SURFACE,8,8);var center=new BlockPos(chunk.getPos().getMinBlockX()+8,roof-3,chunk.getPos().getMinBlockZ()+8);
            if(chunk.getBlockState(center.above(3)).is(Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.BROWN)))OLD_CANDIDATES.computeIfAbsent(world,k->new HashSet<>()).add(center);
        });
        ServerTickEvents.END_LEVEL_TICK.register(world->{var pending=OLD_CANDIDATES.remove(world);if(pending!=null)pending.forEach(center->removeLegacyCamp(world,center));});
        ServerLifecycleEvents.SERVER_STOPPED.register(server->OLD_CANDIDATES.clear());
    }
    public static boolean fantasySpawnAllowed(EntityType<?> type,EntitySpawnReason reason){return !(type.getCategory()==MobCategory.MONSTER&&BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals("minecraft")&&(reason==EntitySpawnReason.NATURAL||reason==EntitySpawnReason.CHUNK_GENERATION));}
    /** Match the entire exact old footprint before deleting any block; edited/player-built structures survive. */
    public static boolean removeLegacyCamp(net.minecraft.server.level.ServerLevel world,BlockPos center){
        var expected=new LinkedHashMap<BlockPos,Block>();
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
            expected.put(center.offset(dx,3,dz),Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.BROWN));
            if(Math.abs(dx)==2||Math.abs(dz)==2)for(int dy=0;dy<3;dy++){if(dz==2&&dx==0&&dy<2)continue;expected.put(center.offset(dx,dy,dz),Math.abs(dx)==2&&Math.abs(dz)==2?Blocks.OAK_LOG:Blocks.OAK_PLANKS);}
        }
        expected.put(center.offset(3,0,0),Blocks.CAMPFIRE);
        if(expected.entrySet().stream().anyMatch(e->!world.hasChunkAt(e.getKey())||!world.getBlockState(e.getKey()).is(e.getValue())))return false;
        expected.keySet().forEach(p->world.setBlock(p,Blocks.AIR.defaultBlockState(),2));return true;
    }
    public static final class CampFeature implements Feature {
        public static final MapCodec<CampFeature> CODEC=MapCodec.unit(new CampFeature());
        @Override public MapCodec<? extends Feature> codec(){return CODEC;}
        @Override public boolean place(WorldGenLevel w,ChunkGenerator g,RandomSource r,BlockPos p){return false;}
    }
}
