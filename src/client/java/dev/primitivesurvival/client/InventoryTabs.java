package dev.primitivesurvival.client;

import com.google.gson.JsonObject;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.furnace.FurnaceInventoryMenu;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

/** Side index tabs share the normal inventory's frame and never supply client item data. */
public final class InventoryTabs {
    private static Class<?> switchingTo;
    private static long switchUntil;
    private static double cursorX,cursorY;
    private static void beginSwitch(Class<?> target){
        var client=Minecraft.getInstance();switchingTo=target;switchUntil=System.nanoTime()+2_000_000_000L;
        cursorX=client.mouseHandler.xpos();cursorY=client.mouseHandler.ypos();
    }
    public static boolean preserveCursor(){return switchingTo!=null&&System.nanoTime()<switchUntil;}
    public static void finishSwitch(net.minecraft.client.gui.screens.Screen screen){
        if(switchingTo==null)return;
        var client=Minecraft.getInstance();
        if(preserveCursor()&&switchingTo.isInstance(screen)){
            com.mojang.blaze3d.platform.InputConstants.releaseMouse(client.getWindow(),cursorX,cursorY);
            client.mouseHandler.onMove(client.getWindow().handle(),cursorX,cursorY,0,0);
        }
        switchingTo=null;
    }
    public static void tick(){
        if(switchingTo!=null&&!preserveCursor()){
            switchingTo=null;var client=Minecraft.getInstance();if(client.gui.screen()==null)client.mouseHandler.grabMouse();
        }
    }
    public static final int WIDTH = 190, HEIGHT = 166;
    public static int bookWidth(int screenWidth) { return Math.max(80,Math.min(132,screenWidth-237)); }
    public static int left(int screenWidth) {
        int bookWidth=bookWidth(screenWidth);
        return (screenWidth-(bookWidth+18+4+WIDTH+25))/2+18+bookWidth+4;
    }
    public static void attach(AbstractContainerScreen<?> screen, boolean pouch) {
        var bounds = (ContainerScreenAccessor)screen;
        int x = bounds.primitive$getLeft() + WIDTH - 1, y = bounds.primitive$getTop() + 6;
        Screens.getWidgets(screen).add(new Tab(x, y, Component.translatable("primitive.inventory"), new ItemStack(Items.CHEST), () -> !pouch, () -> {
            if(pouch) { var client = Minecraft.getInstance();beginSwitch(InventoryScreen.class); client.player.closeContainer(); client.gui.setScreen(new InventoryScreen(client.player)); }
        }, screen));
        Screens.getWidgets(screen).add(new Tab(x, y + 29, Component.translatable("primitive.pouch"), new ItemStack(Items.BUNDLE), () -> pouch, () -> {
            var request = new JsonObject();
            if(depositCarried(screen)) return;
            else if(!pouch) {beginSwitch(MaterialPouchScreen.class);request.addProperty("open_pouch", true);}
            else return;
            InventoryRecipeBook.request(request);
        }, screen));
    }

    public static void attachFurnace(AbstractContainerScreen<? extends FurnaceInventoryMenu> screen, int inventoryY) {
        var menu = screen.getMenu();
        var bounds = (ContainerScreenAccessor) screen;
        int left = bounds.primitive$getLeft(), top = bounds.primitive$getTop();
        int tabX = left + WIDTH - 1;
        var widgets = Screens.getWidgets(screen);
        widgets.add(new Tab(tabX, top + 6, Component.translatable("primitive.inventory"), new ItemStack(Items.CHEST),
            () -> menu.inventoryView() == 0, () -> setFurnaceView(screen, 0), screen));
        widgets.add(new Tab(tabX, top + 35, Component.translatable("primitive.pouch"), new ItemStack(Items.BUNDLE),
            () -> menu.inventoryView() != 0, () -> { if (!depositCarried(screen) && menu.inventoryView() == 0) setFurnaceView(screen, 1); }, screen));
        for (int page = 1; page <= FurnaceInventoryMenu.POUCH_PAGES; page++) {
            int view = page;
            var button = Button.builder(Component.literal(Integer.toString(page)), b -> setFurnaceView(screen, view))
                .bounds(left + 148 + (page - 1) * 18, top + inventoryY - 18, 16, 13).build();
            button.visible = menu.inventoryView() != 0;
            button.active = menu.inventoryView() != page;
            widgets.add(button);
            ScreenEvents.afterTick(screen).register(s -> {
                button.visible = menu.inventoryView() != 0;
                button.active = menu.inventoryView() != view;
            });
        }
    }

    private static boolean depositCarried(AbstractContainerScreen<?> screen) {
        if (screen.getMenu().getCarried().isEmpty()) return false;
        ((ContainerScreenAccessor) screen).primitive$skipRelease(true);
        var request = new JsonObject();
        request.addProperty("deposit_pouch", true);
        request.addProperty("menu", screen.getMenu().containerId);
        InventoryRecipeBook.request(request);
        return true;
    }

    private static void setFurnaceView(AbstractContainerScreen<? extends FurnaceInventoryMenu> screen, int view) {
        ((ContainerScreenAccessor) screen).primitive$skipRelease(true);
        Minecraft.getInstance().gameMode.handleInventoryButtonClick(screen.getMenu().containerId, view);
    }

    private static final class Tab extends Button {
        private final ItemStack icon;
        private final BooleanSupplier selected;
        Tab(int x, int y, Component label, ItemStack icon, BooleanSupplier selected, Runnable action, AbstractContainerScreen<?> screen) {
            super(x, y, 25, 27, label, button -> { ((ContainerScreenAccessor)screen).primitive$skipRelease(true); action.run(); }, DEFAULT_NARRATION);
            this.icon = icon; this.selected = selected;
            setTooltip(Tooltip.create(label));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            InventoryRecipeBook.panel(g, getX(), getY(), getWidth(), getHeight());
            boolean current = selected.getAsBoolean();
            if(current || isHoveredOrFocused()) g.fill(getX() + 2, getY() + 2, getX() + 23, getY() + 25, current ? 0xFFE5D5A8 : 0xFFE1E1E1);
            g.item(icon, getX() + 4, getY() + 5);
        }
    }
}
