package dev.primitivesurvival.client.appearance;

import dev.primitivesurvival.appearance.*;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** No inventory, entity pose, player data or world state is mutated by the preview. */
public final class AppearanceScreen extends Screen {
    private AppearanceProfile draft;
    private final Random random=new Random();
    private final List<Button> controls=new ArrayList<>();
    private final Map<String,Button> actions=new HashMap<>();
    private int left,top,panelWidth,panelHeight,rowHeight;
    private float rotation=0;
    private boolean waiting,error;
    public AppearanceScreen(AppearanceProfile profile){super(Component.translatable("primitive.appearance.title"));draft=profile;}
    public AppearanceProfile draft(){return draft;}
    public Button action(String key){return actions.get(key);}
    private Button button(String key,Component text,int x,int y,int w,int h,Runnable action){var b=addRenderableWidget(Button.builder(text,ignored->action.run()).bounds(x,y,w,h).build());controls.add(b);actions.put(key,b);return b;}
    private static Component tr(String suffix){return Component.translatable("primitive.appearance."+suffix);}
    private void cycle(int field,int step){draft=draft.with(field,AppearanceCatalog.cycle(field,draft.value(field),step));error=false;}
    @Override protected void init(){
        controls.clear();actions.clear();panelWidth=Math.min(490,width-12);panelHeight=Math.min(294,height-8);left=(width-panelWidth)/2;top=(height-panelHeight)/2;rowHeight=Math.min(32,(panelHeight-96)/AppearanceCatalog.EDITABLE_FIELDS);
        int rx=left+panelWidth/2+4,rw=panelWidth/2-14;
        for(int i=0;i<AppearanceCatalog.EDITABLE_FIELDS;i++){
            final int field=i;int y=top+42+i*rowHeight;
            button("previous_"+i,Component.literal("<"),rx+42,y,18,18,()->cycle(field,-1));
            button("next_"+i,Component.literal(">"),rx+rw-42,y,18,18,()->cycle(field,1));
            button("random_"+i,Component.literal("?"),rx+rw-20,y,20,18,()->{draft=draft.with(field,random.nextInt(AppearanceCatalog.count(field)));error=false;});
        }
        button("rotate_left",Component.literal("<"),left+12,top+panelHeight-58,28,20,()->rotation-=45);
        button("rotate_right",Component.literal(">"),left+panelWidth/2-40,top+panelHeight-58,28,20,()->rotation+=45);
        button("random_all",tr("random_all"),left+panelWidth/2-150,top+panelHeight-29,94,20,()->{draft=AppearanceCatalog.random(random);error=false;});
        button("cancel",tr("cancel"),left+panelWidth/2-50,top+panelHeight-29,94,20,this::onClose);
        button("confirm",tr("confirm"),left+panelWidth/2+50,top+panelHeight-29,100,20,()->{waiting=true;controls.forEach(b->b.active=false);ClientPlayNetworking.send(new AppearancePayloads.Submit(draft));});
        if(waiting)controls.forEach(b->b.active=false);
    }
    public void result(boolean accepted){if(accepted){minecraft.gui.setScreen(null);return;}waiting=false;error=true;controls.forEach(b->b.active=true);}
    @Override public void onClose(){if(!waiting)minecraft.gui.setScreen(null);}
    @Override public void removed(){super.removed();if(minecraft.getConnection()!=null&&ClientPlayNetworking.canSend(AppearancePayloads.Closed.TYPE))ClientPlayNetworking.send(new AppearancePayloads.Closed());}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xe8171d1c);g.fill(left,top,left+panelWidth,top+panelHeight,0xff303b35);g.outline(left,top,panelWidth,panelHeight,0xff8e9a7c);
        g.centeredText(font,title,width/2,top+9,0xffeee4c6);g.centeredText(font,tr(waiting?"saving":error?"error":"hint"),width/2,top+24,error?0xffff9990:0xffbfc8b7);
        int rx=left+panelWidth/2+4,rw=panelWidth/2-14;
        for(int i=0;i<AppearanceCatalog.EDITABLE_FIELDS;i++){
            int y=top+42+i*rowHeight;
            var label=Component.translatable("primitive.appearance.field."+AppearanceCatalog.FIELDS.get(i));
            var option=Component.translatable(AppearanceCatalog.key(i,draft.value(i)));
            g.text(font,label,rx,y+5,0xffaebba3,false);
            String text=option.getString();int room=rw-104;
            if(font.width(text)>room)text=font.plainSubstrByWidth(text,Math.max(6,room-6))+"…";
            g.centeredText(font,text,rx+(rw+18)/2,y+5,0xfff2e7cd);
            var tooltip=Tooltip.create(label.copy().append(": ").append(option));
            actions.get("previous_"+i).setTooltip(tooltip);actions.get("next_"+i).setTooltip(tooltip);
            actions.get("random_"+i).setTooltip(Tooltip.create(tr("random_part").copy().append(": ").append(label)));
        }
        int x1=left+9,y1=top+40,x2=left+panelWidth/2-9,y2=top+panelHeight-62;
        g.fill(x1,y1,x2,y2,0xff202a26);
        if(minecraft.player!=null){
            var renderer=(AvatarRenderer)minecraft.getEntityRenderDispatcher().getRenderer(minecraft.player);
            var state=(AvatarRenderState)renderer.createRenderState(minecraft.player,0);
            state.skin=AppearanceTextures.skin(draft,minecraft.player.getSkin());state.headEquipment=ItemStack.EMPTY;state.chestEquipment=ItemStack.EMPTY;state.legsEquipment=ItemStack.EMPTY;state.feetEquipment=ItemStack.EMPTY;
            state.rightHandItemState.clear();state.leftHandItemState.clear();state.rightHandItemStack=ItemStack.EMPTY;state.leftHandItemStack=ItemStack.EMPTY;
            state.rightArmPose=net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;state.leftArmPose=net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
            for(var arm:net.minecraft.world.entity.HumanoidArm.values())((dev.primitivesurvival.client.AtlatlVisualState)state).primitive$atlatlPose(arm,dev.primitivesurvival.client.AtlatlMotion.Pose.NONE);
            state.isUsingItem=false;state.isPassenger=false;state.isFallFlying=false;state.isVisuallySwimming=false;
            state.bodyRot=180;state.yRot=0;state.xRot=0;state.walkAnimationSpeed=0;state.walkAnimationPos=0;state.isCrouching=false;state.deathTime=0;state.showHat=true;state.showCape=false;
            var orientation=new Quaternionf().rotateZ((float)Math.PI).rotateY((float)Math.toRadians(rotation));
            g.entity(state,Math.min((y2-y1)/2.05f,70),new Vector3f(0,state.boundingBoxHeight/2,0),orientation,new Quaternionf(),x1,y1,x2,y2);
        }
        g.centeredText(font,tr("rotate"),left+panelWidth/4,top+panelHeight-53,0xffbfccb7);
        super.extractRenderState(g,mx,my,delta);
    }
}
