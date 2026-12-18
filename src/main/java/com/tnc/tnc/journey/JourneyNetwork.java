package com.tnc.tnc.journey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.*;
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="tnc",bus=net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD)
public final class JourneyNetwork {
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(ResourceLocation.parse("tnc:journeys"),()->"1","1"::equals,"1"::equals);
    private record Session(String page,long token,long until){}
    private static final Map<UUID,Session> sessions=new HashMap<>();private static long sequence;
    public record View(CompoundTag data){}public record Action(long token,String action,String value){}
    @SubscribeEvent public static void setup(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e){e.enqueueWork(()->{
        CHANNEL.messageBuilder(View.class,0,NetworkDirection.PLAY_TO_CLIENT).encoder((m,b)->b.writeNbt(m.data)).decoder(b->new View(b.readNbt())).consumerMainThread((m,c)->{Client.open(m.data);c.get().setPacketHandled(true);}).add();
        CHANNEL.messageBuilder(Action.class,1,NetworkDirection.PLAY_TO_SERVER).encoder((m,b)->{b.writeLong(m.token);b.writeUtf(m.action,24);b.writeUtf(m.value,128);}).decoder(b->new Action(b.readLong(),b.readUtf(24),b.readUtf(128))).consumerMainThread((m,c)->{var p=c.get().getSender();if(p!=null)act(p,m);c.get().setPacketHandled(true);}).add();
    });}
    private static final Map<ServerPlayer,Long> journalRefresh=new WeakHashMap<>();
    public static void updateBoard(ServerPlayer player){
        var session=sessions.get(player.getUUID());
        if(session==null||!session.page.equals("board"))return;
        long now=player.server.overworld().getGameTime();
        if(session.until<now)return;
        var data=CommissionService.snapshot(player);
        data.putLong("Token",session.token);
        view(player,"board_refresh",data);
    }
    static void reportBoard(ServerPlayer player,String message){
        var session=sessions.get(player.getUUID());
        if(session==null||!session.page.equals("board")||session.until<player.server.overworld().getGameTime())return;
        var data=new CompoundTag();
        data.putLong("Token",session.token);
        data.putString("Message",message);
        view(player,"board_message",data);
    }
    private static final class Client{
        static void open(CompoundTag t){
            if(t.getString("Page").startsWith("journal_")){
                com.tnc.tnc.journey.client.AdventureJournalScreen.receive(t);
            }else com.tnc.tnc.journey.client.JourneyScreen.open(t);
        }
    }
    public static void view(ServerPlayer p,String page,CompoundTag data){
        data.putString("Page",page);
        CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new View(data));
    }
    public static void open(ServerPlayer p,String page,CompoundTag data){long token=++sequence;if(!page.equals("greeting"))sessions.put(p.getUUID(),new Session(page,token,p.server.overworld().getGameTime()+2400));data.putString("Page",page);data.putLong("Token",token);CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new View(data));}
    public static void send(long token,String action,String value){CHANNEL.sendToServer(new Action(token,action,value));}
    private static void namingResult(ServerPlayer p,long token,boolean success,String message){var t=new CompoundTag();t.putString("Page","name_result");t.putLong("Token",token);t.putBoolean("Success",success);t.putString("Message",message);CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new View(t));}
    private static void act(ServerPlayer p,Action m){
        if(m.token==0&&m.action.equals("journal_book")&&m.value.isEmpty()){
            long now=p.server.overworld().getGameTime();
            if(journalRefresh.getOrDefault(p,-1L)<=now){
                journalRefresh.put(p,now+16);
                view(p,"journal_refresh",AdventureJournal.snapshot(p));
            }
            return;
        }
        if(m.token==0&&m.value.isEmpty()&&m.action.equals("journal_board")){CommissionService.open(p);return;}
        if(com.tnc.tnc.world.yan.YanPrologue.awaiting(p))return;

        if(m.action.equals("create")){
            var session=sessions.get(p.getUUID());
            if(session==null||!session.page.equals("profile")||session.token!=m.token){namingResult(p,m.token,false,"页面已失效，请关闭后重新打开人物档案。");return;}
            var parts=m.value.split(";",3);
            if(parts.length<3){namingResult(p,m.token,false,"配点数据不完整。");return;}
            int count=com.tnc.tnc.magic.Element.values().length;
            int[] affinities=new int[count];
            try{
                var cells=parts[0].split(",");
                if(cells.length!=count)throw new IllegalArgumentException("cells");
                for(int i=0;i<count;i++)affinities[i]=Integer.parseInt(cells[i].strip());
            }catch(Exception bad){namingResult(p,m.token,false,"配点数据格式不对。");return;}
            int talent;
            try{talent=Integer.parseInt(parts[1].strip());}catch(Exception bad){namingResult(p,m.token,false,"天赋数值不对。");return;}
            String error=com.tnc.tnc.journey.JourneyProfileRules.validate(affinities,talent);
            if(error!=null){namingResult(p,m.token,false,error);return;}
            if(!FamilyLife.name(p,parts[2])){namingResult(p,m.token,false,"名字请使用1—20个字符。");return;}
            FamilyLife.applyProfile(p,affinities,talent);   // name() 之后：否则会被默认亲和盖掉
            namingResult(p,m.token,true,"姓名与配点已保存");return;
        }
        if(m.action.equals("name")){
            var session=sessions.get(p.getUUID());
            if(session==null||!session.page.equals("profile")||session.token!=m.token){namingResult(p,m.token,false,"页面已失效，请关闭后重新打开人物档案。");return;}
            // Naming changes no inventory or combat state. Its matching session
            // remains valid while the player considers a name, even past 2 min.
            boolean saved=FamilyLife.name(p,m.value);
            namingResult(p,m.token,saved,saved?"姓名已保存":"名字请使用1—20个字符。");return;
        }
        if(!p.isAlive()||p.isSpectator()||com.tnc.tnc.combat.DownedCombat.isDowned(p))return;
        if(m.action.equals("welcome")){if(!JourneyData.get(p.server).player(p.getUUID()).getBoolean("Named")){FamilyLife.initialize(p);var data=FamilyLife.profile(p);data.putBoolean("InitialWelcome",true);var existing=sessions.get(p.getUUID());if(existing!=null&&existing.page.equals("profile")&&existing.until>=p.server.overworld().getGameTime()){data.putString("Page","profile");data.putLong("Token",existing.token);CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new View(data));}else open(p,"profile",data);}return;}
        if(m.action.equals("welcome_seen")){
            var pending=sessions.get(p.getUUID());
            if(pending!=null&&pending.page.equals("profile")&&pending.token==m.token
                    &&!JourneyData.get(p.server).player(p.getUUID()).getBoolean("Named")){
                // Loading a large pack may outlast the initial session. Start the
                // naming window when the client actually displays the panel.
                sessions.put(p.getUUID(),new Session("profile",pending.token,p.server.overworld().getGameTime()+2400));
                JourneyData.get(p.server).player(p.getUUID()).putBoolean("WelcomeShown",true);
                JourneyData.get(p.server).setDirty();
            }
            return;
        }
        if(m.token==0&&m.action.equals("journal_locate")){
            AdventureJournal.locate(p,m.value);
            return;
        }
        if(m.action.equals("sip")){Preparation.sip(p);return;}
        if(m.action.equals("profile")){FamilyLife.openProfile(p);return;}
        var s=sessions.get(p.getUUID());if(s==null||s.token!=m.token||s.until<p.server.overworld().getGameTime())return;
        if(s.page.equals("board")){
            if(m.action.equals("board_refresh")&&m.value.isEmpty()){
                long now=p.server.overworld().getGameTime();
                if(journalRefresh.getOrDefault(p,-1L)>now)return;
                journalRefresh.put(p,now+16);
                sessions.put(p.getUUID(),new Session(s.page,s.token,now+2400));
                updateBoard(p);
            }else CommissionService.act(p,m.action,m.value);
        }
        else if(s.page.equals("family")&&m.action.equals("dinner"))FamilyLife.dinner(p);
        else if(s.page.equals("family")&&m.action.equals("home")){CommissionService.message(p,com.tnc.tnc.home.McaResidents.moveFamily(p));FamilyLife.family(p);}
    }
    public static void clear(){sessions.clear();journalRefresh.clear();}
}
