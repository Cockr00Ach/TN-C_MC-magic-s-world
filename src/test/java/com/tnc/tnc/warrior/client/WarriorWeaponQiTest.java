package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.*;
import io.netty.buffer.Unpooled;
import java.util.HashSet;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WarriorWeaponQiTest {
    @Test void flyingBladesHaveBoundedGeometryAndRetainBothColoursOnTheWire(){
        var dim=ResourceLocation.fromNamespaceAndPath("minecraft","overworld");
        var buf=new FriendlyByteBuf(Unpooled.buffer());
        try {
            for(var flight:WarriorQiFlight.values()){
                if(flight==WarriorQiFlight.WAVE)continue;
                var style=WarriorWaveStyle.select("dragon_sword","LONGSWORD");
                var packet=new WarriorWavePacket(dim,Vec3.ZERO,new Vec3(0,0,1),false,true,
                        1.11,16,.44,flight.pack(0xeeffee),style.pack(0xacdfed),40,WarriorAnimation.SWORD_SWALLOW);
                buf.clear();
                packet.encode(buf);
                var received=WarriorWavePacket.decode(buf);
                assertEquals(packet,received);
                assertEquals(flight,WarriorQiFlight.unpack(received.core()));
                assertEquals(0xeeffee,received.core()&0xffffff);
                assertFalse(buf.isReadable());
                for(boolean near:new boolean[]{true,false})for(double age:new double[]{0,.25,5,12,20}){
                    int[] counts={0,0};
                    var mesh=new WarriorQiMesh((glow,p,c,a)->{
                        assertTrue(Double.isFinite(p.x()+p.y()+p.z()+a));
                        assertTrue(a>=0&&a<=1);
                        assertTrue(Math.abs(p.x())<3 && Math.abs(p.y())<3 && Math.abs(p.z())<4);
                        counts[glow?1:0]++;
                    },null,near,age,1,0xeeffee,0xacdfed);
                    new WarriorFlyingQi(mesh,near,age,0xeeffee,0xacdfed,style,flight.hand).draw(flight);
                    for(int count:counts)assertTrue(count>0&&count%4==0);
                    assertTrue(counts[0]+counts[1]<(near?1050:560),flight.name());
                }
            }
        } finally {buf.release();}
    }
    @Test void eachWeaponKeepsItsIdentityAndRgbWithoutChangingTheWireLength() {
        var identities=new HashSet<Integer>();
        var dimension=ResourceLocation.fromNamespaceAndPath("minecraft","overworld");
        var buf=new FriendlyByteBuf(Unpooled.buffer());
        try {
            for(var weapon:WarriorWeaponRanks.catalogue()){
                var pattern=WarriorWaveStyle.select(weapon.id(),weapon.branch().name());
                int edge=pattern.pack(0x55abdc);
                assertTrue(pattern.variant()>0,weapon.id());
                assertTrue(identities.add(edge),weapon.id());
                var old=new WarriorWavePacket(dimension,Vec3.ZERO,new Vec3(0,0,1),false,true,
                        1.1,12,1.4,0xabcdef,0x55abdc,90,WarriorAnimation.SWORD_SWALLOW);
                buf.clear();
                old.encode(buf);
                int length=buf.readableBytes();
                buf.clear();
                var packet=new WarriorWavePacket(dimension,old.origin(),old.direction(),old.ground(),old.crescent(),
                        old.speed(),old.range(),old.halfWidth(),old.core(),edge,old.startedAt(),old.animation());
                packet.encode(buf);
                assertEquals(length,buf.readableBytes());
                var read=WarriorWavePacket.decode(buf);
                assertEquals(packet,read);
                assertEquals(pattern,WarriorWaveStyle.unpack(read.edge()));
                assertEquals(old.edge(),read.edge() & 0xffffff);
                assertFalse(buf.isReadable());
            }
        } finally {buf.release();}
        assertNull(WarriorWaveStyle.unpack(0xaaffcc));
        assertNull(WarriorWaveStyle.unpack(0xffaaffcc));
    }
    @Test void sharedComboFamiliesStillPickTheirOwnGeometry(){
        assertEquals(WarriorWaveStyle.HALBERD,WarriorWaveStyle.select("fangtian_ji","SPEAR").style());
        assertEquals(WarriorWaveStyle.SCYTHE,WarriorWaveStyle.select("field_scythe","GREATSWORD").style());
        assertEquals(WarriorWaveStyle.GUANDAO,WarriorWaveStyle.select("crescent_guandao","GREATSWORD").style());
        assertEquals(WarriorWaveStyle.SABRE,WarriorWaveStyle.select("frost_katana","LONGSWORD").style());
        assertEquals(WarriorWaveStyle.SPEAR,WarriorWaveStyle.select("unknown","SPEAR").style());
    }
    @Test void lateAddedModWeaponsGetARecognizableSilhouetteFromTheirId(){
        assertEquals(WarriorWaveStyle.SABRE,WarriorWaveStyle.select("jade_saber_of_moon","LONGSWORD").style());
        assertEquals(WarriorWaveStyle.GUANDAO,WarriorWaveStyle.select("ancient_guan_dao","LONGSWORD").style());
        assertEquals(WarriorWaveStyle.HALBERD,WarriorWaveStyle.select("silver_fangtian_ji","SPEAR").style());
        assertEquals(WarriorWaveStyle.SCYTHE,WarriorWaveStyle.select("ashen_sickle","LONGSWORD").style());
        assertEquals(WarriorWaveStyle.HAMMER,WarriorWaveStyle.select("obsidian_maul","LONGSWORD").style());
        assertEquals(WarriorWaveStyle.BOW,WarriorWaveStyle.select("crystal_longbow","LONGSWORD").style());
    }
    @Test void differentWeaponsProduceDistinctGeometryEvenWithAllColoursRemoved(){
        var streams=new HashSet<Long>();
        for(var entry:WarriorWeaponRanks.catalogue()){
            var pattern=WarriorWaveStyle.select(entry.id(),entry.branch().name());
            long[] fingerprint={1};
            new WarriorQiMesh((lit,p,c,a)->{
                if(a>.05)fingerprint[0]=31*fingerprint[0]+p.hashCode();
            },null,true,3.35,1,0xccffff,0x55abdc).draw(WarriorQiMesh.Form.CUT,1,pattern);
            assertTrue(streams.add(fingerprint[0]),entry.id());
        }
    }
    @Test void frontsStayFiniteBoundedAndQuadAlignedAtBothDetailLevels(){
        for(var entry:WarriorWeaponRanks.catalogue()){
            var pattern=WarriorWaveStyle.select(entry.id(),entry.branch().name());
            for(boolean near:new boolean[]{true,false})for(double age:new double[]{0,.35,2.4,5,11.8,26}){
                for(var form:new WarriorQiMesh.Form[]{WarriorQiMesh.Form.VERTICAL,WarriorQiMesh.Form.SWEEP,
                        WarriorQiMesh.Form.CUT,WarriorQiMesh.Form.CRESCENT}){
                    int[] counts={0,0};
                    new WarriorQiMesh((glow,p,colour,a)->{
                        assertTrue(Double.isFinite(p.x()+p.y()+p.z()+a));
                        assertTrue(a>=0 && a<=1);
                        assertTrue(Math.abs(p.x())<4 && Math.abs(p.y())<4 && Math.abs(p.z())<6);
                        counts[glow?1:0]++;
                    },null,near,age,.92,0xccffff,0x55abdc).draw(form,age>4?-1:1,pattern);
                    for(int count:counts)assertTrue(count>0 && count%4==0);
                    assertTrue(counts[0]+counts[1]<(near?3800:1300),entry.id());
                }
            }
        }
    }
}
