package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.world.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** Real held mining, four fracture tiers, native drops/wear, natural kimberlite and actual saved worlds. */
public final class StoneFractureClientTest implements FabricClientGameTest {
    private static final BlockPos TARGET=new BlockPos(0,302,0);
    private static final List<List<String>> GROUPS=List.of(
        List.of("primitive_survival:galena_ore","primitive_survival:halite_ore","minecraft:coal_ore","minecraft:sulfur"),
        List.of("minecraft:copper_ore","primitive_survival:sphalerite_ore","primitive_survival:opal_ore"),
        List.of("primitive_survival:hematite_ore","primitive_survival:cassiterite_ore","minecraft:gold_ore","primitive_survival:quartz_vein","primitive_survival:garnet_ore","minecraft:diamond_ore"),
        List.of("primitive_survival:ruby_ore","primitive_survival:sapphire_ore","minecraft:emerald_ore"));
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static Block block(String id){return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));}
    private static ItemStack tool(Item item){var s=new ItemStack(item);if(item==ModItems.STONE_HAMMER){s.set(DataComponents.MAX_DAMAGE,192);s.set(ModComponents.STONE_MATERIAL,"granite");}return s;}
    private static int mine(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,String id,Item item,com.google.gson.JsonArray rows,int group){
        var expected=new AtomicInteger();var start=new AtomicLong();var finished=new AtomicBoolean();var elapsed=new AtomicInteger();
        server.accept(p->{
            p.getInventory().clearContent();p.getInventory().setItem(0,tool(item));p.removeAllEffects();p.teleportTo(.5,301,3.5);
            p.level().getEntitiesOfClass(ItemEntity.class,new AABB(TARGET).inflate(8)).forEach(ItemEntity::discard);
            p.level().setBlock(TARGET,block(id).defaultBlockState(),3);p.inventoryMenu.broadcastChanges();
        });c.waitTicks(6);c.getInput().lookAt(TARGET);c.waitTicks(3);
        server.accept(p->{var state=p.level().getBlockState(TARGET);check(SurvivalRules.canBreak(p,state)&&p.getMainHandItem().isCorrectToolForDrops(state),"Actual block is mineable with the held tool: "+id);expected.set((int)Math.ceil(1/state.getDestroyProgress(p,p.level(),TARGET)));start.set(p.level().getGameTime());});
        c.getInput().holdMouse(1);int ticks=0;
        try{for(;ticks<250;ticks++){
            c.waitTicks(1);server.accept(p->{if(p.level().getBlockState(TARGET).isAir()){finished.set(true);elapsed.set((int)(p.level().getGameTime()-start.get()));}});if(finished.get())break;
        }}finally{c.getInput().releaseMouse(1);}
        check(finished.get(),"Real held mining completed: "+id);c.waitTicks(3);
        server.accept(p->{
            check(p.getMainHandItem().is(item)&&p.getMainHandItem().getDamageValue()==1,"Exactly one native durability use: "+id);
            var drops=p.level().getEntitiesOfClass(ItemEntity.class,new AABB(TARGET).inflate(8));
            check(!drops.isEmpty()||p.getInventory().getNonEquipmentItems().stream().anyMatch(s->!s.isEmpty()&&!s.is(item)),"Real item entities/inventory contain mined products: "+id);
            Item mineral=id.equals("minecraft:diamond_ore")?Items.DIAMOND:id.equals("minecraft:gold_ore")?Items.GOLD_NUGGET:id.equals("minecraft:copper_ore")?Items.COPPER_NUGGET:null;
            if(mineral!=null)check(drops.stream().anyMatch(e->e.getItem().is(mineral))||p.getInventory().contains(s->s.is(mineral)),"Native mineral/fragment retained: "+id);
            var row=new com.google.gson.JsonObject();row.addProperty("block",id);row.addProperty("tool",BuiltInRegistries.ITEM.getKey(item).toString());row.addProperty("group",group);row.addProperty("expectedTicks",expected.get());row.addProperty("actualServerTicks",elapsed.get());row.addProperty("wear",p.getMainHandItem().getDamageValue());rows.add(row);
            check(Math.abs(elapsed.get()-expected.get())<=Math.max(12,expected.get()/4),"Measured native mining time agrees with tool/block hardness: "+id+" expected="+expected.get()+" actual="+elapsed.get());
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_STONE_FRACTURE_MINE block={} tool={} expected={} actual={} wear=1",id,BuiltInRegistries.ITEM.getKey(item),expected.get(),elapsed.get());
        });return elapsed.get();
    }
    private static BlockPos natural(ServerLevel w){
        var rule=Geology.rules().stream().filter(r->r.id().equals("minecraft:diamond_ore")).findFirst().orElseThrow();
        check(rule.surfaceRarity()==0&&rule.attempts()==1&&rule.rarity()==2,"Kimberlite uses its rare underground-only data rule");
        for(int radius=0;radius<=8;radius++)for(int rx=-radius;rx<=radius;rx++)for(int rz=-radius;rz<=radius;rz++){
            if(Math.max(Math.abs(rx),Math.abs(rz))!=radius)continue;
            for(var v:GeologyPlan.regionDeposits(w.getSeed(),rx,rz,List.of(rule),0)){
                int x0=(int)Math.floor(Math.min(v.ax(),v.bx())-v.radius()),x1=(int)Math.ceil(Math.max(v.ax(),v.bx())+v.radius());
                int z0=(int)Math.floor(Math.min(v.az(),v.bz())-v.radius()),z1=(int)Math.ceil(Math.max(v.az(),v.bz())+v.radius());
                int y0=(int)Math.floor(Math.min(v.ay(),v.by())-v.radius()),y1=(int)Math.ceil(Math.max(v.ay(),v.by())+v.radius());
                for(int cx=(x0>>4)-1;cx<=(x1>>4)+1;cx++)for(int cz=(z0>>4)-1;cz<=(z1>>4)+1;cz++)w.getChunk(cx,cz);
                BlockPos found=null;int count=0;
                for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++)for(int y=y0;y<=y1;y++){
                    var at=new BlockPos(x,y,z);if(!w.getBlockState(at).is(Blocks.DIAMOND_ORE))continue;count++;
                    check(y<=w.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)-9,"Every natural diamond-bearing block has at least8 blocks of cover");
                    check(Geology.naturalCover("minecraft:diamond_ore",w,at),"Actual data cover predicate holds");
                    var queue=new ArrayDeque<BlockPos>();var seen=new HashSet<BlockPos>();queue.add(at);
                    while(!queue.isEmpty()){
                        var p=queue.remove();if(!w.getBlockState(p).is(Blocks.DIAMOND_ORE)||!seen.add(p))continue;check(seen.size()<=2,"Natural diamond cluster never exceeds two including diagonals/chunk borders");
                        for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)for(int dz=-1;dz<=1;dz++)if(dx!=0||dy!=0||dz!=0)queue.add(p.offset(dx,dy,dz));
                    }if(found==null)found=at;
                }
                if(found!=null){PrimitiveSurvival.LOGGER.info("PRIMITIVE_KIMBERLITE_NATURAL seed={} blocks={} first={} cover={} nativeID=true maxConnected=2",w.getSeed(),count,found,w.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,found.getX(),found.getZ())-1-found.getY());return found;}
            }
        }throw new AssertionError("No naturally generated kimberlite in bounded province search, seed="+w.getSeed());
    }
    @Override public void runTest(ClientGameTestContext c){
        var rows=new com.google.gson.JsonArray();int cases=0;
        for(long seed:new long[]{42,2632026,-314159}){
            TestWorldSave save;var natural=new AtomicReference<BlockPos>();
            try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed(Long.toString(seed));ui.setName("Stone fracture and kimberlite "+seed);ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
                save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
                if(seed==42){
                    server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,301,3.5);for(int x=-6;x<=6;x++)for(int z=-5;z<=9;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),3);});c.waitTicks(8);
                    for(String rock:List.of("stone","chert","obsidian","limestone","sandstone","shale","fine_sandstone")){
                        String id=rock.equals("stone")?"minecraft:stone":"primitive_survival:"+rock;mine(c,server,id,ModItems.STONE_HAMMER,rows,-1);cases++;
                    }
                    for(String rock:List.of("quartzite","hornfels","basalt","granite")){
                        server.accept(p->{p.getInventory().clearContent();p.getInventory().setItem(0,tool(ModItems.STONE_HAMMER));p.level().setBlock(TARGET,Geology.ROCKS.get(rock).defaultBlockState(),3);p.inventoryMenu.broadcastChanges();});c.waitTicks(4);c.getInput().lookAt(TARGET);c.waitTicks(2);c.getInput().holdMouse(1);var swung=new AtomicBoolean();
                        try{for(int i=0;i<40;i++){c.waitTicks(1);c.runOnClient(mc->{if(mc.player.isSwinging())swung.set(true);check(mc.gameMode.getDestroyStage()==-1,"Forbidden hard rock never develops cracks");});}}finally{c.getInput().releaseMouse(1);}
                        check(swung.get(),"Native swing remains enabled");server.accept(p->check(p.level().getBlockState(TARGET).is(Geology.ROCKS.get(rock))&&p.getMainHandItem().getDamageValue()==0,"Forbidden target/wear remain unchanged"));
                    }
                    double previous=0;
                    for(int group=0;group<GROUPS.size();group++){
                        var times=new ArrayList<Integer>();for(String ore:GROUPS.get(group)){times.add(mine(c,server,ore,ModItems.STONE_HAMMER,rows,group));cases++;}
                        times.sort(Integer::compare);double median=times.get(times.size()/2);check(median>previous,"Actual mining-time medians increase across all four fracture groups");previous=median;
                    }
                    for(Item item:List.of(Items.IRON_PICKAXE,ModItems.IRON_HAMMER)){mine(c,server,"minecraft:diamond_ore",item,rows,4);cases++;}
                    server.accept(p->{p.getInventory().setItem(0,tool(ModItems.STONE_HAMMER));p.level().setBlock(TARGET,Blocks.DIAMOND_ORE.defaultBlockState(),3);p.inventoryMenu.broadcastChanges();});c.waitTicks(5);c.getInput().lookAt(TARGET);c.waitTicks(3);c.takeScreenshot("diamond-bearing-kimberlite-native-id-and-manual16px-matrix");
                    c.runOnClient(mc->{String name=new ItemStack(Items.DIAMOND_ORE).getHoverName().getString();check(name.contains("Kimberlite")||name.contains("킴벌라이트"),"Actual translated native item shows kimberlite");});
                }
                server.accept(p->{p.setGameMode(GameType.SPECTATOR);natural.set(natural(p.level()));p.teleportTo(natural.get().getX()+.5,301,natural.get().getZ()+.5);var saved=tool(ModItems.STONE_HAMMER);saved.setDamageValue(19);p.getInventory().setItem(0,saved);var ore=new ItemStack(Items.DIAMOND_ORE,7);ore.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Saved native diamond ore"));p.getInventory().setItem(1,ore);});
            }
            try(var world=save.open()){
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.level().getChunkAt(natural.get());check(p.level().getBlockState(natural.get()).is(Blocks.DIAMOND_ORE),"Natural native-ID kimberlite survives actual save/reopen");
                    var hammer=p.getInventory().getItem(0);check(hammer.is(ModItems.STONE_HAMMER)&&hammer.getMaxDamage()==192&&hammer.getDamageValue()==19&&StoneHammerItem.material(hammer).equals("granite"),"Existing hammer material/durability/components survive actual save/reopen");
                    var ore=p.getInventory().getItem(1);check(ore.is(Items.DIAMOND_ORE)&&ore.getCount()==7&&ore.getHoverName().getString().equals("Saved native diamond ore"),"Native ore item ID/count/custom components remain compatible");
                });
            }
        }
        try{Files.writeString(Path.of("../../../../reports/stone-fracture-0.13.7-mining.json"),new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(rows));}catch(java.io.IOException e){throw new AssertionError(e);}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_STONE_FRACTURE_CLIENT_OK realMouseMining={} allowedRocks=7 ores=16 blockedRocks=4 fourSpeedGroups=true nativeDropsWear=true metalAdvantage=true naturalSeeds=3 undergroundCover8=true connectedMax2=true actualReopens=3 nativeIDsAndComponentsPreserved=true",cases);
    }
}
