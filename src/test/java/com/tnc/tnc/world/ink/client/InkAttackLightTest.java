package com.tnc.tnc.world.ink.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InkAttackLightTest {
    @Test void compactColumnsRetainWidthAndFadeInside(){
        var origin=net.minecraft.world.phys.Vec3.ZERO;
        for(var end:new net.minecraft.world.phys.Vec3[]{origin.add(0,-80,0),origin.add(0,0,-80),origin.add(40,-40,-40)}){
            int[] vertices={0};
            var fx=new InkAttackLight(new org.joml.Matrix4f(),(x,y,z,c,a,u,v)->{
                var p=new net.minecraft.world.phys.Vec3(x,y,z);
                double r=p.cross(end.normalize()).length();
                assertTrue(r>4.8&&r<5.71);
                assertTrue(a>0&&a<.1);
                vertices[0]++;
            });
            fx.column(origin,end,5.7,65,1);
            assertEquals(480,vertices[0]);
            fx.column(origin,origin,5.7,65,1);
            fx.column(origin,end,5.7,65,0);
            assertEquals(480,vertices[0]);
        }
    }
    @Test void movingStrokesAreFiniteAndBounded(){
        var origin=net.minecraft.world.phys.Vec3.ZERO;
        int[] count=new int[2];
        var light=new InkAttackLight(new org.joml.Matrix4f().translation(0,0,-75),(x,y,z,c,a,u,v)->{
            assertTrue(Float.isFinite(x+y+z)&&z<-1&&a>=0&&a<=1);
            assertTrue(u>=0&&u<=1&&v>=0&&v<=1);
            count[(int)c]++;
        });
        light.orbit(origin,9,45,1);
        light.spark(origin,4,1,45);
        light.stream(origin,origin.add(15,10,0),45,4);
        assertTrue(count[0]>0&&count[1]>0&&count[0]+count[1]<2400);
        int total=count[0]+count[1];
        light.stream(origin,origin,60,1);
        light.orbit(origin.add(0,0,100),5,45,1);
        assertEquals(total+24*3*12,count[0]+count[1]);
    }
    @Test void clipsBehindCameraAndLimitsNearFlashes(){
        assertEquals(0f,InkAttackLight.span(20,-10));
        assertEquals(0f,InkAttackLight.span(20,1));
        assertEquals(.16f,InkAttackLight.span(20,2),.001f);
        assertEquals(2f,InkAttackLight.span(2,80));
    }
}
