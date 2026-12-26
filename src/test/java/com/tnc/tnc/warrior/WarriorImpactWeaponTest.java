package com.tnc.tnc.warrior;

import java.util.HashSet;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WarriorImpactWeaponTest {
    private static final String[][] EXAMPLES={{"ashwood_jian","LONGSWORD"},{"frost_katana","LONGSWORD"},
            {"greatsword","GREATSWORD"},{"crescent_guandao","GREATSWORD"},
            {"hammer","HAMMER"},{"spear","SPEAR"},{"sky_halberd","HALBERD"},
            {"eclipse_scythe","SCYTHE"},{"ember_bow","BOW"}};

    @Test void contactSilhouettesStayDistinctAndBounded() {
        var fingerprints=new HashSet<Long>();
        for (var example : EXAMPLES) {
            var pattern=WarriorWaveStyle.select(example[0],example[1]);
            long[] fingerprint={17};
            var mesh=WarriorImpactShape.build(3,.27f,0x68bce8,41,true,pattern);
            assertFalse(mesh.isEmpty(),pattern.style().name());
            for (var q : mesh) for (var point : new net.minecraft.world.phys.Vec3[]{q.a(),q.b(),q.c(),q.d()}) {
                assertTrue(Double.isFinite(point.lengthSqr()),pattern.style().name());
                assertTrue(point.length()<4,pattern.style().name());
                fingerprint[0]=fingerprint[0]*31+point.hashCode();
            }
            assertTrue(fingerprints.add(fingerprint[0]),pattern.style().name());
        }
    }

    @Test void packedImpactColourKeepsRgbAndRecoversWeaponPattern() {
        for (var example : EXAMPLES) {
            var pattern=WarriorWaveStyle.select(example[0],example[1]);
            int packed=pattern.pack(0x12abef);
            assertEquals(0x12abef,packed&0xffffff);
            assertEquals(pattern,WarriorWaveStyle.unpack(packed));
        }
    }

    @Test void exportImpactSignatureSheet() throws Exception {
        var svg=new StringBuilder("<svg xmlns='http://www.w3.org/2000/svg' width='1440' height='320' viewBox='0 0 1440 320'><rect width='1440' height='320' fill='#111b2a'/>");
        String[] labels={"长剑","太刀","重剑","偃月刀","战锤","长枪","战戟","战镰","弓"};
        for(int i=0;i<EXAMPLES.length;i++) {
            var pattern=WarriorWaveStyle.select(EXAMPLES[i][0],EXAMPLES[i][1]);
            int x=i*160+80;
            svg.append("<text x='").append(x-35).append("' y='26' fill='#dceaf1' font-size='16'>").append(labels[i]).append("</text>");
            for(var q:WarriorImpactShape.build(3,.27f,0x68bce8,41,true,pattern)) {
                svg.append("<polygon points='");
                for(var v:new net.minecraft.world.phys.Vec3[]{q.a(),q.b(),q.c(),q.d()})
                    svg.append(x+v.x*64).append(',').append(178-v.y*64).append(' ');
                svg.append("' fill='#").append(String.format("%06x",q.color()&0xffffff)).append("' opacity='").append(q.alpha()).append("'/>");
            }
        }
        svg.append("</svg>");
        var path=Path.of("docs/previews/warrior-impact-signatures.svg");
        Files.createDirectories(path.getParent());Files.writeString(path,svg.toString());
    }
}
