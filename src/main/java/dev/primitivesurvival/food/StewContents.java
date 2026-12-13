package dev.primitivesurvival.food;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.primitivesurvival.brewing.HerbalDose;
import java.util.*;
import net.minecraft.resources.Identifier;

/** One bounded, immutable recipe snapshot; a reload cannot change already prepared food. */
public record StewContents(List<Part> ingredients,int nutrition,float saturation,HerbalDose herbs,List<Risk> risks,boolean cooked) {
    public record Part(String item,int count){
        public static final Codec<Part> CODEC=RecordCodecBuilder.create(i->i.group(Codec.STRING.fieldOf("item").forGetter(Part::item),Codec.intRange(1,8).fieldOf("count").forGetter(Part::count)).apply(i,Part::new));
    }
    public record Risk(float probability,List<HerbalDose.Effect> effects){
        public Risk{effects=List.copyOf(effects);}
        public static final Codec<Risk> CODEC=RecordCodecBuilder.create(i->i.group(Codec.floatRange(0,1).fieldOf("probability").forGetter(Risk::probability),HerbalDose.Effect.CODEC.listOf().fieldOf("effects").forGetter(Risk::effects)).apply(i,Risk::new));
    }
    public StewContents{ingredients=List.copyOf(ingredients);risks=List.copyOf(risks);}
    public static final Codec<StewContents> CODEC=RecordCodecBuilder.<StewContents>create(i->i.group(
        Part.CODEC.listOf().fieldOf("ingredients").forGetter(StewContents::ingredients),Codec.intRange(0,20).fieldOf("nutrition").forGetter(StewContents::nutrition),
        Codec.floatRange(0,20).fieldOf("saturation").forGetter(StewContents::saturation),HerbalDose.CODEC.fieldOf("herbs").forGetter(StewContents::herbs),
        Risk.CODEC.listOf().fieldOf("risks").forGetter(StewContents::risks),Codec.BOOL.fieldOf("cooked").forGetter(StewContents::cooked)).apply(i,StewContents::new))
        .validate(v->{
            int count=0;String previous="";
            for(var p:v.ingredients){if(Identifier.tryParse(p.item)==null||p.item.compareTo(previous)<=0)return DataResult.error(()->"Stew ingredients must be canonical unique identifiers");previous=p.item;count+=p.count;}
            if(count<1||count>8||v.risks.size()>64||v.risks.stream().anyMatch(r->r.effects.isEmpty()||r.effects.size()>8))return DataResult.error(()->"Stew supports one to eight ingredients and bounded risks");
            return DataResult.success(v);
        });
    public int portions(){return ingredients.stream().mapToInt(Part::count).sum();}
    public StewContents heated(){return new StewContents(ingredients,nutrition,saturation,herbs,risks,true);}
}
