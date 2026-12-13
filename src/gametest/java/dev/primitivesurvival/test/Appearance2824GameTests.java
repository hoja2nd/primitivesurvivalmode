package dev.primitivesurvival.test;
import dev.primitivesurvival.appearance.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;

public final class Appearance2824GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    @GameTest public void sortedSkinChoicesKeepEveryStoredPaletteAndId(GameTestHelper h){
        int[] expected={6,8,7,0,9,10,1,11,3,2,13,12,14,4,15,5,16,17};int current=AppearanceCatalog.firstSkin();var seen=new HashSet<Integer>();
        for(int n:expected){check(h,current==n&&seen.add(n),"Explicit eighteen-shade light-to-dark sequence");current=AppearanceCatalog.cycle(0,current,1);}
        check(h,current==6&&AppearanceCatalog.cycle(0,6,-1)==17,"Both ends wrap correctly");check(h,AppearanceCatalog.id(0,2).equals("warm")&&AppearanceCatalog.id(0,17).equals("deep_neutral")&&AppearanceProfile.DEFAULT.skin()==2,"Stored IDs and default profiles are never remapped");
        for(int i=0;i<18;i++)check(h,AppearanceCatalog.cycle(0,AppearanceCatalog.cycle(0,i,1),-1)==i,"Reverse preserves every stored choice");h.succeed();
    }
    @GameTest public void onlyServerInitialCreationBlocksActualAnimalDamageAndCancelOrCommitReleasesIt(GameTestHelper h){
        var p=Molar2812GameTests.player(h);p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());p.doTick();var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);wolf.setNoAi(true);h.getLevel().addFreshEntity(wolf);
        p.setInvulnerableTime(0);p.damageCooldownTime=0;float before=p.getHealth();p.hurtServer(h.getLevel(),p.damageSources().mobAttack(wolf),2);check(h,p.getHealth()<before,"No profile alone grants no invulnerability");p.setHealth(before);p.setInvulnerableTime(0);p.damageCooldownTime=0;
        PlayerAppearance.beginCreation(p);check(h,PlayerAppearance.protectedCreation(p)&&!p.getAbilities().invulnerable,"Only server-issued initial creation activates the temporary damage gate");p.hurtServer(h.getLevel(),p.damageSources().mobAttack(wolf),2);check(h,p.getHealth()==before,"Actual native animal damage is blocked during creation");check(h,!PlayerAppearance.accept(p,AppearanceProfile.DEFAULT.with(0,-1))&&PlayerAppearance.protectedCreation(p),"Rejected submission keeps the open creator protected");
        PlayerAppearance.finishCreation(p);p.hurtServer(h.getLevel(),p.damageSources().mobAttack(wolf),2);check(h,p.getHealth()<before&&!PlayerAppearance.protectedCreation(p)&&PlayerAppearance.get(p)==null,"Cancel releases protection without saving an appearance");
        PlayerAppearance.beginCreation(p);check(h,PlayerAppearance.accept(p,AppearanceProfile.DEFAULT)&&!PlayerAppearance.protectedCreation(p),"Commit releases protection immediately");PlayerAppearance.beginCreation(p);check(h,!PlayerAppearance.protectedCreation(p),"A saved character cannot obtain initial protection");wolf.discard();h.succeed();
    }
}
