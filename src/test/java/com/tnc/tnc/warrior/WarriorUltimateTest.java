package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.client.WarriorComboAnimations;
import java.util.*;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WarriorUltimateTest {
    @Test void catalogueRoutesAllSevenBranchesIncludingMythicNames(){
        var seen=EnumSet.noneOf(WarriorWeaponRanks.Branch.class);
        for(var entry:WarriorWeaponRanks.catalogue()){
            seen.add(entry.branch());
            var art=WarriorUltimates.forId("tnc:"+entry.id());
            assertNotNull(art,entry.id());
            assertEquals(10,art.keys().length(),entry.id());
            assertFalse(art.strokes().isEmpty(),entry.id());
            String expected=switch(entry.branch()){
                case SPEAR -> "spear";
                case SCYTHE -> "scythe";
                case HALBERD -> "halberd";
                default -> "";
            };
            assertEquals(expected,WarriorPolearmUltimates.kindForId("tnc",entry.id()),entry.id());
        }
        assertEquals(EnumSet.allOf(WarriorWeaponRanks.Branch.class),seen);
    }
    @Test void elementalVolleyIsCarriedByTheUltimatePacket(){
        var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            var packet=new WarriorAnimationPacket(17,(byte)WarriorAnimation.ULTIMATE.id(),
                    WarriorUltimates.DURATION,(byte)WarriorAnimationPacket.START,WarriorAnimationPacket.ELEMENTAL_VOLLEY);
            packet.encode(buf);
            assertEquals(packet,WarriorAnimationPacket.decode(buf));
        } finally {buf.release();}
    }
    @Test void everyWeaponHasUniqueChoreographyAndTenTapInput(){
        Set<String> keys=new HashSet<>(),names=new HashSet<>(),moves=new HashSet<>();
        assertEquals(31,WarriorUltimates.all().size());
        for(var art:WarriorUltimates.all()){
            assertEquals(10,art.keys().length());assertTrue(keys.add(art.keys()));assertTrue(names.add(art.name()));
            assertTrue(moves.add(art.strokes().toString()));
            var input=new WarriorUltimateInput();long now=10;
            for(int i=0;i<10;i++){assertEquals(i==9,input.push(art.id(),art.keys(),art.keys().charAt(i),now));now+=4;}
            var clip=WarriorComboAnimations.clip(WarriorAnimation.ULTIMATE,"tnc:"+art.id());assertNotNull(clip);
            assertEquals(4.8,clip.lengthSeconds(),.001);
            for(String bone:List.of("bone","head","armRight","armLeft","legRight","legLeft")){
                assertTrue(clip.moves(bone),art.id()+" missing "+bone);
                for(float x:clip.rotation(bone,4.8f))assertEquals(0,net.minecraft.util.Mth.wrapDegrees(x),.001);
            }
            int last=22;for(var stroke:art.strokes()){assertTrue(stroke.tick()>last);assertTrue(stroke.tick()<96);last=stroke.tick();}
        }
    }
    @Test void timeoutSwapAndSpamCannotCompleteInput(){
        var a=WarriorUltimates.forId("tnc:red_tassel_spear");var t=new WarriorUltimateInput();
        for(int i=0;i<9;i++)assertFalse(t.push(a.id(),a.keys(),a.keys().charAt(i),i*4));
        assertFalse(t.push(a.id(),a.keys(),a.keys().charAt(9),100));
        t.clear();for(int i=0;i<9;i++)t.push(a.id(),a.keys(),a.keys().charAt(i),i*4);
        assertFalse(t.push("different",a.keys(),a.keys().charAt(9),36));
        t.clear();for(char c:a.keys().toCharArray())assertFalse(t.push(a.id(),a.keys(),c,1));
    }
    @Test void thrustAndSweepHaveDifferentHitShapes(){
        var thrust=new WarriorUltimates.Stroke(26,"T",0,7,1);var orbit=new WarriorUltimates.Stroke(26,"O",0,7,1);
        Vec3 f=new Vec3(0,0,1);
        assertTrue(WarriorUltimates.contains(thrust,new Vec3(0,0,6),f));
        assertFalse(WarriorUltimates.contains(thrust,new Vec3(4,0,1),f));
        assertTrue(WarriorUltimates.contains(orbit,new Vec3(4,0,1),f));
        assertFalse(WarriorUltimates.contains(orbit,new Vec3(0,4,0),f));
    }
    @Test void spectralBladesHaveBoundedGeometryAndExpire(){
        var points=new ArrayList<WarriorTrailVolume.Point>();for(int i=0;i<64;i++)points.add(new WarriorTrailVolume.Point(Vec3.ZERO,new Vec3(i*.01,2,0),i));
        int[] quads={0};WarriorTrailVolume.Sink sink=(a,b,c,d,color,aa,ab,ac,ad)->{quads[0]++;assertTrue(ab>=0&&ab<.15);};
        WarriorBladeEcho.emit(points,64,100,8,0xffffff,sink);assertEquals(9,quads[0]);
        quads[0]=0;WarriorBladeEcho.emit(points,300,100,8,0xffffff,sink);assertEquals(0,quads[0]);
    }

    @Test void bothUltimatesForkAfterNineTapsAcrossTheHighRankCatalogue(){
        int count=0;
        Set<String> relics=new HashSet<>();
        for(var e:WarriorWeaponRanks.catalogue()){
            if(e.rank()<4)continue;
            if(BossRelicWeapons.isBossOnly(e.id()))assertTrue(relics.add(e.id()));
            else count++;
            String id="tnc:"+e.id();
            var a=WarriorUltimates.forId(id);
            var b=WarriorUltimates.technique(id,e.branch()).art(a);
            assertNotEquals(a.name(),b.name());
            assertEquals(a.keys().substring(0,9),b.keys().substring(0,9));
            assertNotEquals(a.keys(),b.keys());
            for(int fork=0;fork<=1;fork++){
                var input=new WarriorUltimateInput();
                String seq=(fork==0?a:b).keys();
                for(int i=0;i<10;i++)assertEquals(i<9?-1:fork,input.pushSlots(id,a.keys(),b.keys(),seq.charAt(i),i*3));
            }
            var lower=new WarriorUltimateInput();
            for(int i=0;i<10;i++)assertEquals(-1,lower.pushSlots(id,a.keys(),null,b.keys().charAt(i),i*3));
            var finale=b.strokes().get(4);
            assertEquals(86,finale.tick());
            assertTrue(WarriorUltimates.contains(finale,new Vec3(0,0,finale.radius()-.1),new Vec3(0,0,1)));
        }
        assertEquals(22,count);
        assertEquals(BossRelicWeapons.profiles().keySet(),relics);
        assertEquals("一剑开天门",WarriorUltimates.technique("tnc:cloudridge_jian",WarriorWeaponRanks.Branch.LONGSWORD).title);
        assertEquals("力劈华山",WarriorUltimates.technique("tnc:frost_katana",WarriorWeaponRanks.Branch.LONGSWORD).title);
        assertEquals("力劈华山",WarriorUltimates.technique("tnc:crescent_guandao",WarriorWeaponRanks.Branch.GREATSWORD).title);
    }

    @Test void specialSlotsAreDistinctAndRoundTrip(){
        for(int slot:new int[]{WarriorUltimates.ULTIMATE_SLOT_A,WarriorUltimates.ULTIMATE_SLOT_B}){
            assertNull(WarriorActionCue.of(slot));
            var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            try{
                var packet=new WarriorAnimationPacket(9,(byte)WarriorAnimation.ULTIMATE.id(),96,(byte)WarriorAnimationPacket.START,slot);
                packet.encode(buf);
                assertEquals(packet,WarriorAnimationPacket.decode(buf));
            }finally{buf.release();}
        }
    }
}
