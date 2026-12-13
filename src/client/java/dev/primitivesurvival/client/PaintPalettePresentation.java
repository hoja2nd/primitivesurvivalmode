package dev.primitivesurvival.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.primitivesurvival.painting.*;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.client.color.item.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Both views read the existing container component, including empty slots and older saved palettes. */
public final class PaintPalettePresentation {
    public record WellTint(int index) implements ItemTintSource {
        public static final MapCodec<WellTint> CODEC=Codec.intRange(0,PaintBoxes.SIZE-1).fieldOf("index").xmap(WellTint::new,WellTint::index);
        @Override public int calculate(ItemStack stack,ClientLevel level,LivingEntity owner){
            var slot=stack.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).itemCopies().skip(index).findFirst().orElse(ItemStack.EMPTY);
            var colour=Paints.colour(slot);return colour==null?0:0xff000000|colour.rgb();
        }
        @Override public MapCodec<WellTint> type(){return CODEC;}
    }
    public record Tooltip(PaintBoxes.Preview preview) implements ClientTooltipComponent {
        private static final Identifier SLOT=Identifier.withDefaultNamespace("container/bundle/slot_background");
        @Override public int getHeight(Font font){return 74;}
        @Override public int getWidth(Font font){return 72;}
        @Override public boolean showTooltipWithItemInHand(){return true;}
        @Override public void extractImage(Font font,int x,int y,int width,int height,GuiGraphicsExtractor graphics){
            int left=x+(width-72)/2;
            for(int i=0;i<PaintBoxes.SIZE;i++){
                int px=left+i%3*24,py=y+i/3*24;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED,SLOT,px,py,24,24);
                var paint=preview.paints().get(i);
                if(Paints.colour(paint)!=null){graphics.item(paint,px+4,py+4,i);graphics.itemDecorations(font,paint,px+4,py+4);}
            }
        }
    }
    /** Item cutout discards texture alpha before vertex tint: absent wells must have no geometry. */
    public record WellPresent(int index) implements net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty {
        public static final MapCodec<WellPresent> CODEC=Codec.intRange(0,PaintBoxes.SIZE-1).fieldOf("index").xmap(WellPresent::new,WellPresent::index);
        @Override public boolean get(ItemStack stack,ClientLevel level,LivingEntity owner,int seed,net.minecraft.world.item.ItemDisplayContext context){
            var slot=stack.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).itemCopies().skip(index).findFirst().orElse(ItemStack.EMPTY);
            return Paints.colour(slot)!=null;
        }
        @Override public MapCodec<WellPresent> type(){return CODEC;}
    }
    public static void initialize(){
        ItemTintSources.ID_MAPPER.put(PaintBoxes.id("palette_well"),WellTint.CODEC);
        net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties.ID_MAPPER.put(PaintBoxes.id("palette_well_present"),WellPresent.CODEC);
        ClientTooltipComponentCallback.EVENT.register(component->component instanceof PaintBoxes.Preview preview?new Tooltip(preview):null);
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack,context,flag,lines)->{
            if(stack.is(PaintBoxes.ITEM))lines.removeIf(line->line.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text&&
                (text.getKey().equals("item.container.item_count")||text.getKey().equals("item.container.more_items")));
        });
    }
    private PaintPalettePresentation(){}
}
