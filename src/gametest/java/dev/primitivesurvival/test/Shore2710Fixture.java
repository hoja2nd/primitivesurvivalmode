package dev.primitivesurvival.test;

import com.google.gson.*;
import java.nio.file.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.Property;

/** Only terrain from a stable, read-only region snapshot; never opens the player's world. */
final class Shore2710Fixture {
    @SuppressWarnings({"unchecked","rawtypes"}) private static BlockState state(JsonArray row){var s=BuiltInRegistries.BLOCK.getValue(Identifier.parse(row.get(3).getAsString())).defaultBlockState();for(var e:row.get(4).getAsJsonObject().entrySet()){Property p=s.getBlock().getStateDefinition().getProperty(e.getKey());if(p!=null)s=s.setValue(p,(Comparable)p.getValue(e.getValue().getAsString()).orElseThrow());}return s;}
    static void load(ServerLevel w){try{
        var data=JsonParser.parseString(Files.readString(Path.of("C:/Projects/PrimitiveSurvival/.local/shore2710.json"))).getAsJsonObject();
        for(int x=-48;x<48;x++)for(int z=-16;z<64;z++)w.setBlock(new BlockPos(x,57,z),Blocks.STONE.defaultBlockState(),2);
        for(var entry:data.getAsJsonArray("blocks")){var r=entry.getAsJsonArray();w.setBlock(new BlockPos(r.get(0).getAsInt(),r.get(1).getAsInt(),r.get(2).getAsInt()),state(r),2);}
    }catch(Exception e){throw new AssertionError(e);}}
}
