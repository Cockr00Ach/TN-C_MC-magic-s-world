package com.tnc.tnc.life.routes.mech;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;

final class SkyInstruments {
    private static int lastControls;
    private static final DustParticleOptions ION=new DustParticleOptions(new Vector3f(.25f,.88f,1),.75f);
    static void input(Minecraft mc,boolean worn){
        var p=mc.player;
        boolean active=worn&&p.isFallFlying();
        int bits=0;
        if(active&&mc.screen==null){
            var keys=mc.options;
            if(p.isShiftKeyDown()){
                if(keys.keyUp.isDown())bits|=2;
                if(keys.keyDown.isDown())bits|=4;
                if(keys.keyLeft.isDown())bits|=8;
                if(keys.keyRight.isDown())bits|=16;
                if(keys.keyJump.isDown())bits|=32;
            }else if(keys.keyJump.isDown())bits=1;
        }
        if(lastControls!=bits||bits!=0&&p.tickCount%6==0){
            SkyFlight.controls(p,bits);
            MechNetwork.throttle(bits);
            lastControls=bits;
        }
        if(!active||mc.isPaused()||p.getDeltaMovement().lengthSqr()<3)return;
        var v=p.getDeltaMovement().normalize();
        var side=v.cross(new net.minecraft.world.phys.Vec3(0,1,0)).normalize();
        for(int sign:new int[]{-1,1}){
            var q=p.position().subtract(v.scale(1.3)).add(side.scale(sign*.39)).add(0,.4,0);
            mc.level.addParticle(ION,q.x,q.y,q.z,-v.x*.25,-v.y*.25,-v.z*.25);
        }
    }
    static void text(Minecraft mc,GuiGraphics g,String s,int x,int y,int color){
        g.drawString(mc.font,s,x-mc.font.width(s)/2,y,color,false);
    }
    static void draw(Minecraft mc,GuiGraphics g,ItemStack suit){
        var p=mc.player;var t=suit.getOrCreateTag();
        boolean air=p.isFallFlying();
        int mode=SkyFlight.mode(p,suit),cx=g.guiWidth()/2,cy=g.guiHeight()/2;
        int y=g.guiHeight()-90,cyan=0xff86f6ef,ice=0xffe8fdff,dim=0xff78a8ba;
        int charge=Math.max(0,Math.min(12000,t.getInt("ChargedMana")));
        int accent=charge<1200&&!p.isCreative()?0xffff9355:cyan;
        var v=p.getDeltaMovement();
        int speed=(int)Math.round(v.length()*20);
        String state=switch(mode){case 0->SkyFlight.hovering(p)?"悬停":"制动";case 2->"加力";default->"巡航";};
        if(!air)state=charge==0&&!p.isCreative()?"待充能":"待机";
        if(air&&SkyFlight.meteorActive(mode,v.length(),false)){
            state="流星";
            accent=0xffffbe72;
        }
        int width=Math.min(125,cx-6);
        g.fillGradient(cx-width,y,cx+width,y+33,0x90203647,0xd306121e);
        g.fill(cx-width,y,cx+width,y+1,0x6652d4f7);
        g.fill(cx-23,y,cx+23,y+2,accent);
        for(int side:new int[]{-1,1}){
            int x=cx+side*width;
            for(int i=0;i<8;i++)g.fill(x+i*(-side),y+32-i,x+i*(-side)+1,y+34-i,accent);
        }
        text(mc,g,"SPD  "+speed+" m/s",cx-width*2/3,y+6,ice);
        text(mc,g,state,cx,y+6,accent);
        text(mc,g,"ALT  "+p.getBlockY()+" m",cx+width*2/3,y+6,ice);
        text(mc,g,p.isCreative()?"MANA  ∞":"M  "+charge,cx-width*2/3,y+18,accent);
        text(mc,g,"热 "+Math.min(100,t.getInt("MechHeat")/10)+"%",cx,y+18,dim);
        text(mc,g,"V/S  "+Math.round(v.y*20),cx+width*2/3,y+18,cyan);
        for(int i=0;i<32;i++){
            int x=cx-width+10+i*(width*2-20)/32;
            g.fill(x,y+29,x+Math.max(1,(width*2-20)/32-1),y+31,p.isCreative()||i*12000<charge*32?accent:0xff244452);
        }
        if(!air){
            var hand=p.getMainHandItem();
            String detail;
            if(hand.getItem() instanceof ZeroGunItem){
                var form=ZeroGunItem.form(hand);
                detail=form.name+" / "+form.spellName+" · "+(int)ZeroRules.seconds(charge)+"s";
            }else{
                detail=MechRules.ELEMENTS[Math.floorMod(t.getInt("MechElement"),7)]+"晶铳  "+
                    MechClient.DASH.getTranslatedKeyMessage().getString()+"推进  "+
                    MechClient.SHIELD.getTranslatedKeyMessage().getString()+"屏障";
            }
            text(mc,g,detail,cx,y-11,ice);
        }else if(cy>102){
            int bearing=Math.floorMod(Math.round(p.getYRot())+180,360);
            for(int d=-50;d<=50;d++){
                int deg=(bearing+d+360)%360;if(deg%5!=0)continue;
                int x=cx+d*2;
                g.fill(x,17,x+1,deg%30==0?24:20,deg%30==0?ice:dim);
                if(deg%30==0)text(mc,g,switch(deg){case 0->"N";case 90->"E";case 180->"S";case 270->"W";default->""+deg;},x,6,ice);
            }
            g.fill(cx-2,24,cx+3,26,accent);
            for(int i=-2;i<=2;i++){
                int h=cy+i*13+Math.round((p.getXRot()%10)*1.3f);
                g.fill(cx-41,h,cx-28,h+1,0x8999eeee);
                g.fill(cx+28,h,cx+41,h+1,0x8999eeee);
            }
        }
    }
}
