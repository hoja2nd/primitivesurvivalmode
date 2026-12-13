package dev.primitivesurvival.client;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.DecoratedPotRenderer;
import net.minecraft.client.renderer.special.*;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.PotDecorations;
/** The actual vanilla pot renderer/model/UVs; only its two blank-pot sprites are recolored. */
public final class UnfiredLargePotRenderer {
    public static final SpriteId BASE=Sheets.DECORATED_POT_MAPPER.apply(Identifier.parse("primitive_survival:unfired_large_pot_base"));
    public static final SpriteId SIDE=Sheets.DECORATED_POT_MAPPER.apply(Identifier.parse("primitive_survival:unfired_large_pot_side"));
    public record Unbaked() implements SpecialModelRenderer.Unbaked<PotDecorations> {
        public static final MapCodec<Unbaked> CODEC=MapCodec.unit(new Unbaked());
        @Override public MapCodec<Unbaked> type(){return CODEC;}
        @Override public DecoratedPotSpecialRenderer bake(SpecialModelRenderer.BakingContext context){return new DecoratedPotSpecialRenderer(new DecoratedPotRenderer(context.entityModelSet(),id->context.sprites().get(id.equals(Sheets.DECORATED_POT_BASE)?BASE:id.equals(Sheets.DECORATED_POT_SIDE)?SIDE:id)));}
    }
}
