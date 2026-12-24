package org.ae2ts.ae2ts.integration.jade;

import appeng.core.localization.InGameTooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.injector.TimeInjectorBlock;
import org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity;
import org.ae2ts.ae2ts.engraver.TimeEngraverBlock;
import org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity;
import org.ae2ts.ae2ts.machine.TimeMachineStatus;
import org.ae2ts.ae2ts.block.AccessPortBlock;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;
import org.ae2ts.ae2ts.block.AccessPortRegistration;
import org.ae2ts.ae2ts.request.NetworkRequestBlock;
import org.ae2ts.ae2ts.request.NetworkRequestBlockEntity;
import org.ae2ts.ae2ts.block.SpacetimeLogicGateBlock;
import org.ae2ts.ae2ts.logic.SpacetimeLogicGateBlockEntity;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

/** Jade discovers this optional integration; the base mod never loads it itself. */
@WailaPlugin
public final class TimeMachineJadePlugin implements IWailaPlugin {
    @Override public void register(IWailaCommonRegistration registration) {
        for(var name:java.util.List.of("GroveCrafterBlockEntity","PyreBlockEntity"))try {registration.registerBlockDataProvider(Provider.INSTANCE,Class.forName("mysticmods.roots.blockentity."+name).asSubclass(net.minecraft.world.level.block.entity.BlockEntity.class));}catch(ClassNotFoundException ignored){}
        try {registration.registerBlockDataProvider(Provider.INSTANCE,Class.forName("de.ellpeck.naturesaura.blocks.tiles.BlockEntityNatureAltar").asSubclass(net.minecraft.world.level.block.entity.BlockEntity.class));}catch(ClassNotFoundException ignored){}
        for(var name:java.util.List.of("com.hollingsworth.arsnouveau.common.block.tile.EnchantingApparatusTile","com.sammy.malum.common.block.curiosities.spirit_altar.SpiritAltarBlockEntity","com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity"))try {registration.registerBlockDataProvider(Provider.INSTANCE,Class.forName(name).asSubclass(net.minecraft.world.level.block.entity.BlockEntity.class));}catch(ClassNotFoundException ignored){}

        for(var name:java.util.List.of("InfusionAltarTileEntity","AwakeningAltarTileEntity"))try {
            registration.registerBlockDataProvider(Provider.INSTANCE,Class.forName("com.blakebr0.mysticalagriculture.tileentity."+name).asSubclass(net.minecraft.world.level.block.entity.BlockEntity.class));
        }catch(ClassNotFoundException ignored){}
        try {registration.registerBlockDataProvider(Provider.INSTANCE,Class.forName("com.brandon3055.draconicevolution.blocks.tileentity.TileFusionCraftingCore").asSubclass(net.minecraft.world.level.block.entity.BlockEntity.class));}catch(ClassNotFoundException ignored){}

        try {
            registration.registerBlockDataProvider(Provider.INSTANCE,Class.forName("com.stal111.forbidden_arcanus.common.block.entity.forge.HephaestusForgeBlockEntity").asSubclass(net.minecraft.world.level.block.entity.BlockEntity.class));
        } catch(ClassNotFoundException ignored) { }
        try {
            var type=Class.forName("com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity")
                    .asSubclass(net.minecraft.world.level.block.entity.BlockEntity.class);
            registration.registerBlockDataProvider(Provider.INSTANCE,type);
        } catch (ClassNotFoundException ignored) { }
        registration.registerBlockDataProvider(Provider.INSTANCE, org.ae2ts.ae2ts.cosmiceye.CosmicEyeBlockEntity.class);
        registration.registerBlockDataProvider(Provider.INSTANCE, TimeInjectorBlockEntity.class);
        registration.registerBlockDataProvider(Provider.INSTANCE, TimeEngraverBlockEntity.class);
        registration.registerBlockDataProvider(Provider.INSTANCE, org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity.class);
        registration.registerBlockDataProvider(Provider.INSTANCE, AccessPortBlockEntity.class);
        registration.registerBlockDataProvider(Provider.INSTANCE, NetworkRequestBlockEntity.class);
        registration.registerBlockDataProvider(Provider.INSTANCE, SpacetimeLogicGateBlockEntity.class);
        registration.registerBlockDataProvider(Provider.INSTANCE, org.ae2ts.ae2ts.neural.SympatheticBlockEntity.class);
    }
    @Override public void registerClient(IWailaClientRegistration registration) {
        for(var name:java.util.List.of("GroveCrafterBlock","PyreBlock"))try {registration.registerBlockComponent(Provider.INSTANCE,Class.forName("mysticmods.roots.block."+name).asSubclass(net.minecraft.world.level.block.Block.class));}catch(ClassNotFoundException ignored){}
        try {registration.registerBlockComponent(Provider.INSTANCE,Class.forName("de.ellpeck.naturesaura.blocks.BlockNatureAltar").asSubclass(net.minecraft.world.level.block.Block.class));}catch(ClassNotFoundException ignored){}
        for(var name:java.util.List.of("com.hollingsworth.arsnouveau.common.block.EnchantingApparatusBlock","com.sammy.malum.common.block.curiosities.spirit_altar.SpiritAltarBlock","com.klikli_dev.occultism.common.block.GoldenSacrificialBowlBlock"))try {registration.registerBlockComponent(Provider.INSTANCE,Class.forName(name).asSubclass(net.minecraft.world.level.block.Block.class));}catch(ClassNotFoundException ignored){}

        for(var name:java.util.List.of("InfusionAltarBlock","AwakeningAltarBlock"))try {
            registration.registerBlockComponent(Provider.INSTANCE,Class.forName("com.blakebr0.mysticalagriculture.block."+name).asSubclass(net.minecraft.world.level.block.Block.class));
        }catch(ClassNotFoundException ignored){}
        try {registration.registerBlockComponent(Provider.INSTANCE,Class.forName("com.brandon3055.draconicevolution.blocks.machines.FusionCraftingCore").asSubclass(net.minecraft.world.level.block.Block.class));}catch(ClassNotFoundException ignored){}

        try {
            registration.registerBlockComponent(Provider.INSTANCE,Class.forName("com.stal111.forbidden_arcanus.common.block.HephaestusForgeBlock").asSubclass(net.minecraft.world.level.block.Block.class));
        } catch(ClassNotFoundException ignored) { }
        try {
            var type=Class.forName("com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock")
                    .asSubclass(net.minecraft.world.level.block.Block.class);
            registration.registerBlockComponent(Provider.INSTANCE,type);
        } catch (ClassNotFoundException ignored) { }
        registration.addRayTraceCallback((hit,accessor,original)-> {
            var mc=net.minecraft.client.Minecraft.getInstance();
            if(mc.level==null || mc.getCameraEntity()==null) return accessor;
            var camera=mc.getCameraEntity();
            var start=camera.getEyePosition(1);
            var direction=camera.getViewVector(1);
            double nearest=hit==null || hit.getType()==net.minecraft.world.phys.HitResult.Type.MISS ? 32 : Math.min(32,start.distanceTo(hit.getLocation()));
            org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalBlockEntity chosen=null;
            // The field has no collision shape, so the normal block ray trace
            // misses it. Inspect block entities in already loaded chunks along
            // the short ray; this is stable across chunk reloads and
            // keeps the field a non-entity while still making it Jade-targetable.
            var candidates = new java.util.HashSet<org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalBlockEntity>();
            var end=start.add(direction.scale(nearest));
            var search=new net.minecraft.world.phys.AABB(start,end).inflate(org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalBlockEntity.RADIUS);
            for(int cx=net.minecraft.util.Mth.floor(search.minX)>>4;cx<=(net.minecraft.util.Mth.floor(search.maxX)>>4);cx++) {
                for(int cz=net.minecraft.util.Mth.floor(search.minZ)>>4;cz<=(net.minecraft.util.Mth.floor(search.maxZ)>>4);cz++) {
                    var chunk=mc.level.getChunkSource().getChunk(cx,cz,false);
                    if(chunk==null) continue;
                    for(var blockEntity:chunk.getBlockEntities().values())
                        if(blockEntity instanceof org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalBlockEntity field && !field.isRemoved())
                            candidates.add(field);
                }
            }
            for(var field:candidates) {
                var delta=start.subtract(net.minecraft.world.phys.Vec3.atCenterOf(field.getBlockPos()));
                double r=field.radius(0), b=delta.dot(direction), c=delta.lengthSqr()-r*r, discriminant=b*b-c;
                if(discriminant<0) continue;
                double distance=c<=0?0:-b-Math.sqrt(discriminant);
                if(distance>=0 && distance<nearest) {nearest=distance;chosen=field;}
            }
            if(chosen==null) return accessor;
            var fieldHit=new net.minecraft.world.phys.BlockHitResult(start.add(direction.scale(nearest)),net.minecraft.core.Direction.getNearest(direction.x,direction.y,direction.z).getOpposite(),chosen.getBlockPos(),false);
            return registration.blockAccessor().level(mc.level).player(mc.player).hit(fieldHit).blockState(chosen.getBlockState()).blockEntity(chosen)
                    .serverData(new CompoundTag()).serverConnected(registration.isServerConnected()).showDetails(registration.isShowDetailsPressed()).build();
        });
        registration.registerBlockComponent(Provider.INSTANCE, org.ae2ts.ae2ts.block.CosmicEyeBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, TimeInjectorBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, TimeEngraverBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, AccessPortBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, NetworkRequestBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, SpacetimeLogicGateBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, org.ae2ts.ae2ts.neural.SympatheticBlock.class);
    }

