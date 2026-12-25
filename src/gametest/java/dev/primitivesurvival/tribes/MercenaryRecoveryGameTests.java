package dev.primitivesurvival.tribes;

import dev.primitivesurvival.test.Mercenary288Cases;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;

public final class MercenaryRecoveryGameTests {
    enum Fault { CAMP, MISSING, CONFLICT, FULL, DUPLICATE, RESOLVED }
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}

    private static void forgetCamp(CampLedger ledger,UUID camp){
        try{
            var field=CampLedger.class.getDeclaredField("camps");
            field.setAccessible(true);
            check(((Map<?,?>)field.get(ledger)).remove(camp.toString())!=null,"Missing fixture");
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }

    private static TribeNpc restore(net.minecraft.nbt.CompoundTag data,ServerLevel level){
        var n=Tribes.TYPES.get("tribesman").create(level,EntitySpawnReason.LOAD);
        n.load(TagValueInput.create(ProblemReporter.DISCARDING,level.registryAccess(),data));
        check(level.addFreshEntity(n),"Load mercenary");
        return n;
    }

    private static final class Case {
        final Fault fault;
        final ServerLevel level;
        final MercenaryRoster roster;
        final CampLedger ledger;
        final TribeNpc npc,copy;
        final UUID owner=UUID.randomUUID(),other=UUID.randomUUID(),camp=UUID.randomUUID(),id;
        final BlockPos home=new BlockPos(244,150,244);
        final List<UUID> existing=new ArrayList<>();

        Case(ServerLevel world,Fault fault,int number){
            this.fault=fault;
            level=world;
            var origin=world.getServer().overworld();
            roster=MercenaryRoster.get(origin);
            ledger=CampLedger.get(origin);
            var source=Tribes.TYPES.get("tribesman").create(origin,EntitySpawnReason.COMMAND);
            source.setPos(248.5,155+number*4,248.5);
            source.setPersistenceRequired();
            source.setNoGravity(true);
            source.configure(camp,"woodland",home,false);
            source.prepareEquipment();
            check(ledger.register(source),"Register origin");
            id=source.getUUID();
            source.employ(owner,1);
            source.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));
            source.mercenaryInventory().setItem(11,new ItemStack(Items.BRICK,7));
            source.cargo.setItem(0,new ItemStack(Items.FLINT,4));
            switch(fault){
                case CAMP,DUPLICATE -> check(roster.claim(id,owner),"Initial claim");
                case CONFLICT,RESOLVED -> check(roster.claim(id,other),"Conflicting claim");
                case FULL -> {
                    for(int i=0;i<3;i++){
                        existing.add(UUID.randomUUID());
                        check(roster.claim(existing.getLast(),owner),"Fill roster");
                    }
                }
                case MISSING -> {}
            }
            var arrived=restore(Mercenary288Cases.save(source),world);
            if(fault==Fault.CAMP){
                roster.remember(arrived,world);
                check(roster.location(id).dimension().equals(world.dimension().identifier()),label()+" location");
                forgetCamp(ledger,camp);
            }
            var saved=Mercenary288Cases.save(arrived);
            arrived.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            check(world.getEntity(id)==null,label()+" unload");
            npc=restore(saved,world);
            if(fault==Fault.CAMP)check(ledger.get(camp)==null,label()+" load recreated camp");
            copy=fault==Fault.DUPLICATE?restore(saved,world==origin?world.getServer().getLevel(Level.END):origin):null;
        }

        String label(){return level.dimension().identifier()+" "+fault;}
        void log(){
            var c=ledger.get(camp);
            System.out.println("RECOVERY "+label()+" ticks="+npc.tickCount+" ai="+npc.behavior+" hired="+npc.hired()
                +" ownerCount="+roster.count(owner)+" otherCount="+roster.count(other)+" camp="+(c==null?"absent":c.dimension())
                +" home="+npc.getHomePosition());
        }
        void intact(){
            check(npc.tickCount>=10&&npc.isAlive()&&level.getEntity(id)==npc&&npc.getUUID().equals(id)
                &&owner.equals(npc.employer())&&npc.commandMode()==1&&npc.campId().equals(camp)
                &&npc.getHomePosition().equals(home)&&npc.mercenaryInventory().getItem(11).getCount()==7
                &&npc.cargo.getItem(0).getCount()==4&&npc.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE),label()+" state");
        }
        void verify(){
            intact();
            boolean waiting=fault==Fault.DUPLICATE||fault==Fault.FULL||fault==Fault.CONFLICT||fault==Fault.RESOLVED;
            check(npc.behavior.equals(waiting?"waiting":"follow"),label()+" reconciliation");
            if(level.dimension()!=Level.OVERWORLD||fault==Fault.CAMP){
                var before=Mercenary288Cases.save(npc);
                check(!Mercenaries.dismiss(npc)&&before.equals(Mercenary288Cases.save(npc)),label()+" unsafe dismissal");
            }
            if(fault==Fault.CAMP){
                npc.hurtServer(level,npc.damageSources().generic(),1);
                check(ledger.get(camp)==null,label()+" guessed camp");
                ledger.ensure(camp,level.getServer().overworld(),home,npc.culture());
            }else check(ledger.inDimension(camp,level.getServer().overworld()),label()+" origin changed");
            switch(fault){
                case FULL -> {
                    check(roster.count(owner)==3&&!roster.claim(id,owner),label()+" cap");
                    roster.release(existing.getFirst(),owner);
                }
                case RESOLVED -> {
                    roster.release(id,owner);
                    check(roster.mercenaries(other).contains(id),label()+" mismatched release");
                    roster.release(id,other);
                }
                case CONFLICT -> {
                    check(roster.count(owner)==0&&roster.mercenaries(other).contains(id),label()+" wrong release");
                    npc.discard();
                    check(roster.mercenaries(other).contains(id),label()+" removal released another owner");
                }
                case DUPLICATE -> {
                    check(copy.isAlive()&&copy.tickCount>=10&&copy.behavior.equals("waiting")&&roster.count(owner)==1,label()+" duplicate lost");
                    copy.discard();
                    check(roster.mercenaries(owner).contains(id),label()+" removal lost shared entry");
                }
                default -> check(roster.mercenaries(owner).contains(id),label()+" missing claim");
            }
        }
        void resume(){
            if(fault==Fault.CONFLICT)return;
            intact();
            check(npc.behavior.equals("follow")&&roster.mercenaries(owner).contains(id)&&roster.count(owner)==(fault==Fault.FULL?3:1)
                &&roster.location(id).dimension().equals(level.dimension().identifier())
                &&Boolean.TRUE.equals(ledger.get(camp).members().get(id.toString())),label()+" recovery");
            for(var w:level.getServer().getAllLevels())if(w!=level)check(w.getEntity(id)==null,label()+" unexpected copy");
            if(level.dimension()==Level.OVERWORLD)check(Mercenaries.dismiss(npc)&&npc.returningFromCombat
                &&home.equals(npc.destination)&&!roster.mercenaries(owner).contains(id),label()+" return");
        }
        void cleanup(){
            if(copy!=null&&!copy.isRemoved())copy.discard();
            if(!npc.isRemoved())npc.discard();
            roster.release(id,fault==Fault.CONFLICT?other:owner);
            for(var key:existing)roster.release(key,owner);
        }
    }

    @GameTest(maxTicks=100) public void contractsAfterReload(GameTestHelper h){
        var cases=new ArrayList<Case>();
        var forced=new ArrayList<ServerLevel>();
        var server=h.getLevel().getServer();
        for(var level:List.of(server.overworld(),server.getLevel(Level.NETHER),server.getLevel(Level.END))){
            if(level.setChunkForced(15,15,true))forced.add(level);
            level.getChunk(15,15);
        }
        h.runAtTickTime(5,()->{
            for(var key:List.of(Level.OVERWORLD,Level.NETHER,Level.END))
                for(var fault:Fault.values())cases.add(new Case(server.getLevel(key),fault,cases.size()));
        });
        h.runAtTickTime(25,()->{
            check(cases.size()==18,"All dimensions loaded");
            cases.forEach(Case::log);
            cases.forEach(Case::verify);
        });
        h.runAtTickTime(65,()->{
            try{cases.forEach(Case::resume);}
            finally{
                cases.forEach(Case::cleanup);
                forced.forEach(w->w.setChunkForced(15,15,false));
            }
            h.succeed();
        });
    }
}
