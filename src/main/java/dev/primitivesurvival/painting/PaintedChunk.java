package dev.primitivesurvival.painting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;

/** Absent attachment means no painted pixels and adds nothing to a normal chunk's save. */
public record PaintedChunk(Map<String,Face> faces) {
    public record Face(String block,List<Integer> pixels){
        public Face{pixels=List.copyOf(pixels);if(pixels.size()!=256)throw new IllegalArgumentException("16x16 paint face");}
        public static final Codec<Face> CODEC=RecordCodecBuilder.create(i->i.group(Codec.STRING.fieldOf("block").forGetter(Face::block),Codec.intRange(-1,0xffffff).listOf(256,256).fieldOf("pixels").forGetter(Face::pixels)).apply(i,Face::new));
        public boolean empty(){return pixels.stream().allMatch(p->p<0);}
    }
    public static final Codec<PaintedChunk> CODEC=Codec.unboundedMap(Codec.STRING,Face.CODEC).xmap(PaintedChunk::new,PaintedChunk::faces);
    public PaintedChunk{faces=Map.copyOf(faces);}
    public static final PaintedChunk EMPTY=new PaintedChunk(Map.of());
    public static List<Integer> blank(){return new ArrayList<>(Collections.nCopies(256,-1));}
    public static String key(net.minecraft.core.BlockPos pos,net.minecraft.core.Direction face){return pos.asLong()+"/"+face.ordinal();}
}
