package com.tnc.animalclient;

import org.joml.Vector3f;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class VerifyRigs {
    public static void main(String[] args) throws Exception {
        var list=Rig.species();
        if (new HashSet<>(list).size()!=57) throw new AssertionError();
        int points=0, boxes=0;
        float max=0;
        Vector3f v=new Vector3f();
        for (String key:list) {
            String name=key.split(":")[1];
            Rig rig=new Rig(name);
            boxes+=rig.cubes.length;
            try(var image=new DataInputStream(Rig.resource("textures/"+name+".png"))) {
                if(image.readInt()!=0x89504e47) throw new AssertionError(name);
            }
            if(args.length==0) continue;
            try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(Path.of(args[0],name+".ref"))))) {
                for (Rig.Clip clip:rig.clips) {
                    int count=in.readUnsignedShort();
                    for (int i=0;i<count;i++) {
                        Arrays.fill(rig.pose,0);
                        clip.sample((float)i/(count-1),1,rig.pose);
                        rig.solve();
                        for(var cube:rig.cubes) for(int j=3;j<23;j+=5) {
                            float[] mesh=cube.mesh();
                            rig.joints[cube.joint()].transformPosition(mesh[j],mesh[j+1],mesh[j+2],v);
                            float d=v.distance(in.readFloat(),in.readFloat(),in.readFloat());
                            max=Math.max(max,d);
                            if(!(d<.002f)) throw new AssertionError(name+" frame "+i+" error "+d);
                            points++;
                        }
                    }
                }
                if(in.read()!=-1) throw new AssertionError(name);
            }
        }
        System.out.println("57 models, "+boxes+" cubes, "+points+" points, maximum error "+max);
    }
}
