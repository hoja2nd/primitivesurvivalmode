package dev.primitivesurvival.client;

import dev.primitivesurvival.client.mixin.TabletBookAccess;
import dev.primitivesurvival.crafting.RecipeLessons;
import dev.primitivesurvival.records.ClayTablets;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.*;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;

public final class TabletScreens {
    private static final Identifier GOLD_TEXTURE=Identifier.parse("primitive_survival:textures/item/netherite_casting_tablet.png");
    private static final int GOLD_SCALE=7, GOLD_TOP=5;
    public static void initialize(){ClientTickEvents.END_CLIENT_TICK.register(client->{if(client.level!=null)ClayTablets.clientTime=client.level.getGameTime();});}
    public static void open(Player player,ItemStack stack,InteractionHand hand){Minecraft.getInstance().gui.setScreen(ClayTablets.locked(stack,player.level())||stack.getOrDefault(DataComponents.WRITABLE_BOOK_CONTENT,WritableBookContent.EMPTY).pages().size()>ClayTablets.MAX_PAGES?new Reader(stack):new Editor(player,stack,hand));}
    private static void background(GuiGraphicsExtractor graphics,int width,int height,ItemStack stack){
        graphics.fill(0,0,width,height,0x99000000);if(stack.is(ClayTablets.GOLD)){
            // Use the icon's full opaque bounds, including its rounded corners and lower bevel.
            int x=(width-23*GOLD_SCALE)/2;
            graphics.blit(RenderPipelines.GUI_TEXTURED,GOLD_TEXTURE,x,GOLD_TOP,4,2,
                23*GOLD_SCALE,28*GOLD_SCALE,23,28,32,32);
            // Cover only the icon's shorthand strokes with the gold writing surface.
            graphics.fill(x+5*GOLD_SCALE,GOLD_TOP+6*GOLD_SCALE,
                x+18*GOLD_SCALE,GOLD_TOP+20*GOLD_SCALE,0xFFDFA94A);
            return;
        }
        var texture=Identifier.parse("primitive_survival:textures/item/clay_tablet"+(ClayTablets.state(stack).fired()?"_fired":"")+".png");
        graphics.blit(RenderPipelines.GUI_TEXTURED,texture,(width-192)/2-16,-8,0,0,224,216,32,32,32,32);
        int left=(width-192)/2;graphics.fill(left+20,29,left+172,164,ClayTablets.state(stack).fired()?0xFFBC7C50:0xFFB0A48D);
    }
    private static void status(GuiGraphicsExtractor graphics,int width,ItemStack stack){
        int left=(width-192)/2;graphics.textRenderer().accept(left+38,18,Component.translatable("item.primitive_survival.clay_tablet").withColor(0x302D29).withoutShadow());
        var s=ClayTablets.state(stack);float progress=s.fired()?1F:(float)ClayTablets.elapsed(stack,ClayTablets.clientTime)/s.dryingTicks();graphics.fill(left+37,182,left+151,186,0xFF49453E);graphics.fill(left+38,183,left+38+Math.round(112*progress),185,0xFFD2C5AA);
        if(s.fired()||ClayTablets.locked(stack,ClayTablets.clientTime))graphics.textRenderer().accept(left+38,188,Component.translatable(s.fired()?"primitive.tablet.fired":"primitive.tablet.dry").withColor(0x302D29).withoutShadow());
    }
    public static final class Editor extends BookEditScreen {
        private final Player author;private final InteractionHand hand;private final int slot;private boolean dirty;private long changed,saved;
        Editor(Player author,ItemStack stack,InteractionHand hand){super(author,stack,hand,stack.getOrDefault(DataComponents.WRITABLE_BOOK_CONTENT,WritableBookContent.EMPTY));this.author=author;this.hand=hand;slot=hand==InteractionHand.MAIN_HAND?author.getInventory().getSelectedSlot():40;saved=author.level().getGameTime();}
        private ItemStack current(){return author.getInventory().getItem(slot);}
        @Override public Component getTitle(){return Component.translatable("item.primitive_survival.clay_tablet");}
        @Override protected void init(){
            super.init();for(var widget:List.copyOf(children()))if(widget instanceof Button button){if(button.getMessage().getString().equals(Component.translatable("book.signButton").getString()))removeWidget(button);else if(button.getMessage().equals(CommonComponents.GUI_DONE)){button.setX((width-button.getWidth())/2);button.setY(208);}}
            var access=(TabletBookAccess)(Object)this;removeWidget(access.primitive$tabletEditor());
            var editor=MultiLineEditBox.builder().setShowDecorations(false).setShowBackground(false).setTextShadow(false).setTextColor(0xFF302D29).setCursorColor(0xFF302D29).setX(width/2-76).setY(31).build(font,152,134,CommonComponents.EMPTY);
            editor.setCharacterLimit(WritableBookContent.PAGE_EDIT_LENGTH);editor.setLineLimit(14);editor.setValue(access.primitive$tabletPages().get(access.primitive$tabletPage()),true);access.primitive$tabletEditor(editor);addRenderableWidget(editor);
            access.primitive$tabletBack().setY(164);access.primitive$tabletForward().setY(164);
            editor.setValueListener(value->{var pages=access.primitive$tabletPages();int page=access.primitive$tabletPage();if(!pages.get(page).equals(value)){pages.set(page,value);dirty=true;changed=author.level().getGameTime();}});
        }
        private void flush(){
            if(!dirty||!ClayTablets.is(current())||ClayTablets.locked(current(),author.level())||Minecraft.getInstance().getConnection()==null)return;
            var pages=new ArrayList<>(((TabletBookAccess)(Object)this).primitive$tabletPages());while(!pages.isEmpty()&&pages.getLast().isEmpty())pages.removeLast();Minecraft.getInstance().getConnection().send(new ServerboundEditBookPacket(slot,pages,Optional.empty()));saved=author.level().getGameTime();dirty=false;
        }
        @Override public void tick(){
            super.tick();var stack=current();if(!ClayTablets.is(stack)){onClose();return;}long now=author.level().getGameTime();var s=ClayTablets.state(stack);
            if(ClayTablets.locked(stack,author.level())){Minecraft.getInstance().gui.setScreen(new Reader(stack));return;}
            if(dirty&&(now-changed>=20||now-saved>=100||s.started()>=0&&s.dryingTicks()-ClayTablets.elapsed(stack,now)<=5))flush();
        }
        @Override public void onClose(){flush();super.onClose();}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void extractBackground(GuiGraphicsExtractor graphics,int x,int y,float a){background(graphics,width,height,current());}
        @Override public void extractRenderState(GuiGraphicsExtractor graphics,int x,int y,float a){super.extractRenderState(graphics,x,y,a);status(graphics,width,current());}
    }
    public static final class Reader extends Screen {
        private final ItemStack stack;private final List<String> pages;private int page;
        private PageButton back,forward;
        Reader(ItemStack stack){super(Component.translatable("item.primitive_survival.clay_tablet"));this.stack=stack.copy();var saved=stack.getOrDefault(DataComponents.WRITABLE_BOOK_CONTENT,WritableBookContent.EMPTY).getPages(Minecraft.getInstance().isTextFilteringEnabled()).toList();
            if(stack.is(ClayTablets.GOLD)){
                pages=List.of(ClayTablets.goldPage(saved.isEmpty()?"":saved.getFirst()));
            }else if (RecipeLessons.onTablet(stack) != null) {
                pages = saved.isEmpty() ? List.of("") : saved.stream().map(Reader::inscriptionGrid).toList();
            }else if(ClayTablets.state(stack).glyphs()){
                // Old three-page archive records fit on two full tablets without losing any symbol.
                String symbols=String.join("",saved).replaceAll("\\s","");var out=new ArrayList<String>();for(int at=0;at<symbols.length();at+=ClayTablets.GLYPHS_PER_PAGE)out.add(symbols.substring(at,Math.min(symbols.length(),at+ClayTablets.GLYPHS_PER_PAGE)));pages=out.isEmpty()?List.of(""):List.copyOf(out);
            }else pages=saved.isEmpty()?List.of(""):saved;
        }
        private static String inscriptionGrid(String text) {
            var grid = new StringBuilder();
            text.lines().limit(ClayTablets.GLYPH_ROWS).forEach(line -> {
                int length = Math.min(ClayTablets.GLYPH_COLUMNS, line.length());
                grid.append(line, 0, length);
                grid.append(" ".repeat(ClayTablets.GLYPH_COLUMNS - length));
            });
            return grid.toString();
        }
        public int pageCount(){return pages.size();}
        @Override protected void init(){
            int left=(width-192)/2;back=addRenderableWidget(new PageButton(left+30,164,false,b->turn(-1),true));forward=addRenderableWidget(new PageButton(left+138,164,true,b->turn(1),true));addRenderableWidget(Button.builder(CommonComponents.GUI_DONE,b->onClose()).pos(width/2-49,208).width(98).build());turn(0);
        }
        private void turn(int step){page=Math.clamp(page+step,0,pages.size()-1);back.visible=page>0;forward.visible=page<pages.size()-1;}
        @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){switch(event.shortcutKey()){case 1073741899:turn(-1);return true;case 1073741902:turn(1);return true;default:return super.keyPressed(event);}}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void extractBackground(GuiGraphicsExtractor graphics,int x,int y,float a){background(graphics,width,height,stack);}
        @Override public void extractRenderState(GuiGraphicsExtractor graphics,int x,int y,float a){
            super.extractRenderState(graphics,x,y,a);
            if(stack.is(ClayTablets.GOLD)){
                var face=new FontDescription.Resource(Identifier.parse("primitive_survival:piglin"));
                String symbols=pages.getFirst();
                // Center the original 9 by 8 inscription in the recessed 17 by 20 texel field.
                var pose=graphics.pose();
                pose.pushMatrix();
                pose.translate(width/2f,GOLD_TOP+13*GOLD_SCALE);
                pose.scale(0.75f);
                for(int i=0;i<symbols.length();i++){
                    var glyph=Component.literal(symbols.substring(i,i+1)).withStyle(s->s.withFont(face).withColor(0x513519).withoutShadow());
                    graphics.textRenderer().accept(-ClayTablets.GOLD_COLUMNS*8+(i%ClayTablets.GOLD_COLUMNS)*16+(16-font.width(glyph))/2,
                        -80+(i/ClayTablets.GOLD_COLUMNS)*21,glyph);
                }
                pose.popMatrix();
                return;
            }
            status(graphics,width,stack);int left=width/2-72;
            graphics.textRenderer().accept(net.minecraft.client.gui.TextAlignment.RIGHT,width/2+60,18,Component.translatable("book.pageIndicator",page+1,pages.size()).withColor(0x302D29).withoutShadow());
            if(ClayTablets.state(stack).glyphs()){
                String symbols=pages.get(page);for(int i=0;i<symbols.length();i++){if(symbols.charAt(i)==' ')continue;var glyph=Component.literal(symbols.substring(i,i+1)).withStyle(s->s.withFont(new FontDescription.Resource(Identifier.parse("minecraft:alt"))).withColor(0x302D29).withoutShadow());graphics.textRenderer().accept(left+(i%ClayTablets.GLYPH_COLUMNS)*8+(8-font.width(glyph))/2,35+(i/ClayTablets.GLYPH_COLUMNS)*9,glyph);}
            }else{var lines=font.split(Component.literal(pages.get(page)).withColor(0x302D29).withoutShadow(),144);for(int i=0;i<Math.min(14,lines.size());i++)graphics.textRenderer().accept(left,35+i*9,lines.get(i));}
        }
    }
    private TabletScreens(){}
}
