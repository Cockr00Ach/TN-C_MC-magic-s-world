package com.tnc.tnc.client;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.magic.MagicStone;
import com.tnc.tnc.magic.MagicStoneData;
import com.tnc.tnc.mount.client.SnowWolfStaminaOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraft.world.effect.MobEffects;

/** Two rows above the hotbar. Vitals on the left, tempering and mana on the right. */
@Mod.EventBusSubscriber(modid = TNMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MagicStoneHud {

    // ---------------- 版面常量（想挪位置改这里） ----------------

    /** 魔法石图标的边长（只给物品栏那个入口按钮用，见 {@link #drawStone}）。 */
    static final int ICON_SIZE = 16;

    /**
     * 魔力条贴图的原始尺寸 —— <b>和包内那套血条/饱食度贴图一模一样大</b>
     * （whisperingstatusbar 的 health_*.png / food_*.png 都是 168x26）。
     * 贴图里已经画好了左边的魔法石、右边的闪电和金框，所以我们什么都不用再画。
     */
    private static final int TEX_W = 168;
    private static final int TEX_H = 26;

    /**
     * 游戏里实际画多大 = 贴图的一半（84x13）。
     *
     * <p>这不是我们随便定的：**包里的血条/饱食度就是按 0.5 倍画的**
     * （量过：饱食度那条在屏幕上是 84 像素宽、13 像素高，贴图是 168x26）。
     * 照抄这个比例，我们的条子才和上面的护甲条/下面的饱食度严丝合缝。
     */
    private static final int BAR_W = TEX_W / 2;
    private static final int BAR_H = TEX_H / 2;

    private static final int STATUS_ROW_MARGIN = 39;

    /**
     * 这个包的状态条一行有多高（实测 11 像素）—— 包内护甲条在 {@code 高-61}、
     * 血条/饱食度在 {@code 高-50}，差的这 11 就是"往上挪一行"的步长。
     */
    private static final int PACK_BAR_ROW_HEIGHT = 11;

    /** 饱食度那一行贴图框的上沿（实测 高-50）。 */
    private static final int HUNGER_ROW_TOP_MARGIN = STATUS_ROW_MARGIN + PACK_BAR_ROW_HEIGHT;

    /**
     * 魔力条贴图框：紧贴在饱食度贴图框正上方，一像素不差（{@code 高-63 .. 高-50}）。
     *
     * <p>步长用 {@link #BAR_H}（13）而不是那个 11：11 是"轨道"之间的间距，
     * 贴图框本身是 13 高，包里的框就是紧挨着码的（量过护甲框 297..310、
     * 饱食度框 310..323）。所以我们的框正好落在**护甲条那一行的右半边**。
     */
    /** 磨砺条贴图框：**上面那一行**（高-63..高-50）—— 用户定的版面是"磨砺条右上"。 */
    private static final int TEMPERING_BAR_TOP_MARGIN = HUNGER_ROW_TOP_MARGIN + BAR_H;

    /** 魔力条贴图框：**下面那一行**（高-50..高-37）—— 用户定的版面是"魔力条右下"。 */
    private static final int MANA_BAR_TOP_MARGIN = HUNGER_ROW_TOP_MARGIN;

    /** 魔力条左边界相对屏幕中心的偏移：左端和饱食度的贴图框对齐（{@code 宽/2 + 11}）。 */
    private static final int MANA_BAR_X_OFFSET = 11;

    // ---------------- 磨砺条（护甲条，用户起的名字：Temperingbar） ----------------
    //
    // 用户画的 Temperingbar：一把剑 —— 剑柄/护手是左侧装饰，剑身是轨道。
    //
    // ⚠️ 这条**本来是 whisperingstatusbar 画的**（左上角那个 7/20）。我们没有去引它的内部
    // 实现（那是第三方 All Rights Reserved 的 mod，也不该依赖它的类），而是自己按
    // **实测出来的同一行、左右对称的位置**画一条盖上去：
    //   · 行 = 和魔力条同一行（高-63..高-50，包里护甲就在这一行的左半边）
    //   · 左边 = 宽/2 - 95（魔力条是 宽/2 + 11，正好镜像）
    // 如果哪天看到"两条护甲条"，那就是位置差了几像素，调 TEMPERING_BAR_X_OFFSET 就行。
    private static final ResourceLocation TEMPERING_BAR_EMPTY =
            ResourceLocation.fromNamespaceAndPath(TNMod.MODID, "textures/gui/armor_bar/temperingbar_empty.png");

    /** 剑身（轨道）在贴图里的范围：量出来的 u 65..166 / v 14..21，左边 0..64 是剑柄护手。 */

    /** 护甲条左边界相对屏幕中心的偏移（和魔力条的 +11 左右对称）。 */
    private static final int TEMPERING_BAR_X_OFFSET = 11;   // 和魔力条一样贴右半边

    /** 原版护甲满值（10 颗图标 x 2 点）。超过就按实际值当上限。 */
    private static final int VANILLA_ARMOR_MAX = 20;

    /**
     * 我们这一层画在 z = +75。
     *
     * <p>⚠️ 这是"魔法石被聊天框吃掉"的真正原因，非常反直觉，别再踩：
     * <ol>
     *   <li>原版聊天框的<b>暗底画在 z = +50</b>、<b>聊天文字画在 z = +100</b>
     *       （{@code ChatComponent.render} 里连着两次 {@code pose().translate(0, 0, 50)}）。</li>
     *   <li>GUI 用的渲染类型是 <b>带深度测试 + 还会写深度</b>的：
     *       {@code RenderType.GUI} 显式设了 {@code LEQUAL_DEPTH_TEST}，
     *       而 {@code CompositeState} 的默认写入掩码就是 {@code COLOR_DEPTH_WRITE}。</li>
     *   <li>我们挂在 {@code RenderGuiEvent.Post} 上，也就是聊天框<b>之后</b>才画，
     *       如果按默认的 z = 0 画，凡是落进聊天框暗底矩形里的像素都会
     *       <b>深度测试失败直接被丢掉</b> —— 不是"被压暗"，是<b>整块消失</b>。</li>
     * </ol>
     * 用户看到的就是"中心的魔法石被遮住了"，而且之前是"被遮到了一半、就少了一半"
     * —— 少的那一半正好是落在暗底矩形里的那一半。
     *
     * <p>所以抬到 75：<b>压过暗底（50），但仍低于聊天文字（100）</b>。
     * 结果就是条子和宝石永远看得见，而聊天文字也永远不会被我们挡住
     * （文字比我们更靠前，它要盖我们就盖）。位置一动都不用改。
     */
    private static final float HUD_Z = 75.0F;

    // ---------------- 贴图 ----------------
    //
    // 条子本体是贴图画好的（左：魔法石；中：轨道；右：闪电；外面套金框），
    // 我们只负责"按比例把中间那段轨道填起来" + 把数字压上去。
    //
    // 三个关键点：
    //  1. 用**带贴图尺寸的 blit 重载**。不带尺寸的那个假设贴图是 256x256，会采样错位。
    //  2. 贴图按 0.5 倍画（168x26 -> 84x13），和包内血条/饱食度一致，见 BAR_W / BAR_H。
    //     这一步要用带 uWidth/vHeight 的那个重载（目标尺寸和取样尺寸可以不同）。
    //  3. 轨道按原图空槽与满槽之间的单行差异绘制。
    private static final ResourceLocation MANA_BAR_EMPTY =
            ResourceLocation.fromNamespaceAndPath(TNMod.MODID, "textures/gui/mana_bar/thundermagicbar_empty.png");

    // ---------------- 配色（只给代码画的部分用：中间那颗魔法石图标、条上的数字） ----------------
    //
    // 条子本体已经全是贴图了，这几个颜色现在只管「中间那颗魔法石」和「条上的数字」。
    // 数字要白字带阴影：轨道底色是紫色，白字在任何填充比例下都清楚。
    // 菱形取中高亮度，是因为它可能要压在聊天框暗底上，深紫蒙一层就糊成黑色了。

    /** 中间那颗菱形的外描边。 */
    private static final int COLOR_BORDER = 0xFFB9A7FF;
    private static final int COLOR_FILL = 0xFF9C86F5;
    private static final int COLOR_FILL_TOP = 0xFFE4DCFF;
    private static final int COLOR_TEXT = 0xFFFFFFFF;

    /** 页号提示里"切页"那半段的颜色（比页号暗一点，不抢视线）。 */
    private static final int COLOR_PAGE_HINT = 0xFFBFBFBF;

    /** 页号文字缩放：比条上的数字再小一档，免得盖住护甲条那一行。 */
    private static final float PAGE_TEXT_SCALE = 0.5F;

    /**
     * 条上数字的缩放 —— 想调字号就改这一个数。
     *
     * <p>为什么默认 0.5：<b>包内血条/饱食度的数字也是缩过的</b>。量过它们的数字高度
     * （GUI 缩放 3 的截图里）只有 10~13 物理像素，而原版字体 1.0 倍的数字是 7 GUI 像素高
     * = 21 物理像素 —— 反推回去大约就是 0.5 倍。所以 1.0 会明显比上下两条的字号大一圈，
     * 0.5 才和它们一致。
     *
     * <p>常用值：{@code 0.5}（和包内一致）、{@code 0.75}（更清楚）、{@code 1.0}（原版字号，
     * 会撑满整条）。数字是用 pose 缩放画的，非整数倍会略微发虚，0.5/1.0 最锐利。
     */
    private static final float TEXT_SCALE = 0.5F;

    private MagicStoneHud() {
    }

    // Keep the pack's XP bar and hotbar. Reserve space for bubbles and mount hearts.
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void reserveVitals(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
        var mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !(mc.gui instanceof ForgeGui gui)
                || !gui.shouldDrawSurvivalElements()) return;
        var id = event.getOverlay().id();
        if (id.equals(VanillaGuiOverlay.PLAYER_HEALTH.id()) || id.equals(VanillaGuiOverlay.FOOD_LEVEL.id())
                || id.equals(VanillaGuiOverlay.ARMOR_LEVEL.id())) {
            gui.leftHeight = Math.max(gui.leftHeight, TEMPERING_BAR_TOP_MARGIN + 13);
            gui.rightHeight = Math.max(gui.rightHeight, TEMPERING_BAR_TOP_MARGIN + 25);
            event.setCanceled(true);
        }
    }

    // Pixel indices in the original 168 x 26 artwork's coordinate system.
    private static final String[] HEART = {
        "....00000.....00000....",
        "..001111100.001111100..",
        ".011222221101122222110.",
        ".012333322111223332210.",
        "01234433222222333332210",
        "01234432222222223332210",
        "01233222222222222222110",
        "01232222222222222221110",
        ".012222222222222221150.",
        ".011222222222222211550.",
        "..0112222222222211550..",
        "...01122222222211550...",
        "....011222222211550....",
        ".....0112222211550.....",
        "......01122211550......",
        ".......011211550.......",
        "........0111550........",
        ".........01550.........",
        "..........050..........",
        "...........0..........."
    };
    private static final String[] DRUMSTICK = {
        "...000000.......",
        "..03333330......",
        ".0355555230.....",
        "035445552230....",
        "035555522220....",
        "0355552222230...",
        "0322222221220...",
        ".022222211110...",
        "..01222111100...",
        "...0111110060...",
        "....00000667000.",
        ".........0766600",
        "..........076760",
        "..........06770.",
        "...........000.."
    };
    private static final int[] RUBY={0x150F1A,0x741934,0xBA263B,0xF25248,0xFFCF99,0x40122E};
    private static final int[] ABSORPTION={0x29131A,0xAD530F,0xF5AE1F,0xFFDB6E,0xFFFFDC,0x743512};
    private static final int[] POISON={0x170D25,0x703687,0x679632,0xADDC57,0xF3FFB3,0x41204D};
    private static final int[] FIRE={0x301015,0xA32A11,0xDF5019,0xFFA427,0xFFEC92,0x6E161D};
    private static final int[] REGEN={0x2B122C,0x972663,0xD94586,0xFF8FB9,0xFFF0D3,0x511147};
    private static final int[] BOOST={0x241233,0x6C2C87,0xAF53CD,0xDA97F4,0xFFF5E9,0x47144D};
    private static final int[] RESIST={0x10182A,0x305082,0x4987AC,0x90C5DF,0xE5FFFE,0x1D3152};
    private static final int[] SATIATED={0x2C170F,0x96501A,0xD78726,0xFFD262,0xFFFCDC,0xFFD28C,0xFFEAA8,0xBF853B};
    private static final int[] STARVING={0x241219,0x56232B,0x8F3632,0xD54824,0xFFD997,0xD56D42,0xCA9781,0x864644};
    private static final String[] SKULL={".11111.","1111111","1001001","1001001",".11111.",".10101."};
    private static final String[] FLAKE={"...1...",".1.1.1.","..111..","1111111","..111..",".1.1.1.","...1..."};
    private static final String[] FLAME={"...1...","...11..","..111.1","1.11111","1110111","1100011",".11011."};
    private static final String[] PLUS={"..111..","..111..","1111111","1111111","1111111","..111..","..111.."};
    private static final String[] UP={"...1...","..111..",".11.11.","11.1.11","..111..",".11.11.","11...11"};
    private static final String[] SHIELD={"1111111","1001001","1001001","1001001",".10101.","..111..","...1..."};
    private static final String[] DROP={"...1...","..111..","..111..",".11111.","1111111","1111111",".11111."};
    private static final int[] MARK={0x241629,0xFFF4D2};
    private static final int[] VENOM={0x241629,0x612176};
    private static final int[] WARNING={0x3D101B,0xFF7043};
    private static final String[] ALERT={"111","111","111",".1.","...","111","111"};

    private static final int[] WITHER={0x150F21,0x493859,0x665879,0xA997BC,0xE5DEF3,0x271F35};
    private static final int[] FROZEN={0x103056,0x287FBA,0x6DDCF5,0xB0F4FF,0xFFFFFF,0x204E93};
    private static final int[] ROAST={0x180F14,0x57242B,0x994226,0xC97738,0xFFE2A2,0xE59262,0xE7C795,0x866255};
    private static final int[] HUNGER={0x212116,0x63562D,0x929242,0xD6CD73,0xFEFBBD,0xC8D88A,0xE7E2BD,0x989774};

    private static void sprite(GuiGraphics g,String[] rows,int[] palette,int x,int y) {
        for(int j=0;j<rows.length;j++) {
            String line=rows[j];
            for(int i=0,end;i<line.length();i=end) {
                char pixel=line.charAt(i);
                end=i+1;
                while(end<line.length() && line.charAt(end)==pixel) end++;
                if(pixel!='.') g.fill(x+i,y+j,x+end,y+j+1,0xFF000000|palette[pixel-'0']);
            }
        }
    }

    private static final String[] SPIT={
        "....000000..........",
        "..003333330.........",
        ".03555552230........",
        "0354455522230.......",
        "0355555222220.......",
        "03555222222230......",
        "03222222222120......",
        "03222222221110......",
        ".022222221110.......",
        "..01222111100.......",
        "...01111110660......",
        "....00000007660.....",
        "...........076600000",
        "............07666666",
        ".............0777777",
        "..............000000"
    };

    // Ten inset tiles. Each has ten drawable pixels; seams never consume progress.
    private static void tiles(GuiGraphics g,int from,int to,int base,int light,int shade,boolean food) {
        for(int i=0;i<10;i++) {
            int x=44+i*11;
            int lo=Math.max(0,from-i*10),hi=Math.min(10,to-i*10);
            if(hi<=lo)continue;
            // Deep facets below the lit lip. Break up the reflection at each bevel.
            int glint = switch(i%5) { case 1,4 -> 0x30FFFFFF; case 2 -> 0x16FFFFFF; default -> 0; };
            g.fill(x+lo,15,x+hi,21,base);
            g.fill(x+lo,18,x+hi,20,0x410D0727);
            g.fill(x+lo,17,x+hi,18,0x26FFAD60);
            if(hi-lo>=4) {
                g.fill(x+lo,16,x+lo+2,19,0x420D081C);
                g.fill(x+hi-2,16,x+hi,18,glint);
            }
            g.fill(x+lo,15,x+hi,16,light);
            g.fill(x+lo,20,x+hi,21,shade);
            if(!food && hi-lo>3) {
                g.fill(x+lo,16,x+lo+2,17,light);
                g.fill(x+hi-2,19,x+hi,20,shade);
            }
        }
    }

    private static void leftRail(GuiGraphics g,int[] palette,int rgb,float amount,float max,float extra) {
        boolean food=palette.length==8;
        int edge=food?0xFF77502E:0xFF5B5162;
        int dark=food?0xFF382527:0xFF32283A;
        int high=food?0xFFDF963E:0xFFCCA065;
        int root=food?36:11;
        // Taper the metal rim into a small diamond at the tip.
        for(int r=0;r<6;r++) {
            int end=159+Math.min(r,2);
            int rim=r==0?0xFF0C090E:r==1?edge:r==2?dark:0xFF110F15;
            g.fill(root,12+r,end,13+r,rim);
            g.fill(root,23-r,end,24-r,r==1?dark:r==2?0xFF231E28:rim);
        }
        // Aged brass insets on a blued iron spine.
        for(int a=44;a<154;a+=55) {
            g.fill(a,13,a+16,14,0xFF816745);
            g.fill(a+2,13,a+7,14,0xFFC69858);
            g.fill(a+16,13,a+32,14,0xFF504451);
            g.fill(a+32,13,a+42,14,0xFF3A313C);
            g.fill(a+47,22,a+54,23,0xFF634333);
        }
        g.fill(42,14,155,22,0xFF100C12);
        for(int i=0;i<10;i++) {
            int x=44+i*11;
            g.fill(x,15,x+10,21,food?0xFF2E211E:0xFF271C27);
            g.fill(x,20,x+10,21,0xFF37303A);
        }
        int shield=HudGauge.pixels(extra,max+extra,100);
        int filled=HudGauge.pixels(amount,max,100-shield);
        int shine=food?0xFFE09B47:0xFFED6464;
        int shadow=food?0xFF582126:0xFF501631;
        if(palette==POISON || palette==HUNGER) {
            shine=0xFFA3D758;shadow=0xFF4B6526;
        } else if(!food && palette!=ABSORPTION && palette!=RUBY) {
            shine=0xFF000000|palette[3];shadow=0xFF000000|palette[5];
        }
        tiles(g,0,filled,0xFF000000|rgb,shine,shadow,food);
        tiles(g,filled,filled+shield,0xFFE4A329,0xFFFFE18A,0xFF8C4519,food);
        if(amount>=max && max>0) {
            int glow=(int)(10+9*Math.sin(net.minecraft.Util.getMillis()*.0026));
            for(int i=0;i<10;i++)g.fill(44+i*11,16,54+i*11,19,(glow<<24)|0xFFFFFF);
        }
        for(int r=-5;r<=5;r++) {
            int d=5-Math.abs(r);
            g.fill(161-d,18+r,162+d,19+r,0xFF1B1017);
            if(d>0)g.fill(162-d,18+r,161+d,19+r,r<0?high:edge);
            if(d>2)g.fill(164-d,18+r,159+d,19+r,dark);
        }
        g.fill(160,17,162,19,high);
        if((food && amount<=6) || (!food && amount<=max*.2f)) {
            g.fill(158,14,165,23,0xFF391420);
            sprite(g,ALERT,WARNING,160,15);
        }
        // The collar wraps the full rail. Its narrow waist sits under the icon.
        g.fill(root,14,42,22,dark);
        g.fill(root,16,42,20,0xFF000000|rgb);
        for(int r=0;r<5;r++) {
            int x=39+r;
            g.fill(x,10+r/2,x+1,25-r/2,0xFF110B10);
            g.fill(x,11+r/2,x+1,24-r/2,r==1?high:r==2?edge:dark);
        }
        if(food) {
            sprite(g,SPIT,palette,23,4);
            for(int i=2;i>=0;i--)sprite(g,DRUMSTICK,palette,i*7,10-i*2);
            if(palette==HUNGER)sprite(g,DROP,VENOM,25,6);
            if(palette==SATIATED)sprite(g,PLUS,MARK,25,6);
        } else {
            // A pulse travels from the heart through a dark enamel socket.
            g.fill(12,14,39,22,0xFF291222);
            for(int x=12;x<39;x++) {
                int offset=switch(x) {
                    case 21,27 -> -2;
                    case 22,26 -> -4;
                    case 23,25 -> -6;
                    case 24 -> -8;
                    case 28,30 -> 2;
                    case 29 -> 4;
                    default -> 0;
                };
                g.fill(x,16+offset,x+1,20+offset,0xFF000000|palette[1]);
                g.fill(x,17+offset,x+1,19+offset,0xFF000000|palette[3]);
            }
            sprite(g,HEART,palette,0,2);
            if(extra>0 && palette!=ABSORPTION) {
                for(int j=0;j<HEART.length;j++)for(int i=0;i<HEART[j].length();i++)
                    if(HEART[j].charAt(i)=='0')g.fill(i,2+j,i+1,3+j,0xFFFFBD40);
            }
            String[] mark=palette==WITHER?SKULL:palette==POISON?DROP:palette==FROZEN?FLAKE:
                    palette==FIRE?FLAME:palette==REGEN?PLUS:palette==BOOST?UP:palette==RESIST?SHIELD:null;
            if(mark!=null)sprite(g,mark,palette==POISON?VENOM:MARK,8,7);
        }
    }

    // The two source images differ on a single scanline only. Draw in texel
    // coordinates so an odd start (the sword at 65) never rounds into the hilt.
    private static void gauge(GuiGraphics g, int x, int y, boolean sword, int[] palette,
                              int rgb, float amount, float max, float absorption) {
        int u = sword ? 65 : 46;
        int row = sword ? 19 : 18;
        int span = 167 - u;
        int filled = HudGauge.pixels(amount, max, span);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(.5f, .5f, 1);
        if (palette == null) {
            var frame = sword ? TEMPERING_BAR_EMPTY : MANA_BAR_EMPTY;
            g.blit(frame,0,0,TEX_W,TEX_H,0f,0f,TEX_W,TEX_H,TEX_W,TEX_H);
        } else {
            g.drawManaged(() -> leftRail(g,palette,rgb,amount,max,absorption));
            g.pose().popPose();
            return;
        }
        // At GUI scale 1 the source line is half a framebuffer pixel high.
        // Snap it to the single centre pixel, still inside the two metal edges.
        boolean compact = Minecraft.getInstance().getWindow().getGuiScale() < 2;
        int top = compact ? row & ~1 : row;
        int bottom = top + (compact ? 2 : 1);
        if (filled > 0) {
            // One luminous thread inside the original metal borders. No outer bloom.
            int brightness = filled == span ? (int)(42+32*Math.sin(net.minecraft.Util.getMillis()*.0026)) : 0;
            int end = u + filled;
            g.fill(u,top,end,bottom,0xFF000000 | rgb);
            if (brightness > 0) g.fill(u,top,end,bottom,(brightness<<24)|0xFFFFFF);
        }

        g.pose().popPose();
    }

    private static void valueText(Minecraft mc,GuiGraphics g,int x,int y,boolean sword,String label) {
        var font=mc.font;
        int u=sword?65:46;
        float scale=Math.min(TEXT_SCALE,(167-u)*.5f/Math.max(1,font.width(label)));
        g.pose().pushPose();
        g.pose().translate(x+(u+167)*.25f,y+4.5f,0);
        g.pose().scale(scale,scale,1);
        g.drawString(font,label,-font.width(label)/2,-font.lineHeight/2,COLOR_TEXT,true);
        g.pose().popPose();
    }

    private static final int[] BLACK_BLOOD={0x07050B,0x0B0812,0x170F22,0x32203F,0x9874AB,0x281934};
    private static int burnTier(net.minecraft.world.entity.player.Player p){
        if(p.hasEffect(com.tnc.tnc.magic.TNFireMechanics.TOTAL_BURN.get()))return 5;
        if(p.hasEffect(com.tnc.tnc.magic.TNFireMechanics.INFERNO_BURN.get()))return 4;
        if(p.hasEffect(com.tnc.tnc.magic.TNFireMechanics.BLAZE_BURN.get()))return 3;
        if(p.hasEffect(com.tnc.tnc.magic.TNFireMechanics.EMBER_BURN.get()))return 2;
        if(p.hasEffect(com.tnc.tnc.magic.TNFireMechanics.FIRE_ASPECT.get()))return 1;
        return 0;
    }

    // Same ten segmented cells as leftRail. Stop before any absorption or empty cells.
    private static void burningRail(GuiGraphics g,int length,int tier,double time){
        var fire=FireFlamePalette.forEffect("FORM",tier/5f);
        int end=44+length+Math.max(0,length-1)/10;
        for(int i=0;i<length;i+=10){
            int x=44+i+i/10, right=x+Math.min(10,length-i);
            g.fillGradient(x,15,right,21,0xe0000000|fire.glow(),0x99000000|fire.fringe());
        }
        for(int x=44;x<end;x+=3){
            double phase=time*1.8+x*.51;
            double wave=.5+.31*Math.sin(phase)+.19*Math.sin(x*.89-time*2.6);
            int h=2+(int)((5+tier*2)*wave*wave);
            int right=Math.min(x+3,end);
            g.fillGradient(x,13-h,right,16,0x12000000|fire.fringe(),0xef000000|fire.body());
            int lean=(int)Math.round(1.4*Math.sin(time+x*.33));
            int tip=Math.max(44,Math.min(end-1,x+1+lean));
            g.fillGradient(tip,12-h,Math.min(tip+2,end),14,0x30000000|fire.body(),0xe0000000|fire.glow());
            g.fill(x,14-h/4,right,16,0xc8000000|fire.core());
            if((x-44)%15==0){
                double age=(time*.34+x*.139)%1;
                int sx=x+(int)(3*Math.sin(time+x)),sy=11-(int)(age*(12+tier*2));
                g.fill(sx,sy,sx+2,sy+2,((int)(220*(1-age))<<24)|fire.glow());
            }
        }
    }

    private static void drawVitals(Minecraft mc,GuiGraphics g,int left,int bottom) {
        var p=mc.player;
        float hp=p.getHealth(), max=p.getMaxHealth(), extra=p.getAbsorptionAmount();
        int[] heart=p.hasEffect(MobEffects.WITHER)?WITHER
                :p.hasEffect(MobEffects.POISON)?POISON
                :p.isFullyFrozen()?FROZEN
                :p.isOnFire()&&!p.hasEffect(MobEffects.FIRE_RESISTANCE)?FIRE
                :extra>0?ABSORPTION
                :p.hasEffect(MobEffects.REGENERATION)?REGEN
                :p.hasEffect(MobEffects.HEALTH_BOOST)?BOOST
                :p.hasEffect(MobEffects.DAMAGE_RESISTANCE)?RESIST:RUBY;
        int food=p.getFoodData().getFoodLevel();
        int[] meal=p.hasEffect(MobEffects.HUNGER)?HUNGER:food<=6?STARVING:
                p.hasEffect(MobEffects.SATURATION)||p.getFoodData().getSaturationLevel()>=10?SATIATED:ROAST;
        String label=(int)Math.ceil(hp)+"/"+(int)Math.ceil(max);
        if(extra>0)label+=" §6+"+(int)Math.ceil(extra);
        float black=com.tnc.tnc.dark.SoulPact.fraction(p);
        if(black>=0){
            hp=max*black;
            extra=0;
            heart=BLACK_BLOOD;
            label="黑血 "+Math.round(100*black)+"%";
        }
        int y=bottom-TEMPERING_BAR_TOP_MARGIN;
        gauge(g,left,y,false,heart,heart==ABSORPTION?RUBY[2]:heart[2],hp,max,extra);
        if(black<0 && hp>0){
            int tier=burnTier(p);
            if(tier>0){
                int span=100-HudGauge.pixels(extra,max+extra,100);
                int length=HudGauge.pixels(hp,max,span);
                g.pose().pushPose();
                g.pose().translate(left,y,0);
                g.pose().scale(.5f,.5f,1);
                g.drawManaged(()->burningRail(g,length,tier,(p.tickCount+mc.getFrameTime())*.16));
                g.pose().popPose();
            }
        }
        valueText(mc,g,left,y,false,label);
        y=bottom-MANA_BAR_TOP_MARGIN;
        gauge(g,left,y,false,meal,meal==ROAST?0xB76024:meal[2],food,20,0);
        valueText(mc,g,left,y,false,food+"/20");
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        // F1（hideGui）时整体隐藏，别的什么都不挡。
        //
        // ⚠️ 这里**故意不判 minecraft.screen** —— 这是之前一个 bug 的根：
        //    原版开着界面时照样画 HUD（GameRenderer：
        //    `if (!hideGui || screen != null) gui.render(...)`，界面在这之后才画上去），
        //    所以按 T 开聊天框时，血条、饱食度、快捷栏都还在、只是被压暗一点。
        //    我们原先写了 `screen != null` 就 return，结果全场只有魔力条整条消失，
        //    玩家一眼就看出是 bug（"血条饱食度半透明还在，魔力条没了"）。
        //    现在跟原版一致：照画，界面自己会盖在上面，该压暗就压暗。
        if (minecraft.options.hideGui || minecraft.player == null || minecraft.player.isSpectator()) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();

        // 抬到聊天框暗底之上（见 HUD_Z 的注释）。不抬的话，落在聊天框那块矩形里的
        // 像素会被深度测试直接丢掉 —— 表现就是魔法石"被遮住/少了一半"。
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, HUD_Z);

        if (minecraft.gui instanceof ForgeGui gui && gui.shouldDrawSurvivalElements()) {
            drawVitals(minecraft,graphics,width/2 - MANA_BAR_X_OFFSET - BAR_W,height);
        }
        // 剑形条：加入战士磨砺后显示真实磨砺；未加入者保留旧护甲显示。
        drawTemperingBar(minecraft, graphics, width / 2 + TEMPERING_BAR_X_OFFSET, height);
        int staminaY = height - TEMPERING_BAR_TOP_MARGIN - BAR_H - 3;
        SnowWolfStaminaOverlay.render(minecraft, graphics, event.getPartialTick(),
                width / 2 + TEMPERING_BAR_X_OFFSET, staminaY, BAR_W);

        // 右半边：和饱食度同一套贴图规格，紧贴它正上方
        drawManaBar(minecraft, graphics, width / 2 + MANA_BAR_X_OFFSET, height);

        // 这里原来还画一颗居中的魔法石图标（HUD 入口的提示）。
        // 现在条子贴图自己左边就带着一颗魔法石，再画一颗是重复的，所以去掉了。
        // 石头本身的画法还留着给物品栏那个按钮用（MagicStoneButton），
        // HUD 打开界面仍然靠快捷键 V（见 MagicStoneKeys）。

        graphics.pose().popPose();
    }

    /** Enrolled players see server-synced permanent tempering; others retain the legacy armor display. */
    private static void drawTemperingBar(Minecraft minecraft, GuiGraphics graphics, int x, int height) {
        if (minecraft.player == null) {
            return;
        }
        boolean tempering = com.tnc.tnc.warrior.client.TemperingClient.enrolled();
        int value = tempering ? com.tnc.tnc.warrior.client.TemperingClient.points() : minecraft.player.getArmorValue();
        if (!tempering && value <= 0) {
            return;
        }
        int max = tempering ? com.tnc.tnc.warrior.client.TemperingClient.cap() : Math.max(VANILLA_ARMOR_MAX, value);
        int y = height - TEMPERING_BAR_TOP_MARGIN;   // 上面那一行

        gauge(graphics,x,y,true,null,0xCFD6E6,value,max,0);
        valueText(minecraft,graphics,x,y,true,value+"/"+max);
    }

    /** 画魔力条 + 条上的数字；拿不到数据（还没同步过来）就什么都不画。 */
    private static void drawManaBar(Minecraft minecraft, GuiGraphics graphics, int x, int height) {
        MagicStoneData data = MagicStone.getOrNull(minecraft.player);
        if (data == null || data.getMaxMana() <= 0) {
            return;     // 避免除以 0：数据还没同步到客户端时 maxMana 是 0
        }
        int mana = Math.max(0, Math.min(data.getMana(), data.getMaxMana()));
        int max = data.getMaxMana();

        int y = height - MANA_BAR_TOP_MARGIN;

        boolean silent = com.tnc.tnc.dungeon.mirror.client.MirrorEffects.silent();
        gauge(graphics,x,y,false,null,0xAD79F2,silent?0:mana,max,0);
        valueText(minecraft,graphics,x,y,false,silent?"静默 · 锁定":mana+"/"+max);

        // 4) 热键页号（只有"确实有多页"时才画）
        drawPageIndicator(minecraft, graphics, x - 2*MANA_BAR_X_OFFSET - BAR_W, height - TEMPERING_BAR_TOP_MARGIN);
    }

    /**
     * 画"第 N/2 页"。
     *
     * <p>只在<b>已学法术超过一页</b>（&gt; 9 个）时才画 —— 只有一页的时候画个"1/1"
     * 纯粹是噪音，而且会让玩家以为还有别的东西没解锁 ✓。
     *
     * <p>位置：魔力条正上方一行（最省地方，也不和包里的护甲条/饱食度打架）。
     */
    private static void drawPageIndicator(Minecraft minecraft, GuiGraphics graphics, int x, int manaBarY) {
        MagicStoneData data = MagicStone.getOrNull(minecraft.player);
        if (data == null) {
            return;
        }
        int pages = com.tnc.tnc.magic.MagicStoneData.PAGE_COUNT;
        // 一页装得下就不显示
        if (data.getLearned().size() <= com.tnc.tnc.magic.MagicStoneData.SLOTS_PER_PAGE) {
            return;
        }
        String head = "第 " + (data.getLoadoutPage() + 1) + "/" + pages + " 页";
        var font = minecraft.font;
        int y = manaBarY - font.lineHeight - 1;
        graphics.pose().pushPose();
        graphics.pose().translate(x + 2, y, 0.0F);
        graphics.pose().scale(PAGE_TEXT_SCALE, PAGE_TEXT_SCALE, 1.0F);
        graphics.drawString(font, head, 0, 0, COLOR_TEXT, true);
        int dx = font.width(head) + 3;
        graphics.drawString(font, "[1] 切页", dx, 0, COLOR_PAGE_HINT, true);
        graphics.pose().popPose();
    }

    /**
     * 画一颗菱形宝石（由外到内三层，越里面越亮）。
     *
     * <p>现在只有<b>物品栏界面</b>那个入口按钮在用它（HUD 上那颗已经去掉了：
     * 条子贴图左边本来就画着一颗，再画一颗是重复的）。
     *
     * @param hovered 高亮（鼠标悬停时更亮，物品栏那个按钮用得上）
     */
    static void drawStone(GuiGraphics graphics, int x, int y, boolean hovered) {
        int size = ICON_SIZE;
        int cx = x + size / 2;
        int cy = y + size / 2;
        int half = size / 2;

        for (int dy = -half + 1; dy <= half - 1; dy++) {
            int w = (half - 1) - Math.abs(dy);
            graphics.fill(cx - w, cy + dy, cx + w, cy + dy + 1, COLOR_BORDER);
        }
        for (int dy = -half + 2; dy <= half - 2; dy++) {
            int w = (half - 2) - Math.abs(dy);
            graphics.fill(cx - w, cy + dy, cx + w, cy + dy + 1,
                    hovered ? COLOR_FILL_TOP : COLOR_FILL);
        }
        // 中间的高光
        graphics.fill(cx - 2, cy - 2, cx + 1, cy, 0xFFF0E8FF);
        graphics.fill(cx - 1, cy - 2, cx + 1, cy + 1, 0xFFF0E8FF);
    }
}
