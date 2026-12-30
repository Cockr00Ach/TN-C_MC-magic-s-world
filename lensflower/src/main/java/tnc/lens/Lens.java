package tnc.lens;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;
import java.util.UUID;


public final class Lens {
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,"tnclens");
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"tnclens");
    static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,"tnclens");
    static final RegistryObject<Flower> FLOWER=BLOCKS.register("memory_bloom",Flower::new);
    static final RegistryObject<Item> ITEM=ITEMS.register("memory_bloom",()->new BlockItem(FLOWER.get(),new Item.Properties().stacksTo(16)));
    static final RegistryObject<BlockEntityType<Root>> ROOT=TYPES.register("memory_bloom",()->BlockEntityType.Builder.of(Root::new,FLOWER.get()).build(null));
    public Lens(net.minecraftforge.eventbus.api.IEventBus bus){
        BLOCKS.register(bus);ITEMS.register(bus);TYPES.register(bus);
        bus.addListener(this::creative);
    }
    void creative(BuildCreativeModeTabContentsEvent e){if(e.getTabKey()==CreativeModeTabs.FUNCTIONAL_BLOCKS||e.getTabKey().equals(com.tnc.tnc.TNMod.TNC_TAB.getKey()))e.accept(ITEM.get());}
    public static final class Signal extends Event {
        final Level level;final BlockPos pos;final boolean toggle;
        Signal(Level l,BlockPos p,boolean t){level=l;pos=p.immutable();toggle=t;}
    }
    static final class Root extends BlockEntity{
        UUID owner;
        Root(BlockPos p,BlockState s){super(ROOT.get(),p,s);}
        protected void saveAdditional(CompoundTag n){super.saveAdditional(n);if(owner!=null)n.putUUID("Planter",owner);}
        public void load(CompoundTag n){super.load(n);owner=n.hasUUID("Planter")?n.getUUID("Planter"):null;}
    }
    static final class Flower extends Block implements EntityBlock{
        static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
        Flower(){super(BlockBehaviour.Properties.copy(Blocks.POPPY).noCollission().noOcclusion().strength(.2f));registerDefaultState(stateDefinition.any().setValue(FACE,Direction.NORTH));}
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACE);}
        public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Root(p,s);}
        public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACE,c.getHorizontalDirection());}
        public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return box(3,0,3,13,16,13);}
        public boolean canSurvive(BlockState s,LevelReader l,BlockPos p){return l.getBlockState(p.below()).isFaceSturdy(l,p.below(),Direction.UP);}
        public BlockState updateShape(BlockState s,Direction d,BlockState a,LevelAccessor l,BlockPos p,BlockPos q){
            return d==Direction.DOWN&&!canSurvive(s,l,p)?Blocks.AIR.defaultBlockState():s;
        }
        public void setPlacedBy(Level l,BlockPos p,BlockState s,LivingEntity who,ItemStack stack){
            if(who instanceof ServerPlayer sp&&l.getBlockEntity(p) instanceof Root root){
                root.owner=sp.getUUID();root.setChanged();
                l.scheduleTick(p,this,2);
            }
        }
        public void tick(BlockState s,net.minecraft.server.level.ServerLevel l,BlockPos p,net.minecraft.util.RandomSource rng){
            if(l.getBlockEntity(p) instanceof Root r&&r.owner!=null&&l.getPlayerByUUID(r.owner) instanceof ServerPlayer sp&&sp.distanceToSqr(Vec3iCenter(p))<100)
                signal(sp,p,1);
        }
        private net.minecraft.world.phys.Vec3 Vec3iCenter(BlockPos p){return net.minecraft.world.phys.Vec3.atCenterOf(p);}
        private void signal(ServerPlayer p,BlockPos pos,int mode){p.connection.send(new ClientboundBlockEventPacket(pos,this,mode,0));}
        public InteractionResult use(BlockState s,Level l,BlockPos p,Player who,InteractionHand hand,BlockHitResult hit){
            if(!who.getItemInHand(hand).isEmpty())return InteractionResult.PASS;
            if(who instanceof ServerPlayer sp&&l.getBlockEntity(p) instanceof Root root){
                if(!sp.getUUID().equals(root.owner)){sp.displayClientMessage(Component.literal("只有种下留影花的人可以查看"),true);return InteractionResult.FAIL;}
                if(who.isShiftKeyDown())l.setBlockAndUpdate(p,s.setValue(FACE,who.getDirection()));
                signal(sp,p,who.isShiftKeyDown()?1:2);
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
        public boolean triggerEvent(BlockState s,Level l,BlockPos p,int id,int arg){
            if(l.isClientSide&&(id==1||id==2))MinecraftForge.EVENT_BUS.post(new Signal(l,p,id==2));
            return true;
        }
    }
}
