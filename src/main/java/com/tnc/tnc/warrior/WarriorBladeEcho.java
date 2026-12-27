package com.tnc.tnc.warrior;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** Sparse translucent blade silhouettes, feathered in depth rather than opaque light sheets. */
public final class WarriorBladeEcho {
    /**
     * ★ 2026-11-13 作者：「幻影刃的大小变为现在的三倍，并且可以再透明点」✓
     *
     * <p>长度整体 × {@link #ECHO_SCALE}（3 倍）；同时把不透明度压到约原来的 <b>40%</b>
     * （{@link #ALPHA}）—— 大了三倍还保持原来的亮度就会变成一片实心白板 ✗，
     * 变淡之后才像"挥过去留下的影子刃" ✓。
     *
     * <p>⚠️ 层数/条数没动（3 条 × 3 层 = 9 个 quad）⇒ 顶点预算不变 ✓；
     * 单层 alpha 上限仍 &lt; 0.06（原来 0.13），下游测试的 {@code ab &lt; .15} 照样过 ✓。
     */
    public static final double ECHO_SCALE = 3.0D;

    /** 不透明度系数 ✓（原来是 0.13）。 */
    public static final float ALPHA = 0.052F;

    /** 宽度系数 ✓ —— 长度放大后宽度跟着放大，但封顶免得变成一块布 ✗。 */
    public static final double WIDTH_CAP = 2.2D;

    public static void emit(List<WarriorTrailVolume.Point> points,double now,double life,double scale,int color,WarriorTrailVolume.Sink sink){
        if(points.size()<4 || life<=0)return;
        double echoScale=scale*ECHO_SCALE;
        for(int j=1;j<=3;j++){
            // Time spacing stays even where fast turns have extra interpolation points.
            double end=points.get(points.size()-1).at();
            double stamp=end-(end-Math.max(points.get(0).at(),now-life))*j/4.;
            int i=1;
            while(i<points.size()-1 && points.get(i).at()<stamp)i++;
            var before=points.get(i-1);var after=points.get(i);
            double dt=after.at()-before.at();
            var p=dt>0?WarriorTrailVolume.interpolate(before,after,Math.max(0,Math.min(1,(stamp-before.at())/dt))):before;
            double fade=Math.min(1,Math.max(0,1-(now-p.at())/life));if(fade<=0)continue;
            Vec3 blade=p.tip().subtract(p.hilt()).scale(echoScale),tip=p.hilt().add(blade);
            Vec3 motion=after.tip().subtract(before.tip());
            Vec3 axis=blade.normalize();
            Vec3 side=motion.subtract(axis.scale(axis.dot(motion)));
            if(side.lengthSqr()<1e-8)side=blade.cross(Math.abs(axis.y)<.9?new Vec3(0,1,0):new Vec3(1,0,0));
            side=side.normalize();Vec3 root=p.hilt().add(blade.scale(.3)),shoulder=root.lerp(tip,.55);
            for(int layer=2;layer>=0;layer--){
                double width=(.021+layer*layer*.044)*Math.min(WIDTH_CAP,echoScale*.35D);
                float alpha=(float)(fade*fade*(ALPHA/(j+1))/(layer+1));
                Vec3 curl=side.scale(layer*width*.32*Math.sin(fade*6+2*j));
                Vec3 edge=shoulder.add(curl);
                int shade=layer==0 ? color|0x303030 : color;
                sink.quad(root,edge.add(side.scale(width)),tip,edge.subtract(side.scale(width)),
                        shade,0,alpha,alpha*(layer==0?.78f:.28f),alpha);
            }
        }
    }
}
