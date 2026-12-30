package com.tnc.tnc.tribe;

import com.tnc.tnc.network.MagicStoneNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.function.Supplier;

public final class TribePanel {
    static void show(ServerPlayer p,int offer){
        MagicStoneNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new Page(offer,TribeGifts.flags(p)));
    }
    public record Page(int offer,int flags){
        void encode(FriendlyByteBuf b){b.writeVarInt(offer);b.writeVarInt(flags);}
        static Page decode(FriendlyByteBuf b){return new Page(b.readVarInt(),b.readVarInt());}
        void open(Supplier<NetworkEvent.Context> ctx){
            ctx.get().setPacketHandled(true);
            ClientOnly.open(this);
        }
    }
    private static final class ClientOnly {
        static void open(Page page){com.tnc.tnc.tribe.client.TribeScreen.open(page);}
    }
    public record Choice(int offer,boolean hard){
        void encode(FriendlyByteBuf b){b.writeVarInt(offer);b.writeBoolean(hard);}
        static Choice decode(FriendlyByteBuf b){return new Choice(b.readVarInt(),b.readBoolean());}
        void select(Supplier<NetworkEvent.Context> ctx){
            ctx.get().setPacketHandled(true);
            var p=ctx.get().getSender();
            if(p!=null)WindstepGames.choose(p,offer,hard);
        }
    }
    public static void register(SimpleChannel channel){
        channel.messageBuilder(Page.class,220,NetworkDirection.PLAY_TO_CLIENT)
            .encoder(Page::encode).decoder(Page::decode).consumerMainThread(Page::open).add();
        channel.messageBuilder(Choice.class,221,NetworkDirection.PLAY_TO_SERVER)
            .encoder(Choice::encode).decoder(Choice::decode).consumerMainThread(Choice::select).add();
    }
}
