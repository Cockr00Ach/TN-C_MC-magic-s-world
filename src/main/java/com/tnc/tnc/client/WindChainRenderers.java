package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.client.lightning.LightningBoltGeometry;
import com.tnc.tnc.client.lightning.LightningRenderTypes;
import com.tnc.tnc.client.lightning.LightningTheme;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.wind.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class WindChainRenderers {
    /**
     * ★ <b>风球</b>（2026-11-10 作者：「风球也可以优化一下」→ 之后纠正：
     * 「你应该是在原有的特效上加上这个线条去优化」）✓
     *
     * <h2>正确的做法：叠加，不是替换</h2>
     * 原有的 {@code WindConstructModels.orb(...)}（核心/笼子色带 + 内收环 + 风刃）
     * 和炸开时翻倒的 {@code cage} 是<b>作者已经认可的画面</b>，不该被删掉 ✗。
     * 现在两样都在，<b>线条只当"外面那层风"</b>：
     * <ul>
     *   <li>飞行 / 吸住：原有 {@code orb(...)} ＋ {@link WindBallLines#swirl} 的螺旋风线
     *       （半径略大于模型 ⇒ 像风裹在球外面转）✓</li>
     *   <li>压缩：球越缩越小，风线跟着挤 ⇒ 越吸越紧；压缩 >55% 补一下亮芯 ✓</li>
     *   <li>炸开：原有翻倒的 {@code cage} ＋ 新增的<b>冲击波环 + 径向风痕</b> ✓</li>
     * </ul>
     *
     * <p>⚠️ 线条画在<b>世界尺度</b>（半径 = {@code WindBallEntity.radius()}），
     * 不走原模型的 {@code poseStack.scale(r,r,r)} —— 否则会被缩放两次 ✗。
     */
    public static final class Ball extends EntityRenderer<WindBallEntity>{
        public Ball(EntityRendererProvider.Context c){super(c);}
        @Override public ResourceLocation getTextureLocation(WindBallEntity e){return LightningRenderTypes.WHITE_TEXTURE;}
        @Override public void render(WindBallEntity e,float yaw,float partial,PoseStack p,MultiBufferSource b,int light){
            int rank=e.tier(),phase=e.phase();
            double age=e.phaseAge(partial);
            if(rank==5&&phase==1){
                RitualDraw.eye(p,b,age,e.radius(partial),e.fullRadius());
                return;
            }
            var m=TempestDraw.surface(p,b,rank,age,1);
            if(phase==2)m.burst(e.blastRadius(),Math.min(1,age/12));
            else m.pressure(e.fullRadius(),e.radius(partial),phase==1?Math.min(1,age/WindChainRules.compressionTicks(rank)):0,phase==0);
        }
    }
    public static final class Volley extends EntityRenderer<WindVolleyEntity>{
        public Volley(EntityRendererProvider.Context c){super(c);}
        @Override public ResourceLocation getTextureLocation(WindVolleyEntity e){return TextureAtlas.LOCATION_BLOCKS;}
        @Override public void render(WindVolleyEntity e,float yaw,float partial,PoseStack p,MultiBufferSource b,int light){
            double age=e.visualAge(partial);float alpha=(float)Math.min(1,age/8);
            if(e.tier()>=1){p.pushPose();var marker=e.aimPoint().subtract(e.position());p.translate(marker.x,marker.y+.05,marker.z);WindSolidModels.seal(e.tier()==5?34:5+e.tier(),age,alpha,p,b);p.popPose();}
            for(int slot=0;slot<e.count();slot++){
                double end=e.endTime(slot);
                if(!e.visible(slot,age)||e.done(slot)&&age<end)continue;
                WindWeaponTrails.volley(e,slot,age,p,b,alpha);
                var at=e.weaponAt(slot,age).subtract(e.position());
                var direction=e.direction(slot,age);
                if(direction.lengthSqr()<.001)direction=new net.minecraft.world.phys.Vec3(0,-1,0);
                p.pushPose();p.translate(at.x,at.y,at.z);
                p.mulPose(new Quaternionf().rotationTo(0,0,1,(float)direction.x,(float)direction.y,(float)direction.z));
                float scale=WindChainRules.modelScale(e.tier())*e.bossScale();p.scale(scale,scale,scale);
                float fade=(float)Math.max(0,Math.min(1,(end+8-age)/8));
                WindConstructModels.phantomWeapon(e.weaponForm(slot),age,p,b,alpha*fade,true);p.popPose();
            }
            // A bounded set of inward cutting currents, rather than making the weapons lunge.
            if(e.tier()<5&&age>=38&&age<100){
                int cuts=Math.min(6,e.count());
                for(int i=0;i<cuts;i++){
                    int slot=i*e.count()/cuts;double t=((age-38+i*2)%12)/12;
                    var start=e.orbitPoint(slot,age);var end=e.aimPoint().add(0,1.3,0);
                    var at=start.lerp(end,t).subtract(e.position());var direction=end.subtract(start).normalize();
                    p.pushPose();p.translate(at.x,at.y,at.z);
                    p.mulPose(new Quaternionf().rotationTo(0,0,1,(float)direction.x,(float)direction.y,(float)direction.z));
                    float s=.65F+e.tier()*.16F;p.scale(s,s,s);
                    WindConstructModels.draw("crescent",p,b,(float)(Math.sin(t*Math.PI)*.55));p.popPose();
                }
            }
        }
    }
}