    public enum Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;
        private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("ae2ts", "machine_status");
        @Override public ResourceLocation getUid() { return ID; }
        // Jade's energy bar uses priority 1000; keep status below it and above the mod name (9999).
        @Override public int getDefaultPriority() { return 1100; }
        public static void cosmicEyeData(CompoundTag tag, org.ae2ts.ae2ts.cosmiceye.CosmicEyeBlockEntity eye){
            tag.putInt("ae2ts:cosmic_eye_formed",eye.formed()?1:0);
            tag.putBoolean("ae2ts:cosmic_eye_online",eye.mainNode().isActive());
        }
        public static java.util.List<Component> cosmicEyeStatusLines(CompoundTag tag){
            boolean formed=tag.getInt("ae2ts:cosmic_eye_formed")==1;
            return java.util.List.of(Component.translatable("gui.ae2ts.cosmic_eye.formed_"+(formed?1:0)).withStyle(formed?ChatFormatting.GREEN:ChatFormatting.RED),
                    (tag.getBoolean("ae2ts:cosmic_eye_online")?InGameTooltip.DeviceOnline:InGameTooltip.DeviceOffline).text().withStyle(ChatFormatting.GRAY));
        }
        @Override public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            if(accessor.getBlockEntity() instanceof org.ae2ts.ae2ts.cosmiceye.CosmicEyeBlockEntity eye)cosmicEyeData(tag,eye);
            if(accessor.getBlockEntity() instanceof org.ae2ts.ae2ts.compat.magic.TimeMagicHost host){
                var altar=host.ae2ts$timeMagic();
                if(altar.infiltrated){
                    tag.putString("ae2ts:time_magic_name",host.ae2ts$name(altar.installed()));
                    if(altar.task)tag.putString("ae2ts:time_magic_status",altar.status);
                    if(altar.installed())tag.putString("ae2ts:device_status",altar.node()!=null&&altar.node().isActive()?"online":"offline");
                }
            }
            if(accessor.getBlockEntity() instanceof org.ae2ts.ae2ts.compat.mystical.TimeAltarHost host){
                var altar=host.ae2ts$timeAltar();
                if(altar.infiltrated){
                    tag.putString("ae2ts:time_altar_name",host.ae2ts$name(altar.installed()));
                    if(altar.task)tag.putString("ae2ts:time_altar_status",altar.status);
                    if(altar.installed())tag.putString("ae2ts:device_status",altar.node()!=null&&altar.node().isActive()?"online":"offline");
                }
            }
            if(accessor.getBlockEntity() instanceof org.ae2ts.ae2ts.compat.faa.TimeForgeHost host){
                var forge=host.ae2ts$timeForge();
                if(forge.infiltrated){
                    tag.putString("ae2ts:time_forge_name",forge.installed()?"block.ae2ts.time_forge_tier_"+org.ae2ts.ae2ts.compat.faa.TimeForgeAccess.tier(host):"block.ae2ts.time_infiltrated_forge");
                    tag.putString("ae2ts:time_forge_status",forge.workIssue());
                    if(forge.installed())tag.putString("ae2ts:device_status",forge.node()!=null&&forge.node().isActive()?"online":"offline");
                }
            }
            if(accessor.getBlockEntity() instanceof org.ae2ts.ae2ts.compat.draconic.TimeFusionHost host){
                var fusion=host.ae2ts$timeFusion();
                if(fusion.infiltrated){
                    tag.putString("ae2ts:time_fusion_name",fusion.installed()?"block.ae2ts.time_fusion_core":"block.ae2ts.time_infiltrated_fusion_core");
                    if(fusion.task)tag.putString("ae2ts:time_fusion_status",fusion.status);
                    if(fusion.installed())tag.putString("ae2ts:device_status",fusion.node()!=null&&fusion.node().isActive()?"online":"offline");
                }
            }
            if(accessor.getBlockEntity() instanceof org.ae2ts.ae2ts.compat.create.TimeCrafterHost host){
                var crafter=host.ae2ts$timeCrafter();
                if(crafter.infiltrated){
                    tag.putString("ae2ts:time_crafter_name",crafter.installed()?"block.ae2ts.time_mechanical_crafter":"block.ae2ts.time_infiltrated_mechanical_crafter");
                    tag.putString("ae2ts:time_crafter_status",crafter.status);
                    if(crafter.installed())tag.putString("ae2ts:device_status",crafter.node()!=null&&crafter.node().isActive()?"online":"offline");
                }
            }
            if (accessor.getBlockEntity() instanceof TimeMachineStatus machine)
                tag.putString("ae2ts:device_status", machine.deviceStatus());
            if (accessor.getBlockEntity() instanceof NetworkRequestBlockEntity point)
                tag.putString("ae2ts:device_status", point.node.isActive() ? "online" : "offline");
            if (accessor.getBlockEntity() instanceof SpacetimeLogicGateBlockEntity gate)
                tag.putString("ae2ts:device_status", gate.node.isActive() ? "online" : "offline");
            if (accessor.getBlockEntity() instanceof org.ae2ts.ae2ts.neural.SympatheticBlockEntity unit)
                tag.putString("ae2ts:device_status", unit.online() ? "online" : "offline");
            if (accessor.getBlockEntity() instanceof AccessPortBlockEntity port) {
                if(port.isSpatialPort()){
                    tag.putInt("ae2ts:spatial_stage",port.spatial().formed()?2:0);
                    tag.putBoolean("ae2ts:spatial_online",port.spatial().online());
                }
                if(port.getBlockState().is(AccessPortRegistration.TIME_CUBE.block().get())){
                    boolean formed=port.refreshCubeAnimation();
                    tag.putInt("ae2ts:array_formation",formed?2:port.shellBuilt()?1:0);
                    tag.putBoolean("ae2ts:array_online",port.deviceOnline());
                }
            }
        }
        /** Build both lines exclusively from server data; absent data never claims the device is online. */
        public static java.util.List<Component> arrayStatusLines(CompoundTag tag){
            int stage=tag.getInt("ae2ts:array_formation");
            var color=stage==2?ChatFormatting.GREEN:stage==1?ChatFormatting.YELLOW:ChatFormatting.RED;
            boolean online=stage==2&&tag.getBoolean("ae2ts:array_online");
            return java.util.List.of(
                    Component.translatable("jade.ae2ts.entropy_array.formation",
                            Component.translatable("jade.ae2ts.entropy_array.stage_"+(stage>=0&&stage<=2?stage:0))).withStyle(color),
                    (online ? InGameTooltip.DeviceOnline : InGameTooltip.DeviceOffline).text()
                            .withStyle(ChatFormatting.GRAY));
        }
        public static java.util.List<Component> spatialStatusLines(CompoundTag tag){
            boolean formed=tag.getInt("ae2ts:spatial_stage")==2;
            return java.util.List.of(
                    Component.translatable("gui.ae2ts.spatial.stage_"+(formed?2:0)).withStyle(formed?ChatFormatting.GREEN:ChatFormatting.RED),
                    (formed&&tag.getBoolean("ae2ts:spatial_online")?InGameTooltip.DeviceOnline:InGameTooltip.DeviceOffline).text().withStyle(ChatFormatting.GRAY));
        }
        @Override public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if(accessor.getBlockEntity() instanceof org.ae2ts.ae2ts.cosmiceye.CosmicEyeBlockEntity)
                for(var line:cosmicEyeStatusLines(accessor.getServerData()))tooltip.add(line);
            String magicName=accessor.getServerData().getString("ae2ts:time_magic_name");
            if(!magicName.isEmpty()){
                tooltip.replace(JadeIds.CORE_OBJECT_NAME,Component.translatable(magicName));
                String issue=accessor.getServerData().getString("ae2ts:time_magic_status");
                if(!issue.isEmpty())tooltip.add(Component.translatable("gui.ae2ts.time_magic."+issue).withStyle(ChatFormatting.RED));
            }
            String altarName=accessor.getServerData().getString("ae2ts:time_altar_name");
            if(!altarName.isEmpty()){
                tooltip.replace(JadeIds.CORE_OBJECT_NAME,Component.translatable(altarName));
                String issue=accessor.getServerData().getString("ae2ts:time_altar_status");
                if(!issue.isEmpty())tooltip.add(Component.translatable("gui.ae2ts.time_altar."+issue).withStyle(ChatFormatting.RED));
            }
            String forgeName=accessor.getServerData().getString("ae2ts:time_forge_name");
            if(!forgeName.isEmpty()){
                tooltip.replace(JadeIds.CORE_OBJECT_NAME,Component.translatable(forgeName));
                String issue=accessor.getServerData().getString("ae2ts:time_forge_status");
                if(!issue.isEmpty())tooltip.add(Component.translatable("gui.ae2ts.time_forge."+issue).withStyle(ChatFormatting.RED));
            }
            String fusionName=accessor.getServerData().getString("ae2ts:time_fusion_name");
            if(!fusionName.isEmpty()){
                tooltip.replace(JadeIds.CORE_OBJECT_NAME,Component.translatable(fusionName));
                String issue=accessor.getServerData().getString("ae2ts:time_fusion_status");
                if(!issue.isEmpty())tooltip.add(Component.translatable("gui.ae2ts.time_fusion."+issue).withStyle(ChatFormatting.RED));
            }
            String crafterName=accessor.getServerData().getString("ae2ts:time_crafter_name");
            if(!crafterName.isEmpty()){
                tooltip.replace(JadeIds.CORE_OBJECT_NAME,Component.translatable(crafterName));
                String issue=accessor.getServerData().getString("ae2ts:time_crafter_status");
                if(!issue.isEmpty())tooltip.add(Component.translatable("gui.ae2ts.time_crafter."+issue).withStyle(ChatFormatting.RED));
            }
            var status = accessor.getServerData().getString("ae2ts:device_status");
            if(status.isEmpty() && (accessor.getBlockEntity() instanceof NetworkRequestBlockEntity
                    || accessor.getBlockEntity() instanceof SpacetimeLogicGateBlockEntity
                    || accessor.getBlockEntity() instanceof org.ae2ts.ae2ts.neural.SympatheticBlockEntity))status="offline";
            var text = switch (status) {
                case "online" -> InGameTooltip.DeviceOnline;
                case "offline" -> InGameTooltip.DeviceOffline;
                case "missing_channel" -> InGameTooltip.DeviceMissingChannel;
                default -> null;
            };
            if (text != null) {
                // Match AE2's native node-state line, also used by Lightning Tech machines.
                tooltip.add(text.text().withStyle(ChatFormatting.GRAY));
            }
            if (accessor.getBlockEntity() instanceof AccessPortBlockEntity port
                    && port.getBlockState().is(AccessPortRegistration.TIME_CUBE.block().get())) {
                for(var line:arrayStatusLines(accessor.getServerData()))tooltip.add(line);
            }
            if(accessor.getBlockEntity() instanceof AccessPortBlockEntity port&&port.isSpatialPort()){
                for(var line:spatialStatusLines(accessor.getServerData()))tooltip.add(line);
            }
            // Stored FE uses Jade's native energy bar through the read-only capability.
        }
    }
}
