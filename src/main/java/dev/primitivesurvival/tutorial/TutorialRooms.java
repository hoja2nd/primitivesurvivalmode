package dev.primitivesurvival.tutorial;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.level.storage.LevelData;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.*;
import net.minecraft.world.level.storage.LevelResource;

/** Only an explicitly marked tutorial save has room gates or recipe restrictions. */
public final class TutorialRooms {
    public static final class Progress extends SavedData {
        private int completed;
        private int learned,extra,smith,hearthFix,housingFix,layoutFix;
        private final java.util.List<Integer> generations;
        private boolean gathered,chickenDead,entranceFixed,chickenCollected;
        private String chickenSource;
        private java.util.List<net.minecraft.world.item.ItemStack> chickenLoot;
        private final Set<String> entered;
        public Progress(){this(0,List.of(),0,false,false,0,0,0,java.util.Collections.nCopies(6,0),false,"",List.of(),false,0,0);}private Progress(int bits,List<String> players,int crafted,boolean collected,boolean dead,int flags,int forge,int repaired,java.util.List<Integer> cycles,boolean entrance,String source,java.util.List<net.minecraft.world.item.ItemStack> loot,boolean collectedLoot,int houses,int layout){layoutFix=layout;housingFix=houses;entranceFixed=entrance;chickenSource=source;chickenLoot=loot;chickenCollected=collectedLoot;hearthFix=repaired;generations=new java.util.ArrayList<>();for(int i=0;i<6;i++)generations.add(i<cycles.size()?cycles.get(i):0);extra=flags;smith=forge;completed=bits&255;entered=new HashSet<>(players);learned=crafted;gathered=collected;chickenDead=dead;}
        public int learned(){return learned;}
        public void craft(String id){int next=learned|TutorialNature.craftBit(id);if(next!=learned){learned=next;setDirty();}}
        public void gathered(){if(!gathered){gathered=true;setDirty();}}
        public void killed(net.minecraft.world.entity.LivingEntity chicken){chickenDead=true;chickenSource=chicken.getUUID().toString();chickenLoot=List.of();chickenCollected=false;setDirty();}
        private void observeChicken(ServerLevel world){
            if(!chickenDead||chickenCollected)return;
            for(var entity:world.getAllEntities())if(entity instanceof dev.primitivesurvival.carcass.CarcassEntity corpse&&corpse.source()!=null&&corpse.species().equals("minecraft:chicken")){
                if(chickenSource.isEmpty()){if(corpse.getX()<48||corpse.getX()>=72||Math.abs(corpse.getZ())>7)continue;chickenSource=corpse.source().toString();setDirty();}
                if(!chickenSource.equals(corpse.source().toString()))continue;
                if(chickenLoot.isEmpty()&&!corpse.isEmpty()){var loot=new java.util.ArrayList<net.minecraft.world.item.ItemStack>();for(int i=0;i<corpse.getContainerSize();i++)if(!corpse.getItem(i).isEmpty())loot.add(corpse.getItem(i).copy());chickenLoot=List.copyOf(loot);setDirty();}
                if(!chickenLoot.isEmpty()&&corpse.isEmpty()&&world.players().stream().anyMatch(this::chickenLootOwned)){chickenCollected=true;setDirty();}return;
            }
        }
        private boolean chickenLootOwned(ServerPlayer p){
            if(chickenLoot.isEmpty())return false;var owned=TutorialNature.owned(p);
            return chickenLoot.stream().allMatch(required->owned.stream().filter(stack->net.minecraft.world.item.ItemStack.isSameItemSameComponents(stack,required)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()>=required.getCount());
        }
        public boolean huntReady(ServerPlayer p){return chickenDead&&chickenCollected&&chickenLootOwned(p);}
        private void resetChicken(){chickenDead=false;chickenSource="";chickenLoot=List.of();chickenCollected=false;}
        public boolean enter(String player){if(!entered.add(player))return false;setDirty();return true;}
        public boolean completed(int room){return (completed&(1<<room))!=0;}
        public void finish(int room){completed|=1<<room;setDirty();}
        public static final Codec<Progress> CODEC=RecordCodecBuilder.create(i->i.group(
            Codec.INT.optionalFieldOf("completed",0).forGetter((Progress p)->p.completed),
            Codec.STRING.listOf().optionalFieldOf("entered",List.of()).forGetter((Progress p)->p.entered.stream().sorted().toList()),
            Codec.INT.optionalFieldOf("learned",0).forGetter((Progress p)->p.learned),
            Codec.BOOL.optionalFieldOf("gathered",false).forGetter((Progress p)->p.gathered),
            Codec.BOOL.optionalFieldOf("chicken_dead",false).forGetter((Progress p)->p.chickenDead),
            Codec.INT.optionalFieldOf("extra",0).forGetter((Progress p)->p.extra),
            Codec.INT.optionalFieldOf("smith",0).forGetter((Progress p)->p.smith),
            Codec.INT.optionalFieldOf("hearth_2831",0).forGetter((Progress p)->p.hearthFix),
            Codec.INT.listOf().optionalFieldOf("reset_generations",java.util.Collections.nCopies(6,0)).forGetter((Progress p)->p.generations),
            Codec.BOOL.optionalFieldOf("entrance_2832",false).forGetter((Progress p)->p.entranceFixed),
            Codec.STRING.optionalFieldOf("chicken_source","").forGetter((Progress p)->p.chickenSource),
            net.minecraft.world.item.ItemStack.CODEC.listOf().optionalFieldOf("chicken_loot",List.of()).forGetter((Progress p)->p.chickenLoot),
            Codec.BOOL.optionalFieldOf("chicken_collected",false).forGetter((Progress p)->p.chickenCollected),
            Codec.INT.optionalFieldOf("houses_2832",0).forGetter((Progress p)->p.housingFix),
            Codec.INT.optionalFieldOf("layout_2833",0).forGetter((Progress p)->p.layoutFix)
        ).apply(i,Progress::new));
    }
    public static final SavedDataType<Progress> TYPE=new SavedDataType<>(Identifier.parse("primitive_survival:tutorial_rooms_v2"),Progress::new,Progress.CODEC,null);
    private record Session(ServerLevel level,Progress progress,int schema){}
    private static final Map<MinecraftServer,Session> ACTIVE=new IdentityHashMap<>();
    private static boolean clientModern;
    public static void clientModern(boolean value){clientModern=value;}
    public static void initialize(){
        TutorialResets.initialize();
        ServerLifecycleEvents.SERVER_STARTED.register(TutorialRooms::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(ACTIVE::remove);
        ServerTickEvents.END_SERVER_TICK.register(TutorialRooms::tick);
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register((world,player,pos,state,entity)->!protectedBlock(world,pos));
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity,source)->{
            if(!(entity.level() instanceof ServerLevel level))return;
            var session=ACTIVE.get(level.getServer());if(session==null||session.schema!=3||session.level!=level)return;
            if(entity.entityTags().contains(TutorialNature.CHICKEN))session.progress.killed(entity);
            if(entity.entityTags().contains(TutorialFinale.BARBARIAN)){session.progress.extra|=TutorialFinale.BARB_DEAD;session.progress.setDirty();}
        });
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player,level,hand,hit)->{
            var key=player.getItemInHand(hand);if(!TutorialFinale.key(key))return net.minecraft.world.InteractionResult.PASS;
            if(!(hit.getBlockPos().equals(TutorialFinale.EXIT)||hit.getBlockPos().equals(TutorialFinale.EXIT.above())))return net.minecraft.world.InteractionResult.FAIL;
            if(!(player instanceof ServerPlayer p))return net.minecraft.world.InteractionResult.SUCCESS;
            if(!modern(p.level()))return net.minecraft.world.InteractionResult.FAIL;
            var session=ACTIVE.get(p.level().getServer());if((session.progress.extra&TutorialFinale.KEY_BOUGHT)==0)return net.minecraft.world.InteractionResult.FAIL;
            if((session.progress.extra&TutorialFinale.KEY_USED)==0){key.shrink(1);session.progress.extra|=TutorialFinale.KEY_USED;session.progress.setDirty();open(p.level(),TutorialLessons.ALL.get(5));}
            return net.minecraft.world.InteractionResult.SUCCESS;
        });
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->{
            var session=ACTIVE.get(server);if(session==null)return;
            if(session.schema==3)TutorialResets.ensure(handler.player);
            if(!session.progress.enter(handler.player.getUUID().toString()))return;
            // Vanilla searches the highest safe surface, which is the roof of an enclosed room.
            // Place only a player's first visit inside; later logins retain their saved position.
            var player=handler.player;player.teleportTo(3.5,TutorialLessons.Y,.5);
            player.setYRot(-90);player.setXRot(0);
            player.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(session.level.dimension(),new net.minecraft.core.BlockPos(3,TutorialLessons.Y,0),-90,0),true),false);
        });
    }
    private static void start(MinecraftServer server){
        var marker=server.getWorldPath(LevelResource.ROOT).resolve("primitive-tutorial.json");if(!Files.isRegularFile(marker))return;
        try(var in=Files.newBufferedReader(marker,StandardCharsets.UTF_8)){
            int schema=JsonParser.parseReader(in).getAsJsonObject().get("schema").getAsInt();if(schema!=2&&schema!=3)return;
            var level=server.overworld();ACTIVE.put(server,new Session(level,level.getDataStorage().computeIfAbsent(TYPE),schema));
        }catch(Exception e){dev.primitivesurvival.PrimitiveSurvival.LOGGER.error("Could not read tutorial room marker",e);}
    }
    public static int context(ServerPlayer player){
        var session=ACTIVE.get(player.level().getServer());if(session==null||session.level!=player.level())return TutorialLessons.NORMAL;
        var lesson=TutorialLessons.at(player.getX(),player.getY(),player.getZ());return lesson==null||session.schema==3&&lesson.index()>=TutorialFinale.COUNT?TutorialLessons.NORMAL:lesson.index();
    }
    public static boolean modern(ServerLevel level){var session=ACTIVE.get(level.getServer());return session!=null&&session.level==level&&session.schema==3;}
    public static int recipeStage(ServerPlayer player){var session=ACTIVE.get(player.level().getServer());return session!=null&&session.schema==3?session.progress.learned+256:0;}
    public static boolean recipeVisible(ServerPlayer player,String id){var session=ACTIVE.get(player.level().getServer());return session!=null&&session.schema==3?TutorialNature.recipeVisible(context(player),session.progress.learned,id):TutorialLessons.recipeVisible(context(player),id);}
    public static void crafted(ServerPlayer player,String id){var session=ACTIVE.get(player.level().getServer());if(session!=null&&session.schema==3&&context(player)>=0&&context(player)<=1)session.progress.craft(id);}
    public static int generation(ServerLevel world,int room){var session=ACTIVE.get(world.getServer());return session==null?0:session.progress.generations.get(room);}
    public static void resetProgress(ServerLevel world,int room){
        var p=ACTIVE.get(world.getServer()).progress;
        if(room<0){p.completed=0;p.learned=0;p.gathered=false;p.resetChicken();p.smith=0;p.extra=0;}
        else{p.completed&=~(1<<room);switch(room){case 0->{p.learned&=~31;p.gathered=false;}case 1->p.learned&=~(TutorialNature.UNLIT|TutorialNature.DRILL);case 2->p.resetChicken();case 3->{p.smith=0;p.learned&=~TutorialNature.SHARPENING;}case 4->p.extra&=~TutorialFinale.BARB_DEAD;case 5->p.extra&=TutorialFinale.BARB_DEAD;}}
        for(int i=0;i<6;i++)if(room<0||room==i)p.generations.set(i,p.generations.get(i)+1);p.setDirty();
    }
    public static String smithRecipe(ServerLevel world,net.minecraft.core.BlockPos pos){
        if(!modern(world))return "";int index=TutorialFinale.HEARTHS.indexOf(pos);return switch(index){case 1->"primitive_survival:refine_iron_pieces";case 2->"primitive_survival:refine_bloom";case 3->"primitive_survival:weapons/iron_longsword";default->"";};
    }
    public static void exchanged(ServerPlayer p,dev.primitivesurvival.tribes.TradePartner npc){
        if(!modern(p.level()))return;var progress=ACTIVE.get(p.level().getServer()).progress;
        if(npc.entity().entityTags().contains(TutorialFinale.RESIDENT)&&TutorialNature.owned(p).stream().anyMatch(s->s.is(dev.primitivesurvival.metallurgy.Minerals.GOLD_COIN)))progress.extra|=TutorialFinale.COIN_TRADED;
        if(npc.entity().entityTags().contains(TutorialFinale.MERCHANT)&&TutorialNature.owned(p).stream().anyMatch(TutorialFinale::key))progress.extra|=TutorialFinale.KEY_BOUGHT;
        progress.setDirty();
    }
    public static boolean protectedBlock(net.minecraft.world.level.BlockGetter level,net.minecraft.core.BlockPos pos){
        boolean active=level instanceof ServerLevel server?modern(server):level instanceof net.minecraft.world.level.Level&&clientModern;
        if(!active||pos.getX()<0||pos.getX()>=TutorialFinale.COUNT*24||Math.abs(pos.getZ())>7)return false;
        int x=Math.floorMod(pos.getX(),24),y=pos.getY(),floor=TutorialLessons.Y;
        if(pos.getX()==22&&pos.getZ()==0&&(y==floor||y==floor+1))return false;
        if(y==floor-1||y==floor+6)return true;
        return y>=floor&&y<floor+6&&(x==0||x==22||Math.abs(pos.getZ())==7||x==23&&Math.abs(pos.getZ()-(pos.getX()==119?5:0))==2);
    }
    public static com.google.gson.JsonObject bookRow(ServerPlayer player,String id,String active){
        var row=dev.primitivesurvival.crafting.RecipeCatalog.bookRow(dev.primitivesurvival.crafting.RecipeCatalog.forLevel(player.level()),id,active,variant->dev.primitivesurvival.crafting.RecipeKnowledge.permits(player,variant));
        if ((dev.primitivesurvival.equipment.HelmetHorns.operation(row) || dev.primitivesurvival.equipment.TrophyFurs.operation(row))
                && !dev.primitivesurvival.crafting.RecipeKnowledge.hasLesson(player,dev.primitivesurvival.crafting.RecipeLessons.METEORIC_IRON)) {
            row.addProperty("book_hide_meteoric_helmets",true);
            if (row.has("book_requirements")) {
                for (var option : row.getAsJsonArray("book_requirements")) {
                    option.getAsJsonObject().addProperty("book_hide_meteoric_helmets",true);
                }
            }
        }
        String sharpen="primitive_survival:sharpening/primitive_survival/iron_longsword";
        if(modern(player.level())&&context(player)==3&&id.equals(dev.primitivesurvival.crafting.RecipeCatalog.bookGroup(sharpen))){row=dev.primitivesurvival.crafting.RecipeCatalog.bookRow(id,sharpen);var options=new com.google.gson.JsonArray();options.add(dev.primitivesurvival.crafting.RecipeCatalog.all().get(sharpen).deepCopy());row.add("book_requirements",options);}
        if(modern(player.level())&&context(player)==1&&id.equals("primitive_survival:torch")){
            row=dev.primitivesurvival.crafting.RecipeCatalog.bookRow(id,"primitive_survival:light_torch_ember");
            var options=new com.google.gson.JsonArray();options.add(dev.primitivesurvival.crafting.RecipeCatalog.all().get("primitive_survival:light_torch_ember").deepCopy());row.add("book_requirements",options);
        }return row;
    }
    private static void tick(MinecraftServer server){
        var session=ACTIVE.get(server);if(session==null||session.level.getGameTime()%2!=0)return;
        var world=session.level;
        if(session.schema==3){
            if(!session.progress.entranceFixed&&TutorialEntranceRepair.repair(world)){session.progress.entranceFixed=true;session.progress.setDirty();}
            for(int room=4;room<=5;room++)if((session.progress.housingFix&(1<<room))==0&&TutorialHousing.repair(world,room)){session.progress.housingFix|=1<<room;session.progress.setDirty();}
            for(int room=4;room<=5;room++){int bit=1<<(room-4);if((session.progress.layoutFix&bit)==0&&TutorialLayoutRepair.floor(world,room)){session.progress.layoutFix|=bit;session.progress.setDirty();}}
            if((session.progress.layoutFix&4)==0&&TutorialLayoutRepair.exit(world,(session.progress.extra&TutorialFinale.KEY_USED)!=0||session.progress.completed(5))){session.progress.layoutFix|=4;session.progress.setDirty();}
            if((session.progress.layoutFix&8)==0&&TutorialLayoutRepair.combatExit(world,session.progress.completed(4))){session.progress.layoutFix|=8;session.progress.setDirty();}
            if(session.progress.completed(3))closeForge(world);
            if(world.getGameTime()%20==0&&(session.progress.extra&(TutorialFinale.KEY_BOUGHT|TutorialFinale.KEY_USED|TutorialFinale.KEY_RECOVERED))==TutorialFinale.KEY_BOUGHT&&TutorialFinale.recoverKey(world)){session.progress.extra|=TutorialFinale.KEY_RECOVERED;session.progress.setDirty();}
            session.progress.observeChicken(world);
            for(int index=0;index<4;index++)if((session.progress.hearthFix&(1<<index))==0&&TutorialHearthRepair.repair(world,index)){session.progress.hearthFix|=1<<index;session.progress.setDirty();}
            if(world.getGameTime()%20==0){var stale=new java.util.ArrayList<net.minecraft.world.entity.Entity>();for(var e:world.getAllEntities()){if(TutorialResets.stale(e,world))stale.add(e);else if(e instanceof dev.primitivesurvival.tribes.TribeNpc enemy&&e.entityTags().contains(TutorialFinale.BARBARIAN))enemy.setHomeTo(enemy.getHomePosition(),128);}stale.forEach(net.minecraft.world.entity.Entity::discard);}
            // The authored chicken roams inside room 3; its real carcass must be fully recovered.
            for(var chicken:world.getEntitiesOfClass(net.minecraft.world.entity.animal.chicken.Chicken.class,new net.minecraft.world.phys.AABB(40,TutorialLessons.Y-3,-10,78,TutorialLessons.Y+8,10),e->e.entityTags().contains(TutorialNature.CHICKEN)&&e.isAlive())){
                TutorialChickenMovement.install(chicken);
                double x=chicken.getX()<49||chicken.getX()>69.5?52+chicken.getRandom().nextInt(15):chicken.getX(),z=Math.abs(chicken.getZ())>5.8?-4+chicken.getRandom().nextInt(9):chicken.getZ();
                if(x!=chicken.getX()||z!=chicken.getZ()||chicken.getY()<TutorialLessons.Y-1){chicken.teleportTo(x,TutorialLessons.Y,z);chicken.getNavigation().stop();chicken.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);}
            }
        }
        if(session.schema==3&&!session.progress.completed(5)&&(session.progress.extra&TutorialFinale.KEY_USED)!=0&&world.players().stream().anyMatch(p->p.getX()>=TutorialFinale.COUNT*24&&p.getX()<156&&Math.abs(p.getZ())<8)){session.progress.finish(5);TutorialNature.phase(world,TutorialLessons.ALL.get(5),7);}
        for(var lesson:TutorialLessons.ALL){
            if(session.schema==3&&lesson.index()>=TutorialFinale.COUNT)continue;
            if(!world.hasChunkAt(plate(world,lesson)))continue;
            var residents=world.players().stream().filter(p->!p.isSpectator()&&TutorialLessons.at(p.getX(),p.getY(),p.getZ())==lesson).toList();
            if(residents.isEmpty())continue;
            if(session.progress.completed(lesson.index())){
                if(session.schema==3)TutorialNature.phase(world,lesson,7);
                if(session.schema==3&&lesson.index()==3){closeForge(world);if(world.getBlockState(lesson.plate()).is(Blocks.STONE_PRESSURE_PLATE)&&world.getBlockState(lesson.plate()).getValue(BlockStateProperties.POWERED))residents.stream().filter(p->standing(p,lesson)&&TutorialFinale.sword(p)).forEach(TutorialRooms::enterCombat);}
                else if(lesson.index()!=0||session.schema==2)open(world,lesson);continue;
            }
            if(session.schema==3){
                if(lesson.index()==0){
                    if(residents.stream().anyMatch(TutorialNature::firstCollected))session.progress.gathered();
                    int learned=session.progress.learned;
                    boolean tools=residents.stream().anyMatch(TutorialNature::toolsOwned);
                    int phase=!session.progress.gathered?0:(learned&3)!=3?1:(learned&TutorialNature.KNIFE)==0?2:(learned&TutorialNature.AXE)==0?3:(learned&TutorialNature.HAMMER)==0||!tools?4:5;
                    if(phase==5&&world.isEmptyBlock(lesson.door())&&world.isEmptyBlock(lesson.door().above())){session.progress.finish(0);phase=7;}
                    TutorialNature.phase(world,lesson,phase);continue;
                }
                if(lesson.index()==5){int phase=(session.progress.extra&TutorialFinale.KEY_USED)!=0?4:(session.progress.extra&TutorialFinale.KEY_BOUGHT)!=0?3:(session.progress.extra&TutorialFinale.COIN_TRADED)!=0?2:0;TutorialNature.phase(world,lesson,phase);continue;}
                if(lesson.index()==3){if((session.progress.learned&TutorialNature.SHARPENING)==0&&residents.stream().anyMatch(p->{var items=TutorialNature.owned(p);return items.stream().anyMatch(stack->net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("primitive_survival:iron_longsword"))&&items.stream().anyMatch(stack->stack.is(dev.primitivesurvival.metallurgy.Minerals.WHETSTONE));})){session.progress.learned|=TutorialNature.SHARPENING;session.progress.setDirty();}int next=residents.stream().mapToInt(p->TutorialFinale.smithStage(p,session.progress.smith)).max().orElse(0);if(next!=session.progress.smith){session.progress.smith=next;session.progress.setDirty();}}
                boolean ready=lesson.index()==2?residents.stream().anyMatch(session.progress::huntReady):lesson.index()==3?residents.stream().anyMatch(TutorialFinale::sword):lesson.index()==4?(session.progress.extra&TutorialFinale.BARB_DEAD)!=0&&residents.stream().anyMatch(p->dev.primitivesurvival.tribes.MolarReputation.count(p)>0):residents.stream().anyMatch(p->TutorialNature.goalOwned(p,lesson));
                int phase=ready?1:lesson.index()==2&&session.progress.chickenDead?2:lesson.index()==1?(session.progress.learned&TutorialNature.UNLIT)==0?0:(session.progress.learned&TutorialNature.DRILL)==0?2:3:lesson.index()==3?session.progress.smith:lesson.index()==4&&(session.progress.extra&TutorialFinale.BARB_DEAD)!=0?2:0;
                TutorialNature.phase(world,lesson,phase);
                var plate=world.getBlockState(plate(world,lesson));if(!ready||!plate.is(Blocks.STONE_PRESSURE_PLATE)||!plate.getValue(BlockStateProperties.POWERED))continue;
                boolean standing=residents.stream().anyMatch(p->standing(p,lesson)&&(lesson.index()==2?session.progress.huntReady(p):lesson.index()==3?TutorialFinale.sword(p):lesson.index()==4?(session.progress.extra&TutorialFinale.BARB_DEAD)!=0&&dev.primitivesurvival.tribes.MolarReputation.count(p)>0:TutorialNature.goalOwned(p,lesson)));
                if(standing){session.progress.finish(lesson.index());TutorialNature.phase(world,lesson,7);if(lesson.index()==3){closeForge(world);residents.stream().filter(p->standing(p,lesson)&&TutorialFinale.sword(p)).forEach(TutorialRooms::enterCombat);}else open(world,lesson);}continue;
            }
            boolean ready=world.getBlockEntity(lesson.barrel()) instanceof Container contents&&lesson.ready(contents);
            var flag=ready?Blocks.CONCRETE.yellow():Blocks.CONCRETE.white();
            if(!world.getBlockState(lesson.flag()).is(flag))world.setBlock(lesson.flag(),flag.defaultBlockState(),3);
            var plate=world.getBlockState(lesson.plate());
            if(!ready||!plate.is(Blocks.STONE_PRESSURE_PLATE)||!plate.getValue(BlockStateProperties.POWERED))continue;
            boolean standing=residents.stream().anyMatch(p->p.isAlive()&&Math.abs(p.getX()-(lesson.plate().getX()+.5))<.8&&Math.abs(p.getZ()-(lesson.plate().getZ()+.5))<.8&&Math.abs(p.getY()-TutorialLessons.Y)<.5);
            if(standing){session.progress.finish(lesson.index());open(world,lesson);}
        }
    }
    private static net.minecraft.core.BlockPos plate(ServerLevel world,TutorialLessons.Lesson lesson){return modern(world)&&lesson.index()==4?TutorialFinale.BARBARIAN_PLATE:lesson.plate();}
    private static boolean standing(ServerPlayer p,TutorialLessons.Lesson lesson){var at=plate(p.level(),lesson);return p.isAlive()&&Math.abs(p.getX()-(at.getX()+.5))<.8&&Math.abs(p.getZ()-(at.getZ()+.5))<.8&&Math.abs(p.getY()-TutorialLessons.Y)<.5;}
    private static void closeForge(ServerLevel world){var at=TutorialLessons.ALL.get(3).door();var state=world.getBlockState(at);if(state.getBlock() instanceof DoorBlock door&&state.getValue(DoorBlock.OPEN))door.setOpen(null,world,state,at,false);}
    private static void enterCombat(ServerPlayer p){p.teleportTo(99.5,TutorialLessons.Y,3.5);p.setYRot(-90);p.setXRot(0);p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);p.resetFallDistance();}
    private static void open(ServerLevel world,TutorialLessons.Lesson lesson){
        if(!modern(world)&&!world.getBlockState(lesson.flag()).is(Blocks.CONCRETE.lime()))world.setBlock(lesson.flag(),Blocks.CONCRETE.lime().defaultBlockState(),3);
        var at=modern(world)&&lesson.index()==4?TutorialFinale.BARBARIAN_EXIT:modern(world)&&lesson.index()==5?TutorialFinale.EXIT:lesson.door();var state=world.getBlockState(at);if(state.getBlock() instanceof DoorBlock door&&!state.getValue(DoorBlock.OPEN))door.setOpen(null,world,state,at,true);
    }
}
