package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.*;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VectorGameTests {
    private static final BlockPos HOST = new BlockPos(2,1,1), CHEST = new BlockPos(4,1,1), FURNACE = new BlockPos(2,1,4);
    private static final AEItemKey IRON = AEItemKey.of(Items.IRON_INGOT);
    @GameTest(template="empty") public static void vectorDisplayVisibilityPersistsAndSyncs(GameTestHelper h){
        h.setBlock(HOST,block(0));var links=((TimeTechInterfaceBlockEntity)h.getBlockEntity(HOST)).vectorConnections();
        h.assertTrue(links.display(),"Previously unconfigured interfaces keep visible vectors by default");
        links.setDisplay(false);h.assertFalse(links.display(),"Visibility toggle hides this interface's vector display");
        var saved=new net.minecraft.nbt.CompoundTag();links.save(saved);var copy=new VectorConnections((TimeTechInterfaceBlockEntity)h.getBlockEntity(HOST));copy.load(saved);
        h.assertFalse(copy.display(),"Hidden mode survives NBT save and load");
        var wire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try{links.write(wire);copy.read(wire);h.assertFalse(copy.display(),"Hidden mode synchronizes through the block update stream");h.assertTrue(wire.readableBytes()==0,"Display sync consumes its complete payload");}finally{wire.release();}
        var legacy=saved.copy();legacy.getCompound("Ae2tsVector").remove("Display");copy.load(legacy);
        h.assertTrue(copy.display(),"Older interface saves retain the previous visible default");
        links.setDisplay(true);h.assertTrue(links.display(),"Show mode restores the display");h.succeed();
    }
    @GameTest(template="empty") public static void twelveSameFaceTargetsHaveIndependentSettingsAndPersist(GameTestHelper h){
        h.setBlock(HOST,block(0));var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(HOST);var links=host.vectorConnections();
        for(int i=0;i<12;i++){int number=links.reserve(Direction.EAST);h.assertTrue(links.connect(number,host.getBlockPos().offset(3,i,1),Direction.UP),"Same source face target "+i);}
        links.cyclePortMode(2,false);links.togglePortAcceleration(3,0);
        h.assertTrue(!links.settings(1).equals(links.settings(2))&&!links.settings(1).equals(links.settings(3)),"Each same-face target has independent settings");
        var saved=new net.minecraft.nbt.CompoundTag();links.save(saved);var copy=new VectorConnections(host);copy.load(saved);
        h.assertTrue(copy.ports().equals(links.ports())&&copy.ports().stream().filter(VectorConnections.Port::connected).count()==12,"All twelve same-face targets survive load");
        for(var port:links.ports())h.assertTrue(copy.settings(port.number()).equals(links.settings(port.number())),"Settings survive for "+port.number());
        h.assertTrue(copy.disconnect(5)&&copy.get(4).connected()&&copy.get(6).connected(),"Disconnect affects only exact target");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=140) public static void timeMasterSlaveAndAirCancel(GameTestHelper h){pairCancel(h,0);}
    @GameTest(template="empty",timeoutTicks=140) public static void catchupMasterSlaveAndAirCancel(GameTestHelper h){pairCancel(h,1);}
    @GameTest(template="empty",timeoutTicks=140) public static void surpassMasterSlaveAndAirCancel(GameTestHelper h){pairCancel(h,2);}
    private static void pairCancel(GameTestHelper h,int variant){
        h.setBlock(HOST,block(variant));h.setBlock(CHEST,Blocks.CHEST);h.setBlock(FURNACE,Blocks.STONE);
        var otherPos=new BlockPos(4,1,3);h.setBlock(otherPos,block((variant+1)%3));
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(HOST);var links=host.vectorConnections();
        h.runAtTickTime(3,()->{
            var player=GameTestPlayers.create(h);player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            var tool=ModItem.VECTOR.get().getDefaultInstance();player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,tool);player.setShiftKeyDown(true);
            try{
                h.assertTrue(VectorItem.use(player,tool,h.absolutePos(CHEST),Direction.UP)==net.minecraft.world.InteractionResult.FAIL,"Slave cannot precede master");
                VectorItem.use(player,tool,host.getBlockPos(),Direction.EAST);
                VectorItem.use(player,tool,h.absolutePos(CHEST),Direction.UP);
                h.assertTrue(links.get(1).connected()&&links.get(2)!=null&&!links.get(2).connected(),"Successful link retains source and creates next endpoint");
                h.assertTrue(VectorItem.use(player,tool,h.absolutePos(CHEST),Direction.UP)==net.minecraft.world.InteractionResult.FAIL&&!links.get(2).connected(),"Duplicate keeps pending endpoint");
                h.assertTrue(VectorItem.use(player,tool,h.absolutePos(FURNACE),Direction.NORTH).consumesAction(),"Second target needs no source reselection");
                h.assertTrue(links.get(2).connected()&&links.get(2).face()==Direction.EAST&&links.get(3)!=null,"Two targets share exact source face");
                var tool2=ModItem.VECTOR.get().getDefaultInstance();VectorItem.use(player,tool2,host.getBlockPos(),Direction.EAST);
                h.assertTrue(links.get(4)!=null,"Independent tool can select an occupied source face");
                VectorItem.use(player,tool,h.absolutePos(otherPos),Direction.NORTH);
                h.assertTrue(links.get(3)==null&&links.get(1).connected()&&links.get(2).connected()&&links.get(4)!=null,"Other interface cancels only current pending endpoint");
                h.assertTrue(((TimeTechInterfaceBlockEntity)h.getBlockEntity(otherPos)).vectorConnections().ports().isEmpty(),"Cancel neither connects nor selects other interface");
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,tool2);
                var result=player.gameMode.useItem(player,h.getLevel(),tool2,net.minecraft.world.InteractionHand.MAIN_HAND);
                h.assertTrue(result.consumesAction()&&links.get(4)==null&&links.ports().size()==2,"Actual shift air ends session and preserves completed links");
                var tag=new net.minecraft.nbt.CompoundTag();links.save(tag);var copy=new VectorConnections(host);copy.load(tag);
                h.assertTrue(copy.ports().equals(links.ports()),"Sparse numbering persists");
                var wire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
                try{links.write(wire);copy.read(wire);h.assertTrue(copy.ports().equals(links.ports())&&wire.readableBytes()==0,"Continuous endpoints synchronize through unchanged wire format");}finally{wire.release();}
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,tool);
                VectorItem.use(player,tool,host.getBlockPos(),Direction.UP);int last=links.ports().getLast().number();
                h.assertTrue(last==5,"Cancelled IDs never reused");
                player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);VectorItem.cancel(player,tool);
                h.assertTrue(links.get(last)!=null,"Cancel enforces source edit permission");
                player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);VectorItem.cancel(player,tool);
                h.assertTrue(links.get(last)==null&&links.reserve(Direction.DOWN)>last,"Only unpaired endpoint removed");h.succeed();
            }finally{player.closeContainer();h.getLevel().getServer().getPlayerList().remove(player);}
        });
    }
    @GameTest(template="empty")
    public static void directionalArrowGeometryIsCachedAndPointsAtReceiver(GameTestHelper h) {
        var origin = new BlockPos(3,8,-5);
        for (var face : Direction.values()) {
            for (var offset : new BlockPos[]{new BlockPos(7,0,0),new BlockPos(0,7,0),new BlockPos(0,0,7),
                    new BlockPos(-4,-3,-2),new BlockPos(1,0,0)}) {
                var port = new VectorConnections.Port(1,Direction.UP,origin.offset(offset),face);
                var line = VectorLinkGeometry.create(origin,port);
                h.assertTrue(line.inputArrow().length==60&&line.outputArrow().length==60,"Five arrowhead quads cached per direction");
                var axis=line.end().subtract(line.start()).normalize();
                for(boolean output:new boolean[]{false,true}) {
                    var mesh=line.arrow(output);
                    h.assertTrue(mesh==line.arrow(output),"Arrow lookup reuses mesh");
                    var tip=output?line.end():line.start();
                    var backward=output?axis.scale(-1):axis;
                    var actualTip=new net.minecraft.world.phys.Vec3(mesh[6],mesh[7],mesh[8]);
                    h.assertTrue(actualTip.distanceTo(tip)<.00001,"Arrow tip at receiving endpoint");
                    for(int i=0;i<mesh.length;i+=3){
                        var p=new net.minecraft.world.phys.Vec3(mesh[i],mesh[i+1],mesh[i+2]);
                        h.assertTrue(Double.isFinite(p.lengthSqr())&&p.subtract(tip).dot(backward)>=-.00001,"Arrow base always behind destination tip");
                        double depth=p.subtract(tip).dot(backward);
                        h.assertTrue(depth<=.20001&&p.subtract(tip).subtract(backward.scale(depth)).length()<=Math.sqrt(2)*.07+.00001,"Compact arrowhead stays within half-size length and width");
                    }
                }
            }
        }
        h.assertTrue(VectorLinkGeometry.color(false)==0xFF48E0E8&&VectorLinkGeometry.color(true)==0xFFFFFFFF,"Cyan input, white output");
        h.assertTrue(VectorLinkGeometry.arrowColor(false)==0x9090DFE4&&VectorLinkGeometry.arrowColor(true)==0x90FFFFFF,"Arrowheads use softer translucent cyan and white");
        h.succeed();
    }
    @GameTest(template="empty") public static void borderlessFaceMarksAllSixPlanesModesAndGrouping(GameTestHelper h){
        var origin=new BlockPos(3,8,-5);var target=origin.offset(7,-3,4);
        for(var face:Direction.values()){
            var ports=java.util.List.of(new VectorConnections.Port(1,face,target,face),new VectorConnections.Port(2,face.getOpposite(),target,face),new VectorConnections.Port(3,face,target.offset(0,1,0),face));
            var marks=VectorFaceGeometry.create(origin,ports);
            h.assertTrue(marks.size()==2&&marks.getFirst().ports().equals(java.util.List.of(1,2))&&marks.stream().noneMatch(m->m.position().equals(origin)),"Only target marks; source never has input/output face effects");
            for(var mark:marks)for(var mesh:new float[][]{mark.surface(),mark.inputHalf(),mark.outputHalf()}){
                h.assertTrue(mesh.length==12,"One filled quad, no frame strips");
                for(int i=0;i<mesh.length;i+=3){
                    var point=new net.minecraft.world.phys.Vec3(mesh[i],mesh[i+1],mesh[i+2]);
                    var center=net.minecraft.world.phys.Vec3.atCenterOf(mark.position()).subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(origin));
                    var normal=net.minecraft.world.phys.Vec3.atLowerCornerOf(face.getNormal());
                    h.assertTrue(Double.isFinite(point.lengthSqr())&&Math.abs(point.subtract(center).dot(normal)-.503)<.00001,"All marker vertices stay on actual selected face");
                }
                var a=new net.minecraft.world.phys.Vec3(mesh[0],mesh[1],mesh[2]);var b=new net.minecraft.world.phys.Vec3(mesh[3],mesh[4],mesh[5]);var c=new net.minecraft.world.phys.Vec3(mesh[9],mesh[10],mesh[11]);
                h.assertTrue(Math.abs(b.subtract(a).cross(c.subtract(a)).length()-(mesh==mark.surface()?.9216:.4608))<.0001,"Filled surface covers entire square or exactly half");
            }
            var shared=marks.getFirst();
            for(var mark:marks)for(var mesh:new float[][]{mark.blueFrame(),mark.whiteFrame()}){
                h.assertTrue(mesh.length==48,"Dual-direction and hover frame has four strips");
                var normal=net.minecraft.world.phys.Vec3.atLowerCornerOf(face.getNormal());
                var center=net.minecraft.world.phys.Vec3.atCenterOf(mark.position()).subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(origin));
                for(int i=0;i<mesh.length;i+=3){
                    var delta=new net.minecraft.world.phys.Vec3(mesh[i],mesh[i+1],mesh[i+2]).subtract(center);
                    h.assertTrue(Math.abs(delta.dot(normal)-.504)<.00001,"Frame on selected plane, all six normals");
                    var planar=delta.subtract(normal.scale(delta.dot(normal)));
                    h.assertTrue(Math.max(Math.abs(planar.x),Math.max(Math.abs(planar.y),Math.abs(planar.z)))>=(mesh==mark.blueFrame()?.35499:.28999),"Frame center stays empty");
                }
            }
            for(int mask=0;mask<4;mask++){
                final int state=mask;
                h.assertTrue(VectorFaceGeometry.directions(shared,n->new VectorConnections.Settings(VectorResourceMode.BOTH,VectorResourceMode.BOTH,(state&1)!=0,(state&2)!=0,0),n->true)==mask,"All four live direction states follow current modes");
            }
            h.assertTrue(VectorFaceGeometry.directions(shared,n->new VectorConnections.Settings(VectorResourceMode.BOTH,VectorResourceMode.BOTH,n==1,n==2,0),n->true)==3,"Mixed ports share blue and white halves");
            h.assertTrue(VectorFaceGeometry.directions(shared,n->new VectorConnections.Settings(VectorResourceMode.BOTH,VectorResourceMode.BOTH,n==1,n==2,0),n->n==1)==1,"Invisible target does not color shared face");
            h.assertTrue(VectorFaceGeometry.directions(shared,n->new VectorConnections.Settings(VectorResourceMode.BOTH,VectorResourceMode.BOTH,true,true,0),n->false)==0,"No visible target hides face");
        }
        h.assertTrue((VectorFaceGeometry.CYAN&0xFFFFFF)==(VectorLinkGeometry.INPUT_COLOR&0xFFFFFF)&&(VectorFaceGeometry.WHITE&0xFFFFFF)==(VectorLinkGeometry.OUTPUT_COLOR&0xFFFFFF),"Filled faces match blue input and white output links");h.succeed();
    }
    private static TimeTechInterfaceBlock block(int variant) {
        return switch (variant) {
            case 0 -> TimeTechInterfaceRegistration.TIME_BLOCK.get();
            case 1 -> TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();
            default -> TimeTechInterfaceRegistration.SURPASS_BLOCK.get();
        };
    }
    @GameTest(template="empty", timeoutTicks=200) public static void timeInput(GameTestHelper h) { network(h,0); }
    @GameTest(template="empty", timeoutTicks=200) public static void catchupInput(GameTestHelper h) { network(h,1); }
    @GameTest(template="empty", timeoutTicks=200) public static void surpassInput(GameTestHelper h) { network(h,2); }
    private static void network(GameTestHelper h, int variant) {
        h.setBlock(1,1,1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(HOST,block(variant)); h.setBlock(CHEST,Blocks.CHEST); h.setBlock(FURNACE,Blocks.FURNACE);
        var host = (TimeTechInterfaceBlockEntity)h.getBlockEntity(HOST);
        var chest = (ChestBlockEntity)h.getBlockEntity(CHEST);
        var furnace = (FurnaceBlockEntity)h.getBlockEntity(FURNACE);
        host.vectorConnections().connect(host.vectorConnections().reserve(Direction.UP),chest.getBlockPos(),Direction.EAST);
        host.vectorConnections().connect(host.vectorConnections().reserve(Direction.SOUTH),furnace.getBlockPos(),Direction.UP);
        h.runAtTickTime(80, () -> {
            h.assertTrue(host.getMainNode().isActive(),"Real interface online");
            chest.setItem(0,new ItemStack(Items.IRON_INGOT,47));
            furnace.setItem(1,new ItemStack(Items.COAL,9));
            furnace.setItem(2,new ItemStack(Items.GOLD_INGOT,5));
            h.runAfterDelay(2, () -> {
                h.assertTrue(chest.isEmpty(),"Registered ticker pulls real chest");
                h.assertTrue(host.getReturnInventory().getAmount(0)==47,"Input arrives in return row, not stock");
                h.assertTrue(host.getStorage().isEmpty(),"Stock remains unchanged");
                h.assertTrue(furnace.getItem(1).getCount()==9 && furnace.getItem(2).getCount()==5,"Selected top face does not expose side fuel or bottom output");
                h.setBlock(1,1,1,Blocks.AIR);
                h.runAfterDelay(15, () -> {
                    h.assertTrue(!host.getMainNode().isActive(),"Real power loss marks interface offline");
                    chest.setItem(0,new ItemStack(Items.IRON_INGOT,11));
                    h.runAfterDelay(2, () -> {
                        h.assertTrue(chest.isEmpty() && host.getReturnInventory().getAmount(0)==58,"Offline vector input moves real source into return buffer");
                        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
                        h.runAfterDelay(35, () -> {
                            h.assertTrue(chest.isEmpty() && host.getReturnInventory().getAmount(0)==58,"Power restoration resumes exactly once");
                            h.succeed();
                        });
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=200)
    public static void actualToolPairingNumberingSaveAndStaleSource(GameTestHelper h) {
        h.setBlock(HOST,block(0)); h.setBlock(CHEST,Blocks.CHEST); h.setBlock(FURNACE,Blocks.STONE);
        h.runAtTickTime(3, () -> {
            var player = GameTestPlayers.create(h);
            try {
                player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                var tool = ModItem.VECTOR.get().getDefaultInstance();
                var host = (TimeTechInterfaceBlockEntity)h.getBlockEntity(HOST);
                player.setShiftKeyDown(true);
                VectorItem.use(player,tool,host.getBlockPos(),Direction.WEST);
                h.assertTrue(host.vectorConnections().get(1)!=null,"Shift creates port one");
                player.setShiftKeyDown(false);
                h.assertTrue(VectorItem.use(player,tool,h.absolutePos(CHEST),Direction.EAST)==net.minecraft.world.InteractionResult.PASS,"Ordinary right click does not pair");
                player.setShiftKeyDown(true);
                h.assertTrue(VectorItem.use(player,tool,host.getBlockPos(),Direction.DOWN)==net.minecraft.world.InteractionResult.FAIL,"Self prohibited");
                VectorItem.use(player,tool,h.absolutePos(CHEST),Direction.EAST);
                h.assertTrue(host.vectorConnections().get(1).target().equals(h.absolutePos(CHEST))
                        && host.vectorConnections().get(1).targetFace()==Direction.EAST,"Tool stores actual clicked face");
                VectorItem.use(player,tool,host.getBlockPos(),Direction.SOUTH);
                h.assertTrue(VectorItem.use(player,tool,h.absolutePos(CHEST),Direction.WEST)==net.minecraft.world.InteractionResult.CONSUME,"Same interface connects a second face of target");
                VectorItem.use(player,tool,host.getBlockPos(),Direction.NORTH);
                h.assertTrue(VectorItem.use(player,tool,h.absolutePos(CHEST),Direction.WEST)==net.minecraft.world.InteractionResult.FAIL,"Exact same target face remains unique");
                VectorItem.use(player,tool,h.absolutePos(FURNACE),Direction.NORTH);
                h.assertTrue(host.vectorConnections().get(3).connected(),"Plain solid block accepts port three");
                var otherPos = new BlockPos(1,1,3); h.setBlock(otherPos,block(1));
                var other = (TimeTechInterfaceBlockEntity)h.getBlockEntity(otherPos);
                h.assertTrue(other.vectorConnections().connect(other.vectorConnections().reserve(Direction.UP),h.absolutePos(CHEST),Direction.EAST),"Two interfaces may share the exact same target face");
                var registries = h.getLevel().registryAccess();
                var clone = new TimeTechInterfaceBlockEntity(host.getBlockPos(),host.getBlockState());
                clone.setLevel(h.getLevel());
                try {
                    clone.loadWithComponents(host.saveWithFullMetadata(registries),registries);
                    h.assertTrue(clone.vectorConnections().ports().equals(host.vectorConnections().ports())
                            && clone.vectorConnections().identity().equals(host.vectorConnections().identity()),"Reload preserves ports, faces and source identity: old="+host.vectorConnections().ports()+" new="+clone.vectorConnections().ports());
                    var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),registries);
                    try {
                        host.vectorConnections().write(buf); clone.vectorConnections().read(buf);
                        h.assertTrue(buf.readableBytes()==0 && clone.vectorConnections().ports().equals(host.vectorConnections().ports()),"Client wire format round trip");
                    } finally { buf.release(); }
                    var lines = clone.vectorConnections().lines();
                    h.assertTrue(lines.size()==3 && lines.get(0).vertices().length==72,"Cached thick prism for each connected face");
                    h.assertTrue(lines==clone.vectorConnections().lines(),"No mesh rebuilding per frame");
                    for(var line:lines)for(float value:line.vertices()) h.assertTrue(Float.isFinite(value),"Finite vertices");
                } finally { clone.setRemoved(); }
                player.setShiftKeyDown(true);
                player.setShiftKeyDown(true);
                VectorItem.use(player,tool,host.getBlockPos(),Direction.UP);
                h.setBlock(HOST,Blocks.AIR); h.setBlock(HOST,block(0));
                h.assertTrue(VectorItem.use(player,tool,h.absolutePos(CHEST),Direction.UP)==net.minecraft.world.InteractionResult.FAIL,"Replacing interface invalidates pending selection");
                h.assertTrue(((TimeTechInterfaceBlockEntity)h.getBlockEntity(HOST)).vectorConnections().ports().isEmpty(),"Replacement does not inherit old links");
                h.succeed();
            } finally { h.getLevel().getServer().getPlayerList().remove(player); }
        });
    }
    @GameTest(template="empty")
    public static void buffersConserveItemsTimeAndPacking(GameTestHelper h) {
        var buffer = new TimeInterfaceReturnInventory(() -> {});
        var source = new ItemStackHandler(1); source.setStackInSlot(0,new ItemStack(Items.IRON_INGOT,31));
        for(int i=0;i<9;i++)buffer.setStack(i,new GenericStack(AEItemKey.of(Items.GOLD_INGOT),Integer.MAX_VALUE));
        VectorTransfer.pullItems(source,buffer,0);
        h.assertTrue(source.getStackInSlot(0).getCount()==31,"Full buffer does not extract");
        buffer.setStack(4,new GenericStack(IRON,Integer.MAX_VALUE-3));
        VectorTransfer.pullItems(source,buffer,0);
        h.assertTrue(source.getStackInSlot(0).getCount()==28 && buffer.getAmount(4)==Integer.MAX_VALUE,"Only real room extracted");
        buffer.clear();
        var time = new TimeStorage(Long.MAX_VALUE,()->{}); time.insert(1001,Actionable.MODULATE);
        VectorTransfer.pullTime(time,buffer);
        h.assertTrue(time.amount()==0 && buffer.getKey(0)==TimeKey.INSTANCE && buffer.getAmount(0)==1001,
                "Dedicated time transfer keeps exact mB: source="+time.amount()+", buffer="+buffer.getStack(0)+", supported="+buffer.isSupportedType(TimeKey.INSTANCE));
        h.setBlock(HOST,block(0));
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(HOST);
        host.getReturnInventory().setStack(0,new GenericStack(TimeKey.INSTANCE,1001));
        h.assertTrue(host.packReturnsInItem(),"Even small time amount must be packed when broken");
        var drops=new java.util.ArrayList<ItemStack>();host.addAdditionalDrops(h.getLevel(),host.getBlockPos(),drops);
        var packed=drops.stream().filter(s->s.is(block(0).asItem())).findFirst().orElseThrow();
        var clone=new TimeTechInterfaceBlockEntity(host.getBlockPos(),host.getBlockState());clone.setLevel(h.getLevel());
        try {
            clone.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,packed.getComponents(),null);
            h.assertTrue(clone.getReturnInventory().getAmount(0)==1001 && clone.getReturnInventory().getKey(0)==TimeKey.INSTANCE,"Time survives dismantle/place");
        } finally { clone.setRemoved(); }
        var generic = host.getStorage();
        host.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,1007));
        generic.setStack(0,new GenericStack(TimeKey.INSTANCE,1007));
        host.getConfig().setStack(1,new GenericStack(AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),9000));
        generic.setStack(1,new GenericStack(AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),9000));
        VectorTransfer.pullGeneric(generic,buffer,0);
        h.assertTrue(buffer.getAmount(0)==2008 && generic.getAmount(0)==0 && generic.getAmount(1)==0 && buffer.getAmount(1)==9000,"Generic time and non-time fluid extracted exactly");
        h.succeed();
    }

    @GameTest(template="empty", timeoutTicks=220)
    public static void manyEndpointsAndLargeInventoriesRemainFair(GameTestHelper h) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(HOST,block(0));
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(HOST);
        var source=new ItemStackHandler(512);
        source.setStackInSlot(511,new ItemStack(Items.IRON_INGOT,8));
        var dest=new TimeInterfaceReturnInventory(()->{});
        for(int scan=0;scan<8;scan++)VectorTransfer.pullItems(source,dest,scan);
        h.assertTrue(source.getStackInSlot(511).isEmpty()&&dest.getAmount(0)==8,"All large-inventory slots visited by bounded scans");
        // Every physical source face can own one endpoint.
        for(int i=0;i<5;i++) {
            var pos=h.absolutePos(new BlockPos(2+i%3,3,1+i/3));
            h.getLevel().setBlock(pos,Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(host.vectorConnections().connect(host.vectorConnections().reserve(Direction.values()[i]),pos,Direction.UP),"Independent endpoint reservation");
        }
        var target=HOST.offset(0,0,3);h.setBlock(target,block(1));
        var timeHost=(TimeTechInterfaceBlockEntity)h.getBlockEntity(target);
        host.vectorConnections().connect(host.vectorConnections().reserve(Direction.EAST),timeHost.getBlockPos(),Direction.NORTH);
        h.runAtTickTime(80,()->{
            timeHost.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,1009));
            timeHost.getStorage().setStack(0,new GenericStack(TimeKey.INSTANCE,1009));
            h.runAfterDelay(10,()->{
                h.assertTrue(timeHost.getStorage().getAmount(0)==0,"Remote real interface selected face provides finite time");
                h.assertTrue(host.getReturnInventory().getKey(0)==TimeKey.INSTANCE&&host.getReturnInventory().getAmount(0)==1009,"Sixth endpoint receives exact real time without starvation");
                var saved=host.saveWithFullMetadata(h.getLevel().registryAccess());
                var clone=new TimeTechInterfaceBlockEntity(host.getBlockPos(),host.getBlockState());clone.setLevel(h.getLevel());
                try {
                    clone.loadWithComponents(saved,h.getLevel().registryAccess());
                    h.assertTrue(clone.getReturnInventory().getAmount(0)==1009&&clone.vectorConnections().ports().size()==6,"Time and all six endpoints survive same save");
                } finally {clone.setRemoved();}
                h.succeed();
            });
        });
    }
}
