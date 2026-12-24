package org.ae2ts.ae2ts.block;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import Item.ModItem;

/** Handles sneaking at the item level because sneaking bypasses normal block use. */
public final class StructureSchedulerItem extends Item {
    public StructureSchedulerItem(Properties properties) { super(properties); }
    public static net.minecraft.core.GlobalPos connection(net.minecraft.world.item.ItemStack stack){
        var tag=stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        var dimension=net.minecraft.resources.ResourceLocation.tryParse(tag.getString("SchedulerDimension"));
        return dimension==null||!tag.contains("SchedulerPosition")?null:net.minecraft.core.GlobalPos.of(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,dimension),net.minecraft.core.BlockPos.of(tag.getLong("SchedulerPosition")));
    }
    public static final class LinkHandler implements appeng.api.features.IGridLinkableHandler {
        @Override public boolean canLink(net.minecraft.world.item.ItemStack stack){return stack.is(ModItem.STRUCTURE_SCHEDULER.get());}
        @Override public void link(net.minecraft.world.item.ItemStack stack,net.minecraft.core.GlobalPos pos){net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,stack,t->{t.putString("SchedulerDimension",pos.dimension().location().toString());t.putLong("SchedulerPosition",pos.pos().asLong());});}
        @Override public void unlink(net.minecraft.world.item.ItemStack stack){net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,stack,t->{t.remove("SchedulerDimension");t.remove("SchedulerPosition");});}
    }
    @Override public void appendHoverText(net.minecraft.world.item.ItemStack stack,TooltipContext context,java.util.List<net.minecraft.network.chat.Component> lines,net.minecraft.world.item.TooltipFlag flag){
        lines.add(net.minecraft.network.chat.Component.translatable("tooltip.ae2ts.scheduler."+(connection(stack)==null?"unlinked":"linked")).withStyle(connection(stack)==null?net.minecraft.ChatFormatting.GRAY:net.minecraft.ChatFormatting.AQUA));
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        var player=context.getPlayer(); var level=context.getLevel();
        if(player!=null&&level.getBlockState(context.getClickedPos()).is(UnificationSquareControllerRegistration.BLOCK.get())){
            if(level.isClientSide)return InteractionResult.SUCCESS;
            if(player instanceof ServerPlayer server)return UnificationScheduler.build(server,context.getClickedPos())?InteractionResult.CONSUME:InteractionResult.FAIL;
        }
        if(player!=null&&level.getBlockState(context.getClickedPos()).is(org.ae2ts.ae2ts.Ae2ts.PHOTOELECTRIC_IRRADIATION_CONTROLLER.get())){
            if(level.isClientSide)return InteractionResult.SUCCESS;
            if(player instanceof ServerPlayer server)return PhotoelectricScheduler.build(server,context.getClickedPos())?InteractionResult.CONSUME:InteractionResult.FAIL;
        }
        if(player!=null&&level.getBlockState(context.getClickedPos()).is(ParityLeftHelixHubRegistration.BLOCK.get())){
            if(level.isClientSide)return InteractionResult.SUCCESS;
            if(player instanceof ServerPlayer server)return org.ae2ts.ae2ts.parity.ParityHelixScheduler.build(server,context.getClickedPos())?InteractionResult.CONSUME:InteractionResult.FAIL;
        }
        if(player!=null&&level.getBlockState(context.getClickedPos()).is(SilverKeyholeRegistration.BLOCK.get())){
            if(level.isClientSide)return InteractionResult.SUCCESS;
            if(player instanceof ServerPlayer server)
                return org.ae2ts.ae2ts.ishtar.IshtarGateScheduler.build(server,context.getClickedPos())?InteractionResult.CONSUME:InteractionResult.FAIL;
        }
        if(player!=null&&player.isShiftKeyDown()&&level.getBlockState(context.getClickedPos()).is(LuxCrystalBlockRegistration.BLOCK.get())){
            if(level.isClientSide)return InteractionResult.SUCCESS;
            if(player instanceof ServerPlayer server)
                return org.ae2ts.ae2ts.dimension.portal.CollapseStructureScheduler.build(server,context.getClickedPos())?InteractionResult.CONSUME:InteractionResult.FAIL;
        }
        if(player!=null&&player.isShiftKeyDown()&&level.getBlockState(context.getClickedPos()).is(CosmicEyeRegistration.BLOCK.get())){
            if(level.isClientSide)return InteractionResult.SUCCESS;
            if(player instanceof ServerPlayer server&&level.getBlockEntity(context.getClickedPos()) instanceof org.ae2ts.ae2ts.cosmiceye.CosmicEyeBlockEntity eye)
                return org.ae2ts.ae2ts.cosmiceye.CosmicEyeOperations.build(server,eye)?InteractionResult.CONSUME:InteractionResult.FAIL;
        }
        if(player!=null&&player.isShiftKeyDown()&&level.getBlockState(context.getClickedPos()).is(GeometricDeconstructionCubeRegistration.BLOCK.get())){
            if(level.isClientSide)return InteractionResult.SUCCESS;
            if(player instanceof ServerPlayer server&&level.getBlockEntity(context.getClickedPos()) instanceof org.ae2ts.ae2ts.hollow.HollowBlockEntity hollow)
                return org.ae2ts.ae2ts.hollow.HollowScheduler.build(server,hollow)?InteractionResult.CONSUME:InteractionResult.FAIL;
        }
        if(player!=null&&player.isShiftKeyDown()&&level.getBlockState(context.getClickedPos()).is(SpacetimeFactoryNucleusRegistration.BLOCK.get())){
            if(level.isClientSide)return InteractionResult.SUCCESS;
            if(player instanceof ServerPlayer server&&level.getBlockEntity(context.getClickedPos()) instanceof org.ae2ts.ae2ts.factory.FactoryBlockEntity factory)
                return org.ae2ts.ae2ts.factory.FactoryScheduler.build(server,factory)?InteractionResult.CONSUME:InteractionResult.FAIL;
        }
        if(player!=null&&level.getBlockState(context.getClickedPos()).is(AccessPortRegistration.SPATIAL_GEOMETRY.block().get())) {
            if(level.isClientSide)return InteractionResult.SUCCESS;
            if(player instanceof ServerPlayer server&&level.getBlockEntity(context.getClickedPos()) instanceof AccessPortBlockEntity port)
                return org.ae2ts.ae2ts.spatial.SpatialScheduler.build(server,port)?InteractionResult.CONSUME:InteractionResult.FAIL;
        }
        if (player==null
                || !level.getBlockState(context.getClickedPos()).is(AccessPortRegistration.TIME_CUBE.block().get())) return InteractionResult.PASS;
        if(level.isClientSide)return InteractionResult.SUCCESS;
        if(player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(context.getClickedPos()) instanceof AccessPortBlockEntity port)
            return RecursiveTimeEntropyArrayStructure.tryBuild(serverPlayer,port)?InteractionResult.CONSUME:InteractionResult.FAIL;
        return InteractionResult.PASS;
    }
}

