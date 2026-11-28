package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.block.*;
import net.minecraft.block.material.*;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

public final class NukeBlock extends Block {
    public static final PropertyEnum<BlockDoublePlant.EnumBlockHalf> HALF=PropertyEnum.create("half",BlockDoublePlant.EnumBlockHalf.class);
    public static final PropertyDirection FACING=BlockHorizontal.FACING;
    private boolean removing;
    public NukeBlock(){
        super(Material.IRON);setRegistryName(GeneratedMod.MOD_ID,"goc_nuke");setTranslationKey(GeneratedMod.MOD_ID+".goc_nuke");
        setHardness(5);setResistance(1200);setCreativeTab(net.minecraft.creativetab.CreativeTabs.REDSTONE);
        setSoundType(new SoundType(0,1,net.minecraft.init.SoundEvents.BLOCK_METAL_BREAK,net.minecraft.init.SoundEvents.BLOCK_METAL_STEP,net.minecraft.init.SoundEvents.BLOCK_METAL_PLACE,net.minecraft.init.SoundEvents.BLOCK_METAL_HIT,net.minecraft.init.SoundEvents.BLOCK_METAL_FALL));
        setDefaultState(blockState.getBaseState().withProperty(HALF,BlockDoublePlant.EnumBlockHalf.LOWER).withProperty(FACING,EnumFacing.NORTH));
    }
    @Override protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,HALF,FACING);}
    @Override public IBlockState getStateFromMeta(int meta){return getDefaultState().withProperty(HALF,(meta&4)!=0?BlockDoublePlant.EnumBlockHalf.UPPER:BlockDoublePlant.EnumBlockHalf.LOWER).withProperty(FACING,EnumFacing.byHorizontalIndex(meta&3));}
    @Override public int getMetaFromState(IBlockState state){return state.getValue(FACING).getHorizontalIndex()+(state.getValue(HALF)==BlockDoublePlant.EnumBlockHalf.UPPER?4:0);}
    @Override public boolean hasTileEntity(IBlockState state){return state.getValue(HALF)==BlockDoublePlant.EnumBlockHalf.LOWER;}
    @Override public TileEntity createTileEntity(World world,IBlockState state){return hasTileEntity(state)?new NukeBlockEntity():null;}
    public static BlockPos basePos(IBlockState state,BlockPos pos){return state.getValue(HALF)==BlockDoublePlant.EnumBlockHalf.UPPER?pos.down():pos;}
    @Override public boolean canPlaceBlockAt(World world,BlockPos pos){return pos.getY()<world.getHeight()-1&&super.canPlaceBlockAt(world,pos)&&world.getBlockState(pos.up()).getBlock().isReplaceable(world,pos.up())&&world.isSideSolid(pos.down(),EnumFacing.UP);}
    @Override public IBlockState getStateForPlacement(World world,BlockPos pos,EnumFacing face,float hx,float hy,float hz,int meta,EntityLivingBase placer){return getDefaultState().withProperty(FACING,placer.getHorizontalFacing().getOpposite());}
    @Override public void onBlockPlacedBy(World world,BlockPos pos,IBlockState state,EntityLivingBase placer,ItemStack stack){world.setBlockState(pos.up(),state.withProperty(HALF,BlockDoublePlant.EnumBlockHalf.UPPER),3);}
    @Override public boolean isOpaqueCube(IBlockState state){return false;}
    @Override public boolean isFullCube(IBlockState state){return false;}
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess world,IBlockState state,BlockPos pos,EnumFacing face){return BlockFaceShape.UNDEFINED;}
    @Override public EnumPushReaction getPushReaction(IBlockState state){return EnumPushReaction.BLOCK;}
    @Override public BlockRenderLayer getRenderLayer(){return BlockRenderLayer.CUTOUT;}
    @Override public Item getItemDropped(IBlockState state,java.util.Random random,int fortune){return state.getValue(HALF)==BlockDoublePlant.EnumBlockHalf.LOWER?Item.getItemFromBlock(this):net.minecraft.init.Items.AIR;}
    @Override public ItemStack getItem(World world,BlockPos pos,IBlockState state){return new ItemStack(this);}
    @Override public int damageDropped(IBlockState state){return 0;}
    @Override public void onBlockHarvested(World world,BlockPos pos,IBlockState state,EntityPlayer player){
        if(!world.isRemote&&!removing){
            removing=true;
            try{BlockPos base=basePos(state,pos);IBlockState lower=world.getBlockState(base);
                if(state.getValue(HALF)==BlockDoublePlant.EnumBlockHalf.UPPER&&lower.getBlock()==this){if(!player.capabilities.isCreativeMode)dropBlockAsItem(world,base,lower,0);world.setBlockToAir(base);}
                else if(world.getBlockState(base.up()).getBlock()==this)world.setBlockToAir(base.up());
            }finally{removing=false;}
        }
        super.onBlockHarvested(world,pos,state,player);
    }
    @Override public void neighborChanged(IBlockState state,World world,BlockPos pos,Block changed,BlockPos from){
        if(world.isRemote||removing)return;
        BlockPos base=basePos(state,pos);IBlockState lower=world.getBlockState(base),upper=world.getBlockState(base.up());
        boolean valid=lower.getBlock()==this&&lower.getValue(HALF)==BlockDoublePlant.EnumBlockHalf.LOWER&&upper.getBlock()==this&&upper.getValue(HALF)==BlockDoublePlant.EnumBlockHalf.UPPER&&world.isSideSolid(base.down(),EnumFacing.UP);
        if(!valid){removing=true;try{if(lower.getBlock()==this){dropBlockAsItem(world,base,lower,0);world.setBlockToAir(base);}if(upper.getBlock()==this)world.setBlockToAir(base.up());}finally{removing=false;}}
    }
    @Override public boolean onBlockActivated(World world,BlockPos pos,IBlockState state,EntityPlayer player,EnumHand hand,EnumFacing side,float hx,float hy,float hz){
        if(!world.isRemote&&!player.isSpectator()){BlockPos base=basePos(state,pos);if(world.getTileEntity(base) instanceof NukeBlockEntity)player.openGui(GeneratedMod.instance,0,world,base.getX(),base.getY(),base.getZ());}return true;
    }
    @Override public IBlockState withRotation(IBlockState state,Rotation rotation){return state.withProperty(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override public IBlockState withMirror(IBlockState state,Mirror mirror){return withRotation(state,mirror.toRotation(state.getValue(FACING)));}
    @Override public boolean addRunningEffects(IBlockState state,World world,BlockPos pos,Entity entity){return true;}
    @Override public boolean addLandingEffects(IBlockState state,WorldServer world,BlockPos pos,IBlockState previous,EntityLivingBase entity,int count){return true;}
}
