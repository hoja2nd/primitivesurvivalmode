package dev.primitivesurvival.food;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.primitivesurvival.brewing.HerbalDose;
import java.util.*;
import net.minecraft.resources.Identifier;

/** Frozen nutrition and optional additions; zero additions represents plain dough. */
public record BreadContents(List<StewContents.Part> ingredients,int nutrition,float saturation,HerbalDose herbs) {
    public BreadContents{ingredients=List.copyOf(ingredients);}
    public static final Codec<BreadContents> CODEC=RecordCodecBuilder.<BreadContents>create(i->i.group(
        StewContents.Part.CODEC.listOf().fieldOf("ingredients").forGetter(BreadContents::ingredients),
        Codec.intRange(0,20).fieldOf("nutrition").forGetter(BreadContents::nutrition),
        Codec.floatRange(0,20).fieldOf("saturation").forGetter(BreadContents::saturation),
        HerbalDose.CODEC.fieldOf("herbs").forGetter(BreadContents::herbs)).apply(i,BreadContents::new))
        .validate(v->{int count=0;String previous="";for(var p:v.ingredients){
            if(Identifier.tryParse(p.item())==null||p.item().compareTo(previous)<=0)return DataResult.error(()->"Bread additions must use canonical unique identifiers");
            previous=p.item();count+=p.count();
        }return count>8?DataResult.error(()->"Bread supports at most eight additions"):DataResult.success(v);});
    public int portions(){return ingredients.stream().mapToInt(StewContents.Part::count).sum();}
}
