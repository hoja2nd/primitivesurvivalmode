package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.tutorial.*;
import java.nio.file.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.impl.client.gametest.world.TestWorldSaveImpl;
import net.minecraft.world.item.*;

public final class SmithCourseClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    @Override public void runTest(ClientGameTestContext c){
        for(boolean manual:new boolean[]{false,true}){
            var root=c.computeOnClient(mc->mc.gameDirectory.toPath());
            Path course;
            try{
                var temp=Files.createTempDirectory(root,"smith-test-");
                var copy=TutorialWorldFiles.install(temp,getClass().getResourceAsStream(TutorialLessons.ARCHIVE)).orElseThrow();
                course=Files.move(copy,root.resolve("saves").resolve(temp.getFileName()));
            }catch(Exception e){throw new RuntimeException(e);}
            var saved=new TestWorldSaveImpl(c,course);
            try(var w=saved.open()){
                w.getConnection().waitForChunksRender();
                w.getServer().runOnServer(server->{
                    var p=w.getConnection().getServerPlayer();
                    var world=p.level();
                    var progress=world.getDataStorage().computeIfAbsent(TutorialRooms.TYPE);
                    check(TutorialRooms.modern(world),"Installed tutorial");
                    for(int i=0;i<3;i++)progress.finish(i);
                    if(manual)TutorialLayout.build(world,3);
                    p.getInventory().add(new ItemStack(ModItems.STONE_HAMMER));
                    p.getInventory().add(new ItemStack(Items.BRICK,7));
                    p.teleportTo(75.5,-60,.5);
                });
                c.waitTicks(40);
                w.getServer().runOnServer(s->{
                    var be=(FacilityBlockEntity)s.overworld().getBlockEntity(TutorialFinale.HEARTHS.get(2));
                    for(int i=0;i<9;i++)check(be.getItem(i).isEmpty(),"No free bloom "+i);
                });
                Revision2834ClientTest.playSmith(c,w,manual);
            }
            try(var w=saved.open()){
                w.getConnection().waitForChunksRender();
                w.getServer().runOnServer(s->{
                    var p=w.getConnection().getServerPlayer();
                    var progress=p.level().getDataStorage().computeIfAbsent(TutorialRooms.TYPE);
                    for(int i=0;i<4;i++)check(progress.completed(i),"Saved room "+i);
                    check(TutorialFinale.sword(p)&&p.getInventory().countItem(Items.BRICK)==7,"Preserve sword and belongings");
                    check(p.getInventory().countItem(ModItems.IRON_BLOOM)==0,"No tutorial leftovers");
                    // Recreate a legacy heater on this private copy only, then let the level tick and save.
                    var at=TutorialFinale.HEARTHS.get(2);
                    var old=new FacilityBlockEntity(at,p.level().getBlockState(at));
                    old.selected="primitive_survival:refine_bloom";old.batch=1;
                    old.burn=old.totalBurn=1600;
                    for(int i:new int[]{0,1,3})old.setItem(i,new ItemStack(ModItems.IRON_BLOOM));
                    if(manual){
                        old.setItem(4,new ItemStack(ModItems.IRON_BLOOM));
                        old.progress=123;
                    }else old.setItem(FacilityBlockEntity.OUTPUT,new ItemStack(Items.IRON_INGOT,3));
                    var tag=old.saveWithFullMetadata(p.level().registryAccess());
                    tag.putInt("InventoryVersion",2);tag.remove("Parallel");
                    var loaded=net.minecraft.world.level.block.entity.BlockEntity.loadStatic(at,old.getBlockState(),tag,p.level().registryAccess());
                    p.level().setBlockEntity(loaded);
                    System.out.println("SMITH_COURSE_OK manual="+manual+" complete=true reopen=true");
                });
                c.waitTicks(8);
            }
            try(var w=saved.open()){
                w.getConnection().waitForChunksRender();
                c.waitTicks(10);
                w.getServer().runOnServer(s->{
                    var be=(FacilityBlockEntity)s.overworld().getBlockEntity(TutorialFinale.HEARTHS.get(2));
                    check(be.countItem(ModItems.IRON_BLOOM)==(manual?4:3),"Legacy items on disk");
                    check(be.countItem(Items.IRON_INGOT)==(manual?0:3),"Legacy output on disk");
                    int progress=0;
                    for(int i=0;i<9;i++)progress+=be.cellProgress(i);
                    check(progress==(manual?123:0),"Retain heat once, no nearby hammer "+progress);
                    System.out.println("SMITH_EDITED_OK active="+manual+" progress="+progress);
                });
            }
        }
    }
}
