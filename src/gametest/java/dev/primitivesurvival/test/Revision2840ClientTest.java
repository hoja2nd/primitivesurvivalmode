package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;

/** Muted real game: rendered elbow/wrist, native bed paths/occupancy, overflow patrol and disk reopen. */
public final class Revision2840ClientTest implements FabricClientGameTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static Entity entity(net.minecraft.client.Minecraft mc,UUID id){return Revision2839ClientTest.clientEntity(mc,id);}
    static void shot(ClientGameTestContext c,String name){c.takeScreenshot("2840-"+name);}
    @SuppressWarnings({"unchecked","rawtypes"}) static void arms(net.minecraft.client.Minecraft mc,UUID id,HumanoidArm side,boolean torch){
        var mob=(Mob)entity(mc,id);var renderer=(net.minecraft.client.renderer.entity.LivingEntityRenderer)mc.getEntityRenderDispatcher().getRenderer(mob);var state=(HumanoidRenderState)renderer.createRenderState();renderer.extractRenderState(mob,state,0);var model=(HumanoidModel)renderer.getModel();model.setupAnim(state);var arm=side==HumanoidArm.LEFT?model.leftArm:model.rightArm;var upper=((ArmPartAccessor)(Object)arm).primitive$children().get("primitive_articulated_arm");
        if(torch){check(upper!=null&&upper.visible&&arm.skipDraw&&Math.abs(upper.getChild("elbow").xRot+(float)Math.PI/2)<.0001&&arm.xRot==0,"Actual NPC mesh has exactly a ninety-degree elbow, no straight-arm substitute: "+mob.getType()+" "+side+" "+mob.getMainHandItem()+" "+mob.getOffhandItem());var pose=new com.mojang.blaze3d.vertex.PoseStack();model.translateToHand(state,side,pose);var direction=pose.last().pose().transformDirection(new org.joml.Vector3f(0,1,0));check(Math.abs(direction.y)<.001&&Math.abs(direction.z+1)<.001,"The actual held-item wrist follows the forearm rotation");}
        else check(upper==null||!upper.visible&&!arm.skipDraw,"Day/empty hand restores the normal arm without a leftover elbow");
    }
    static List<UUID> mini(ServerPlayer p,String role,int x){
        var w=p.level();var home=new BlockPos(x,301,30);var id=UUID.randomUUID();String culture=role.equals("pale_tribesman")?"pale":role.equals("neanderthal")?"neanderthal":"woodland";
        for(int dx=-3;dx<=3;dx++)for(int z=27;z<=34;z++){
            w.setBlock(new BlockPos(x+dx,300,z),Blocks.SPRUCE_PLANKS.defaultBlockState(),2);w.setBlock(new BlockPos(x+dx,304,z),Blocks.SPRUCE_PLANKS.defaultBlockState(),2);
            if(Math.abs(dx)==3||z==27||z==34)for(int y=301;y<=303;y++)w.setBlock(new BlockPos(x+dx,y,z),Blocks.SPRUCE_PLANKS.defaultBlockState(),2);
        }
        for(int y=301;y<=302;y++)w.setBlock(new BlockPos(x,y,34),Blocks.AIR.defaultBlockState(),2);
        var door=Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.SOUTH);w.setBlock(new BlockPos(x,301,34),door.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER),3);w.setBlock(new BlockPos(x,302,34),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),3);
        var bed=dev.primitivesurvival.equipment.FiberBed.BLOCK.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH);w.setBlock(home.south(),bed.setValue(BedBlock.PART,BedPart.FOOT),3);w.setBlock(home,bed.setValue(BedBlock.PART,BedPart.HEAD),3);
        // Deliberately no new bed metadata: old home sites must discover the real existing bed.
        if(role.equals("pale_tribesman"))for(int dx=-8;dx<=8;dx++)for(int z=35;z<=43;z++)w.setBlock(new BlockPos(x+dx,305,z),Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true),2);
        var patrol=List.of(home.offset(-6,0,7),home.offset(6,0,7),home.offset(-6,0,11),home.offset(6,0,11));
        CampLedger.get(w).generated(id,w,home,culture,new CampSites(6,22,1,Map.of("home",List.of(home),"rest",List.of(home),"patrol",patrol),Map.of(),CampSites.Raid.EMPTY));
        var ids=new ArrayList<UUID>();for(int i=0;i<3;i++){var n=Tribes.TYPES.get(role).create(w,EntitySpawnReason.COMMAND);n.configure(id,culture,home,false);n.job(role.equals("neanderthal")?i==0?"leader":"warrior":"resident");n.setPos(x+i-1,301,37+i*2);w.addFreshEntity(n);ids.add(n.getUUID());}return ids;
    }
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");mc.options.fov().set(65);reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        var portraits=new ArrayList<UUID>();var camps=new ArrayList<List<UUID>>();TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("2840");ui.setName("NPC sleep and native pixels QA2840");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();for(int x=-30;x<=125;x++)for(int z=-10;z<=65;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(1.5,301,-2);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
                for(int i=0;i<4;i++){var type=i==0?Tribes.TYPES.get("tribesman"):i==1?Tribes.TYPES.get("pale_tribesman"):i==2?Tribes.TYPES.get("neanderthal"):EntityTypes.WANDERING_TRADER;var n=(Mob)type.create(p.level(),EntitySpawnReason.COMMAND);n.setNoAi(true);n.setPos(-3+i*3,301,5);n.setYRot(180);n.yBodyRot=n.yBodyRotO=180;n.setYHeadRot(180);p.level().addFreshEntity(n);n.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);n.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);n.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);n.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);portraits.add(n.getUUID());}
                int i=0;for(var wood:List.of(Blocks.OAK_LOG,Blocks.SPRUCE_LOG,dev.primitivesurvival.world.Geology.ROCKS.get("obsidian"))){if(i<2)p.level().setBlock(new BlockPos(-6+i*3,301,13),dev.primitivesurvival.world.LogTroughs.BY_LOG.get(wood).defaultBlockState(),3);i++;}
            });world.getConnection().waitForChunksRender();c.waitTicks(15);Revision2838ClientTest.aim(c,new Vec3(1,302,5));shot(c,"three-npc-native64-detail-front");server.accept(p->p.teleportTo(1,301,11));c.waitTicks(5);Revision2838ClientTest.aim(c,new Vec3(1,302,5));shot(c,"three-npc-back-seams");server.accept(p->p.teleportTo(11,301,4));c.waitTicks(5);Revision2838ClientTest.aim(c,new Vec3(2,302,5));shot(c,"three-npc-side-planes");
            server.accept(p->{p.teleportTo(0,304,18);int i=0;for(String wood:List.of("pine_log","willow_log","coca_log","tea_log","yew_log")){var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse("primitive_survival:"+wood));p.level().setBlock(new BlockPos(-6+i*3,301,13),dev.primitivesurvival.world.LogTroughs.BY_LOG.get(block).defaultBlockState(),3);i++;}});c.waitTicks(8);Revision2838ClientTest.aim(c,new Vec3(0,301.5,13));shot(c,"five-debarked-native16-growth-ring-ends");
            c.runOnClient(mc->{var profile=dev.primitivesurvival.appearance.AppearanceProfile.DEFAULT;var a=dev.primitivesurvival.client.appearance.AppearanceTextures.texture(profile,"woodland");var b=dev.primitivesurvival.client.appearance.AppearanceTextures.texture(profile,"woodland",true);check(!a.equals(b),"NPC detail cache cannot replace the preserved player/trader texture");});
            server.accept(p->{p.teleportTo(1,301,-1);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set midnight");});c.waitTicks(25);c.runOnClient(mc->{for(var id:portraits)arms(mc,id,HumanoidArm.LEFT,true);});Revision2838ClientTest.aim(c,new Vec3(1,302,5));shot(c,"all-four-left-torch-exact90-elbow");server.accept(p->p.teleportTo(11,301,5));c.waitTicks(4);Revision2838ClientTest.aim(c,new Vec3(2,302,5));shot(c,"left-torch-side-wrist-alignment");
            server.accept(p->{for(var id:portraits){var n=(Mob)p.level().getEntity(id);n.setLeftHanded(true);if(n instanceof TribeNpc t&&!t.barbarian())n.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));}});c.waitTicks(8);c.waitFor(mc->portraits.stream().allMatch(id->entity(mc,id) instanceof Mob n&&n.getMainArm()==HumanoidArm.LEFT&&dev.primitivesurvival.fire.Torches.is(n.getOffhandItem())));c.runOnClient(mc->{for(var id:portraits)arms(mc,id,HumanoidArm.RIGHT,true);});shot(c,"right-torch-and-armor-elbow");
            server.accept(p->{for(var id:portraits)((Mob)p.level().getEntity(id)).setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");});c.waitTicks(25);c.runOnClient(mc->{for(var id:portraits)arms(mc,id,HumanoidArm.LEFT,false);});shot(c,"daytime-normal-arm-restored");
            server.accept(p->{camps.add(mini(p,"tribesman",0));camps.add(mini(p,"pale_tribesman",55));camps.add(mini(p,"neanderthal",110));p.teleportTo(55,306,41);p.getAbilities().flying=true;p.onUpdateAbilities();p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set midnight");});c.waitTicks(300);
            server.accept(p->{for(var camp:camps){var members=camp.stream().map(id->(TribeNpc)p.level().getEntity(id)).toList();PrimitiveSurvival.LOGGER.info("REVISION2840_SLEEP_PROBE {}",members.stream().map(n->n.role()+":"+n.behavior+":"+n.position()+":"+n.destination+":"+n.isSleeping()).toList());check(members.stream().filter(LivingEntity::isSleeping).count()==1,"Each of three cultures walks to and occupies exactly its one real bed");check(members.stream().filter(n->!n.isSleeping()).allMatch(n->n.behavior.equals("night_patrol")&&n.getZ()>34),"Two remaining residents patrol outside each room");check(members.stream().filter(LivingEntity::isSleeping).noneMatch(n->dev.primitivesurvival.fire.Torches.is(n.getOffhandItem())),"Sleeping torches are stowed");}});
            for(int i=0;i<3;i++){final int x=i*55;server.accept(p->p.teleportTo(x+2,302,32));c.waitTicks(6);Revision2838ClientTest.aim(c,new Vec3(x+.5,301.6,30.5));shot(c,"culture"+i+"-actual-native-bed-sleep");server.accept(p->p.teleportTo(x,305,42));c.waitTicks(6);Revision2838ClientTest.aim(c,new Vec3(x,302,37));shot(c,"culture"+i+"-remaining-residents-outside-patrol");}
            server.accept(p->p.teleportTo(55,306,41));save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(20);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(var camp:camps)check(camp.stream().map(id->(TribeNpc)p.level().getEntity(id)).filter(LivingEntity::isSleeping).count()==1,"Actual disk reopen preserves one bed occupant per camp");});shot(c,"disk-reopen-native-sleeping-beds");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var n=camps.get(1).stream().map(id->(TribeNpc)p.level().getEntity(id)).filter(LivingEntity::isSleeping).findFirst().orElseThrow();var enemy=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);enemy.setNoAi(true);enemy.setPos(n.position().add(8,0,0));p.level().addFreshEntity(enemy);n.setTarget(enemy);check(!n.isSleeping()&&!p.level().getBlockState(new BlockPos(55,301,30)).getValue(BedBlock.OCCUPIED),"Targeting wakes and releases the native bed immediately");n.setTarget(null);enemy.discard();p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");});c.waitTicks(35);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(var camp:camps)check(camp.stream().map(id->(TribeNpc)p.level().getEntity(id)).noneMatch(LivingEntity::isSleeping),"Dawn wakes all cultures and releases the beds");});shot(c,"dawn-all-three-tribes-awake");
        }
        proof();PrimitiveSurvival.LOGGER.info("REVISION2840_CLIENT_OK exactElbows=true allThreeSleep=true overflowPatrol=true dawnAndCombatWake=true realDiskReopen=true");
    }
    static void proof(){Revision2840Proof.write();}
}
