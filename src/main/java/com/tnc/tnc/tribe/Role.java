package com.tnc.tnc.tribe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import static com.tnc.tnc.tribe.Tribe.*;

public enum Role {
    KHAN(WINDSTEP,"赤旌大汗",1.12,3.12,"walk","rally","赤旗之下，弓比刀更受尊敬。拿弓去找白羽巡哨，你一箭，他一箭，五靶见分晓。赢了去射击线西北找裁判选难度。战胜困难射手后，回来领取人马的崇敬。"),
    OUTRIDER(WINDSTEP,"白羽巡哨",.95,2.72,"walk","signal","你听见靶场的风声了吗？主手拿弓，再来找我。咱们轮流射五靶，靶心十分，总分高者胜。"),
    BOWYER(WINDSTEP,"弓匠乌岚",1,2.46,"walk","hammer","箭要落在目标前面。备好弓和箭，再去找白羽巡哨。"),
    MARSHAL(WINDSTEP,"弓约裁判",.96,2.65,"walk","judge","先赢得白羽之交。带上弓箭，选简单或困难，我给你备马。"),
    FOAL(WINDSTEP,"铃铛幼驹",.64,1.43,"trot","graze","幼驹晃了晃颈间的铜铃。"),
    QUIVER(WINDSTEP,"白羽箭架",.89,1.25,"","","主手持弓再来应约。你和巡哨轮流射箭，五靶比总环数。"),
    BELL(WINDSTEP,"巡哨铜铃",.82,1.14,"","ring","铜铃响过，红旗下是逐风王帐。"),
    MATRIARCH(TIDEGLASS,"珊瑚潮后",.77,2.74,"swim","bless","愿潮水记住你的来路。贝屋倚着西边的珊瑚，向上游能看到东边的拱顶工坊。西边育幼湾的幼鱼需要有人照看。"),
    HARPOON(TIDEGLASS,"礁卫统领",.86,2.52,"swim","salute","迎潮拱内有换气室。跟着贝灯往南，便是潮后的大厅。"),
    GUIDE(TIDEGLASS,"拾贝引路人",.66,2,"swim","light_way","顺着贝灯游，迎潮拱就在前面。"),
    KEEPER(TIDEGLASS,"育幼师",.72,2.14,"swim","offer","三尾幼鱼会游到珊瑚台地和贝屋外。"),
    FRY(TIDEGLASS,"星尾幼鱼",.42,.54,"swim","dart","小鱼绕着你的手指打了个转。"),
    CLAM(TIDEGLASS,"引路贝灯",.92,.79,"","","触碰珍珠，贝灯里储存的空气涌了出来。"),
    CONCH(TIDEGLASS,"唤潮海螺",.82,.69,"","","海螺传来潮声。"),
    ELDER(HEARTWOOD,"鹿角长老",.72,2.15,"walk","welcome","从这里沿树桥往西是藏书屋，东边是药圃。树冠相连，我们很少需要落到林地上。叶纹界桩围着我们的家。砍了活树，记得在树根边补种。"),
    RANGER(HEARTWOOD,"巡林者",.68,2.16,"walk","halt","沿叶脉走，认清守林的界线。"),
    WARDEN(HEARTWOOD,"橡甲守卫",.91,2.26,"walk","guard","林心周围六十四格是护林区。需要苗木时请去育苗圃。"),
    NURSER(HEARTWOOD,"育苗师",.72,1.91,"walk","plant","巡一圈林地，就知道哪些苗缺人照料。"),
    SPROUT(HEARTWOOD,"树芽信使",.51,1.61,"walk","deliver","听说林下的白线桩会发出绿光，巡林者知道这条小路。"),
    STONE(HEARTWOOD,"叶脉界桩",.64,1.33,"","","叶纹下有一道白线。找巡林者开始巡界。"),
    CUTTING(HEARTWOOD,"护林幼苗",.51,1.14,"idle","","嫩芽正舒展枝叶。");

    public final Tribe tribe;
    public final String id,label,travel,action,line;
    public final float width,height;
    public final ResourceLocation geo,texture,animation;
    public EntityType<Resident> type;
    Role(Tribe tribe,String label,double width,double height,String travel,String action,String line) {
        this.tribe=tribe;this.label=label;this.width=(float)width;this.height=(float)height;
        this.travel=travel;this.action=action;this.line=line;
        id=tribe.id+"_"+name().toLowerCase(java.util.Locale.ROOT);
        geo=new ResourceLocation("tnc","geo/entity/"+id+".geo.json");
        texture=new ResourceLocation("tnc","textures/entity/"+id+".png");
        animation=new ResourceLocation("tnc","animations/entity/"+id+".animation.json");
    }
}
