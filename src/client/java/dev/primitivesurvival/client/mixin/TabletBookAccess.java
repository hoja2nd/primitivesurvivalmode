package dev.primitivesurvival.client.mixin;
import java.util.List;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(BookEditScreen.class)
public interface TabletBookAccess {
    @Accessor("pages") List<String> primitive$tabletPages();
    @Accessor("currentPage") int primitive$tabletPage();
    @Accessor("page") MultiLineEditBox primitive$tabletEditor();
    @Accessor("page") void primitive$tabletEditor(MultiLineEditBox editor);
    @Accessor("forwardButton") PageButton primitive$tabletForward();
    @Accessor("backButton") PageButton primitive$tabletBack();
}
