package dev.primitivesurvival.dimensions;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class EndIslands {
    // Both the native island noise and biome sampler measure squared distance in chunks.
    public static final long CENTRAL_RADIUS_SQUARED=12L*12L;
    public static final ChunkPos CITY=new ChunkPos(-3,0);
    private EndIslands() {}

    /** Start a normal, persistent city west of the exit. The usual reference and placement passes
     *  handle chunk boundaries, Endermen, loot and era restrictions just like the outer cities. */
    public static void startCity(ChunkGenerator generator,RegistryAccess registries,ChunkGeneratorStructureState state,
            ChunkAccess chunk,StructureTemplateManager templates) {
        var city=registries.lookupOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.END_CITY).value();
        var existing=chunk.getStartForStructure(city);
        if(existing!=null && existing.isValid())return;
        int x=CITY.getBlockX(7),z=CITY.getBlockZ(7);
        int y=generator.getBaseHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,chunk,state.randomState())-1;
        if(y<=chunk.getMinY())return;
        var base=new BlockPos(x,y,z);
        var random=RandomSource.create(state.getLevelSeed() ^ 0x45D1C17AL);
        List<StructurePiece> best=List.of();
        for(int attempt=0;attempt<24;attempt++) {
            var pieces=new ArrayList<StructurePiece>();
            EndCityPieces.startHouseTower(templates,base,Rotation.getRandom(random),pieces,random);
            // Leave the podium, arrival platform and the east-west approach open.
            if(pieces.stream().anyMatch(piece->piece.getBoundingBox().intersects(-14,-14,112,14)))continue;
            if(pieces.size()>best.size())best=pieces;
            if(best.size()>=24)break;
        }
        if(!best.isEmpty())chunk.setStartForStructure(city,new StructureStart(city,CITY,0,new PiecesContainer(best)));
    }
}
