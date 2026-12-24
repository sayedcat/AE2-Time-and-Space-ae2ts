package org.ae2ts.ae2ts.equipment.gravity;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public final class GravityProbeItem extends Item {
    public GravityProbeItem(Properties properties){super(properties);}
    public static int gravity(ItemStack stack){
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        return tag.contains("GravityLevel")?net.minecraft.util.Mth.clamp(tag.getInt("GravityLevel"),1,20):10;
    }
    public static void setGravity(ItemStack stack,int value){
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->tag.putInt("GravityLevel",net.minecraft.util.Mth.clamp(value,1,20)));
    }
    public static boolean aimingAtAir(Player player){
        var from=player.getEyePosition();var to=from.add(player.getViewVector(1).scale(player.blockInteractionRange()));
        if(player.level().clip(new ClipContext(from,to,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,player)).getType()!=HitResult.Type.MISS)return false;
        var reach=player.entityInteractionRange();var end=from.add(player.getViewVector(1).scale(reach));
        return net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(player,from,end,
                player.getBoundingBox().expandTowards(end.subtract(from)).inflate(1),
                e->!e.isSpectator()&&e.isPickable(),reach*reach)==null;
    }
    public static void adjust(Player player,InteractionHand hand,int delta){
        var stack=player.getItemInHand(hand);
        if(!(stack.getItem() instanceof GravityProbeItem)||!player.isAlive()||player.isSpectator()||!aimingAtAir(player))return;
        setGravity(stack,gravity(stack)+delta);player.getInventory().setChanged();
        GravityProbeControl.update(player);
        player.displayClientMessage(Component.translatable("message.ae2ts.gravity_probe.level",gravity(stack)),true);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        if(!aimingAtAir(player))return InteractionResultHolder.pass(player.getItemInHand(hand));
        if(!level.isClientSide)adjust(player,hand,-1);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("tooltip.ae2ts.gravity_probe.level",gravity(stack)).withStyle(net.minecraft.ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.ae2ts.gravity_probe.controls").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
