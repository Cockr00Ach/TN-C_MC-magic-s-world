package com.tnc.animalclient;

import org.joml.Matrix4f;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** One shared bind mesh. Positions are local to the owning joint, angles in radians. */
final class Rig {
    record Cube(int joint, boolean wool, float[] mesh) {}
    record Clip(float seconds, int intervals, float[] keys) {
        void add(float age, float weight, float[] target) {
            if (weight <= 0) return;
            float phase = (age % seconds) / seconds;
            sample(phase < 0 ? phase + 1 : phase, weight, target);
        }
        void sample(float phase, float weight, float[] target) {
            float pos = phase * intervals;
            int frame = Math.min((int)pos, intervals - 1);
            float mix = pos - frame;
            int first = frame * target.length, next = first + target.length;
            for (int i=0; i<target.length; i++) {
                float a = keys[first+i];
                target[i] += weight * (a + (keys[next+i]-a)*mix);
            }
        }
    }
    static InputStream resource(String path) throws IOException {
        var stream = Rig.class.getResourceAsStream("/assets/tncanimals/"+path);
        if (stream == null) throw new FileNotFoundException(path);
        return new BufferedInputStream(stream);
    }
    // TN-C already owns their GeckoLib gait controller, seat anchors and first-person camera.
    static boolean usesLandMountRenderer(String id) {
        return switch (id) {
            case "tnc:rainbow_unicorn", "tnc:mountain_goat", "tnc:snow_wolf" -> true;
            default -> false;
        };
    }

    static List<String> species() throws IOException {
        try (var r = new BufferedReader(new InputStreamReader(resource("species.txt"), StandardCharsets.US_ASCII))) {
            return r.lines().toList();
        }
    }
    private static float[] read(DataInputStream in,int size) throws IOException {
        float[] a = new float[size];
        for (int i=0;i<size;i++) {
            a[i] = in.readFloat();
            if (!Float.isFinite(a[i])) throw new IOException("Non-finite value");
        }
        return a;
    }

    final float length;
    final int neck;
    final int[] parent;
    final float[][] pivot;
    final Cube[] cubes;
    final Clip[] clips = new Clip[3];
    final Matrix4f[] joints;
    final float[] pose;

    Rig(String id) throws IOException {
        try (var in = new DataInputStream(resource("rigs/"+id+".bin"))) {
            if (in.readInt()!=0x544e4302) throw new IOException(id);
            length = in.readFloat();
            int n=in.readUnsignedShort();
            parent=new int[n];
            pivot=new float[n][];
            joints=new Matrix4f[n];
            pose=new float[6*n];
            cubes=new Cube[in.readUnsignedShort()];
            neck=in.readShort();
            if (neck>=n || neck< -1) throw new IOException(id+" neck");
            for (int i=0;i<n;i++) {
                parent[i]=in.readShort();
                if (parent[i]>=i || parent[i]<-1) throw new IOException(id+" joint");
                pivot[i]=read(in,3);
                joints[i]=new Matrix4f();
            }
            for (int i=0;i<cubes.length;i++) {
                cubes[i]=new Cube(in.readUnsignedShort(),in.readBoolean(),read(in,6*23));
                if (cubes[i].joint>=n) throw new IOException(id+" mesh");
            }
            for (int i=0;i<3;i++) {
                float seconds=in.readFloat();
                int count=in.readUnsignedShort();
                if (!(seconds>0 && count>0 && count<=256)) throw new IOException(id+" clip");
                clips[i]=new Clip(seconds,count,read(in,(count+1)*pose.length));
            }
            if (in.read()!=-1) throw new IOException(id+" trailing data");
        }
    }

    void solve() {
        for (int i=0;i<parent.length;i++) {
            int j=i*6;
            Matrix4f m=joints[i];
            if (parent[i]<0) m.identity();
            else m.set(joints[parent[i]]);
            float[] p=pivot[i];
            m.translate(p[0]+pose[j],p[1]+pose[j+1],p[2]+pose[j+2])
             .rotateZYX(pose[j+5],pose[j+4],pose[j+3]);
        }
    }
}
