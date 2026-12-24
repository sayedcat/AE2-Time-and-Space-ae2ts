package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.inventories.ISegmentedInventory;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.StorageCells;
import appeng.blockentity.misc.CellWorkbenchBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.equipment.gravity.*;

@GameTestHolder("ae2ts_gravity_tests")
@PrefixGameTestTemplate(false)
public final class GravitySlingshotGameTests {
    @GameTest(template="empty")
    public static void nativeAmmoEnergyStorageAndSerialization(GameTestHelper h) {
        var stack=GravitySlingshotRegistration.ITEM.toStack();var item=GravitySlingshotRegistration.ITEM.get();
        var inv=StorageCells.getCellInventory(stack,null);
        h.assertTrue(inv!=null,"Native AE basic cell handler accepts weapon");
        h.assertTrue(inv.insert(AEItemKey.of(Items.DIAMOND),64,Actionable.MODULATE,IActionSource.empty())==0,"Reject other ammunition");
        h.assertTrue(inv.insert(GravitySlingshotItem.ammo(),5000,Actionable.MODULATE,IActionSource.empty())==4032,"Same 512 bytes, 8 type bytes, one type as matter cannon");
        var original=AEItems.MATTER_CANNON.get();
        h.assertTrue(item.getAEMaxPower(stack)==original.getAEMaxPower(AEItems.MATTER_CANNON.stack())
                && item.getChargeRate(stack)==original.getChargeRate(AEItems.MATTER_CANNON.stack()),"Native battery capacity and charge rate match");
        h.assertTrue(!item.canFire(stack),"Uncharged cannot fire");
        var energy=stack.getCapability(Capabilities.EnergyStorage.ITEM);
        h.assertTrue(energy!=null && energy.receiveEnergy(3200,false)==3200,"Real FE charging capability");
        h.assertTrue(item.canFire(stack),"One matter-cannon shot energy enables fire");
        item.getConfigInventory(stack).setStack(0,new GenericStack(GravitySlingshotItem.ammo(),1));
        var restored=ItemStack.parseOptional(h.getLevel().registryAccess(),(net.minecraft.nbt.CompoundTag)stack.save(h.getLevel().registryAccess()));
        h.assertTrue(StorageCells.getCellInventory(restored,null).getAvailableStacks().get(GravitySlingshotItem.ammo())==4032
                && item.getConfigInventory(restored).getKey(0).equals(GravitySlingshotItem.ammo())
                && item.getAECurrentPower(restored)==item.getAECurrentPower(stack),"Ammo, energy, filter survive item NBT");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void realWorkbenchAndDriveLoadWeapon(GameTestHelper h) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,AEBlocks.DRIVE.block());h.setBlock(3,1,1,AEBlocks.CELL_WORKBENCH.block());
        h.runAfterDelay(80,()->{
            var bench=(CellWorkbenchBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            bench.getSubInventory(ISegmentedInventory.CELLS).setItemDirect(0,GravitySlingshotRegistration.ITEM.toStack());
            h.assertTrue(bench.getCell()==GravitySlingshotRegistration.ITEM.get(),"Real cell workbench recognizes weapon");
            bench.getConfig().beginBatch();
            bench.getConfig().setStack(0,new GenericStack(GravitySlingshotItem.ammo(),1));
            bench.getConfig().endBatch();
            var stack=bench.getSubInventory(ISegmentedInventory.CELLS).getStackInSlot(0);
            var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            h.assertTrue(drive.getInternalInventory().isItemValid(0,stack),"ME drive accepts configured weapon");
            drive.getInternalInventory().setItemDirect(0,stack);
            h.runAfterDelay(20,()->{
                var node=GridHelper.getNodeHost(h.getLevel(),h.absolutePos(new BlockPos(2,1,1))).getGridNode(Direction.UP);
                var network=node.getGrid().getStorageService().getInventory();
                h.assertTrue(network.insert(GravitySlingshotItem.ammo(),12,Actionable.MODULATE,IActionSource.empty())==12,"Network fills ammunition in actual drive");
                h.assertTrue(network.insert(AEItemKey.of(Items.DIAMOND),1,Actionable.MODULATE,IActionSource.empty())==0,"Drive cannot store other material");
                h.assertTrue(StorageCells.getCellInventory(stack,null).getAvailableStacks().get(GravitySlingshotItem.ammo())==12,"Weapon reports loaded ammo");
                h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void chargedShotDebitsOnceSweepsHitsAndExpires(GameTestHelper h) {
        var level=h.getLevel();var player=GameTestPlayers.create(h);var origin=h.absolutePos(new BlockPos(600,24,600));
        var chunk=new net.minecraft.world.level.ChunkPos(origin);for(int cx=-1;cx<=1;cx++)for(int cz=-1;cz<=1;cz++)level.setChunkForced(chunk.x+cx,chunk.z+cz,true);
        h.runAfterDelay(30,()->{
        player.teleportTo(origin.getX()+.5,origin.getY(),origin.getZ()+.5);player.setNoGravity(true);player.setYRot(0);player.setXRot(0);player.setGameMode(GameType.SURVIVAL);
        var stack=GravitySlingshotRegistration.ITEM.toStack();var item=GravitySlingshotRegistration.ITEM.get();player.setItemSlot(EquipmentSlot.MAINHAND,stack);
        var inv=StorageCells.getCellInventory(stack,null);inv.insert(GravitySlingshotItem.ammo(),3,Actionable.MODULATE,IActionSource.empty());item.injectAEPower(stack,4800,Actionable.MODULATE);
        var wall=BlockPos.containing(player.getEyePosition().add(0,0,5));level.getChunkAt(wall);level.setBlockAndUpdate(wall,Blocks.BEDROCK.defaultBlockState());
        h.assertTrue(!item.fireCharged(player,stack,0),"Tap without draw does not fire");
        h.assertTrue(item.fireCharged(player,stack,20),"Charged release fires");
        h.assertTrue(!item.fireCharged(player,stack,20),"Duplicate release within cooldown rejected");
        h.assertTrue(Math.abs(item.getAECurrentPower(stack)-3200) < .001
                && StorageCells.getCellInventory(stack,null).getAvailableStacks().get(GravitySlingshotItem.ammo())==2,"Exactly 1600 AE and one singularity per shot even in survival");
        var area=new AABB(origin).inflate(30);
        // Tick the actual fired projectile explicitly, independently of the
        // asynchronous entity-ticking promotion of distant test chunks.
        var holes=level.getEntitiesOfClass(GravityBlackHole.class,area,e->e.getOwner()==player);
        h.assertTrue(holes.size()==1,"Exactly one actual weapon projectile");
        var hole=holes.getFirst();hole.tick();
        h.assertTrue(hole.bloomTicks()==0 && Math.abs(hole.getZ()-wall.getZ())<1,"Swept flight hits bedrock without tunneling");
        for(int tick=0;tick<15 && !hole.isRemoved();tick++)hole.tick();
        h.assertTrue(level.isEmptyBlock(wall),"Black hole swallows bedrock");
        h.assertTrue(hole.isRemoved(),"Short-lived hole expires");
        h.assertTrue(level.getEntitiesOfClass(ItemEntity.class,area).isEmpty(),"No block loot");
        level.getServer().getPlayerList().remove(player);
        for(int cx=-1;cx<=1;cx++)for(int cz=-1;cz<=1;cz++)level.setChunkForced(chunk.x+cx,chunk.z+cz,false);
        h.succeed();
        });
    }
    @GameTest(template="empty")
    public static void swallowBlocksContainersMobsItemsPlayersWithoutDropsAndKeepProtectedCrystals(GameTestHelper h) {
        var level=h.getLevel();var center=h.absolutePos(new BlockPos(4,12,4));Vec3 c=Vec3.atCenterOf(center);var area=new AABB(c,c).inflate(5);
        var chunk=new net.minecraft.world.level.ChunkPos(center);for(int cx=-1;cx<=1;cx++)for(int cz=-1;cz<=1;cz++)level.setChunkForced(chunk.x+cx,chunk.z+cz,true);
        h.runAfterDelay(30,()->{
        var shooter=GameTestPlayers.create(h);shooter.teleportTo(c.x+10,c.y,c.z);shooter.setGameMode(GameType.CREATIVE);
        level.getChunkAt(center);level.setBlockAndUpdate(center,Blocks.CHEST.defaultBlockState());
        ((ChestBlockEntity)level.getBlockEntity(center)).setItem(0,new ItemStack(Items.DIAMOND,64));
        level.setBlockAndUpdate(center.north(),Blocks.BEDROCK.defaultBlockState());
        level.setBlockAndUpdate(center.east(),Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get().defaultBlockState());
        level.setBlockAndUpdate(center.west(),org.ae2ts.ae2ts.block.LuxCrystalBlockRegistration.BLOCK.get().defaultBlockState());
        var cow=EntityType.COW.create(level);cow.moveTo(c.x,c.y+1,c.z);cow.setNoGravity(true);cow.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.DIAMOND));level.addFreshEntity(cow);
        var item=new ItemEntity(level,c.x,c.y+1,c.z,new ItemStack(Items.EMERALD,20));item.setNoGravity(true);level.addFreshEntity(item);
        var victim=GameTestPlayers.create(h);victim.teleportTo(c.x,c.y+1,c.z);victim.setGameMode(GameType.SURVIVAL);victim.getInventory().setItem(0,new ItemStack(Items.NETHERITE_INGOT,8));victim.experienceLevel=30;
        // Entity additions during a server tick become visible to spatial queries on the next tick.
        h.runAfterDelay(2,()->{
        h.assertTrue(level.hasChunkAt(center) && level.mayInteract(shooter,center),"Test location loaded and permits block removal");
        cow.teleportTo(c.x,c.y+1,c.z);item.teleportTo(c.x,c.y+1,c.z);
        GravityConsumption.swallow(level,shooter,c,3);
        h.assertTrue(level.isEmptyBlock(center) && level.isEmptyBlock(center.north()),"Chest and bedrock consumed");
        h.assertTrue(level.getBlockState(center.east()).is(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get()) && level.getBlockState(center.west()).is(org.ae2ts.ae2ts.block.LuxCrystalBlockRegistration.BLOCK.get()),"Both protected crystal blocks survive");
        h.assertTrue(cow.isRemoved() && item.isRemoved(),"Mob and dropped items swallowed: cow="+cow.position()+"/"+cow.isRemoved()+", item="+item.position()+"/"+item.isRemoved()+", queries="+level.getEntitiesOfClass(Entity.class,area,e->true).size());
        h.assertTrue(victim.getHealth()==0 && !victim.isRemoved(),"Player dies through respawn-compatible path, not entity discard");
        h.assertTrue(victim.getInventory().isEmpty(),"Player possessions swallowed when keepInventory is off");
        h.assertTrue(level.getEntitiesOfClass(ItemEntity.class,area).isEmpty() && level.getEntitiesOfClass(ExperienceOrb.class,area).isEmpty(),"No inventory, equipment, mob, item or XP drops");
        level.removeBlock(center.east(),false);level.removeBlock(center.west(),false);level.getServer().getPlayerList().remove(victim);level.getServer().getPlayerList().remove(shooter);for(int cx=-1;cx<=1;cx++)for(int cz=-1;cz<=1;cz++)level.setChunkForced(chunk.x+cx,chunk.z+cz,false);h.succeed();
        });
        });
    }
}
