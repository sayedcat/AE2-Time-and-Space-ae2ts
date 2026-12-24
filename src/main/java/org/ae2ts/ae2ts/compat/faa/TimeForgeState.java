package org.ae2ts.ae2ts.compat.faa;

import appeng.api.networking.*;
import appeng.api.config.*;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import appeng.helpers.patternprovider.PatternProviderLogic;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import org.ae2ts.ae2ts.mixin.PatternProviderLogicAccessor;
import java.util.*;

public final class TimeForgeState {
    public final TimeForgeHost host;
    public boolean infiltrated;
    private int tier;
    private IManagedGridNode managed;
    private Logic logic;
    public String status="";
    private long statusExpires;
    private final ArrayList<IPatternDetails> upgradeSteps=new ArrayList<>();
    private final KeyCounter upgradeMaterials=new KeyCounter();
    private int chainTarget;
    private UUID chainOwner;
    private boolean chainReturning;
    private int advertisedTier;
    private long ownerMissingSince=-1;
    public String workIssue(){
        var level=host.getBlockEntity().getLevel();
        if(status.isEmpty()||!installed()||level==null||node()==null||!node().isActive()||task&&chainTarget==0
                ||level.getGameTime()>=statusExpires)return "";
        if(chainTarget>0&&!chainReturning&&(chainOwner==null||owner()!=null))return status;
        var service=(org.ae2ts.ae2ts.mixin.CraftingServiceAccessor)node().getGrid().getCraftingService();
        for(var cpu:service.ae2ts$getCpus()){
            var job=((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)cpu.craftingLogic).ae2ts$getJob();
            if(job==null)continue;
            for(var entry:((org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)job).ae2ts$getTasks().entrySet())
                if(((org.ae2ts.ae2ts.mixin.CraftingTaskProgressAccessor)entry.getValue()).ae2ts$getValue()>0
                        &&logic().getAvailablePatterns().contains(entry.getKey()))return status;
        }
        return "";
    }
    public boolean task;
    public int upgradeTarget;
    public TimeForgeState(TimeForgeHost host){this.host=host;}
    public boolean installed(){return tier>0;}
    public int tier(){return tier;}
    public int capacity(){return tier==2?72:36;}
    public Item providerItem(){return (tier==2?ConjugatePatternProviderRegistration.EXTENDED_ITEM:ConjugatePatternProviderRegistration.ITEM).get();}
    public IGridNode node(){return managed==null?null:managed.getNode();}
    public Logic logic(){
        if(logic==null){
            managed=GridHelper.createManagedNode(host,new IGridNodeListener<TimeForgeHost>(){
                @Override public void onSaveChanges(TimeForgeHost h,IGridNode n){h.saveChanges();}
                @Override public void onStateChanged(TimeForgeHost h,IGridNode n,State state){if(logic!=null)logic.onMainNodeStateChanged();}
            }).setInWorldNode(true).setExposedOnSides(EnumSet.allOf(Direction.class)).setIdlePowerUsage(1).setVisualRepresentation(providerItem());
            logic=new Logic();
        }
        return logic;
    }
    public void install(ItemStack stack,net.minecraft.world.entity.player.Player player){
        tier=stack.is(ConjugatePatternProviderRegistration.EXTENDED_ITEM.get())?2:1;
        logic();managed.setOwningPlayer(player);logic.importSettings(stack.getComponents(),player);
        if(!player.isCreative())stack.shrink(1);
        changed();tick();
    }
    public void changed(){host.saveChanges();var be=host.getBlockEntity();if(be.getLevel()!=null)be.getLevel().sendBlockUpdated(be.getBlockPos(),be.getBlockState(),be.getBlockState(),2);}
    public void tick(){
        var be=host.getBlockEntity();if(be.getLevel()==null||be.getLevel().isClientSide||!installed())return;
        logic();if(!managed.isReady()){managed.create(be.getLevel(),be.getBlockPos());logic.updatePatterns();be.getLevel().invalidateCapabilities(be.getBlockPos());}
        int actualTier=TimeForgeAccess.tier(host);
        if(advertisedTier!=actualTier){advertisedTier=actualTier;appeng.api.networking.crafting.ICraftingProvider.requestUpdate(managed);}
        if(chainTarget>0){tickChain();return;}
        if(task&&!TimeForgeAccess.active(host)){
            if(upgradeTarget>0){
                if(TimeForgeAccess.tier(host)==upgradeTarget){
                    if(node()==null||!node().isActive())return;
                    // Completion acknowledges the upgraded machine; it never inserts a physical forge item.
                    var receipt=ForgeUpgradeKey.of(upgradeTarget);
                    var service=(org.ae2ts.ae2ts.mixin.CraftingServiceAccessor)node().getGrid().getCraftingService();
                    for(var cpu:service.ae2ts$getCpus()){
                        var job=((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)cpu.craftingLogic).ae2ts$getJob();
                        if(job!=null&&((org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)job).ae2ts$getWaitingFor().extract(receipt,1,Actionable.SIMULATE)>0){
                            cpu.craftingLogic.insert(receipt,1,Actionable.MODULATE);break;
                        }
                    }
                    ((PatternProviderLogicAccessor)(Object)logic).ae2ts$returned(new GenericStack(ForgeUpgradeKey.of(upgradeTarget),1));
                }
                upgradeTarget=0;
            }
            var output=TimeForgeAccess.main(host);
            if(!output.isEmpty()){
                var left=output.copy();var inv=logic.getReturnInv();
                for(int i=0;i<inv.size()&&!left.isEmpty();i++)left.shrink((int)inv.insert(i,AEItemKey.of(left),left.getCount(),Actionable.MODULATE));
                if(left.getCount()!=output.getCount())TimeForgeAccess.main(host,left);
                if(!left.isEmpty())return;
            }
            task=false;changed();
        }
        if(!status.isEmpty()&&be.getLevel().getGameTime()>=statusExpires){status="";changed();}
    }
    public void destroy(){if(managed!=null)managed.destroy();}
    public void drops(){
        var be=host.getBlockEntity();if(be.getLevel()==null||be.getLevel().isClientSide||!installed())return;
        var drops=new ArrayList<ItemStack>();drops.add(providerItem().getDefaultInstance());logic().addDrops(drops);
        for(var e:upgradeMaterials)if(e.getLongValue()>0){
            if(e.getKey() instanceof AEItemKey item){long n=e.getLongValue();while(n>0){int count=(int)Math.min(n,item.getItem().getDefaultMaxStackSize());drops.add(item.toStack(count));n-=count;}}
            else drops.add(GenericStack.wrapInItemStack(new GenericStack(e.getKey(),e.getLongValue())));
        }
        upgradeMaterials.clear();upgradeSteps.clear();chainTarget=0;
        logic.clearContent();tier=0;appeng.util.Platform.spawnDrops(be.getLevel(),be.getBlockPos(),drops);destroy();
    }
    public void write(CompoundTag tag,HolderLookup.Provider registries){
        var data=new CompoundTag();data.putBoolean("Infiltrated",infiltrated);data.putInt("Tier",tier);data.putString("Status",status);data.putBoolean("Task",task);data.putInt("UpgradeTarget",upgradeTarget);
        if(installed()){logic().writeToNBT(data,registries);var n=new CompoundTag();managed.saveToNBT(n);data.put("Node",n);}
        data.putInt("ChainTarget",chainTarget);data.putBoolean("ChainReturning",chainReturning);
        if(chainOwner!=null)data.putUUID("ChainOwner",chainOwner);
        var steps=new ListTag();for(var step:upgradeSteps)steps.add(step.getDefinition().toTag(registries));data.put("ChainSteps",steps);
        var materials=new ListTag();for(var e:upgradeMaterials)if(e.getLongValue()>0)materials.add(GenericStack.writeTag(registries,new GenericStack(e.getKey(),e.getLongValue())));data.put("ChainMaterials",materials);
        tag.put("Ae2tsTimeForge",data);
    }
    public void read(CompoundTag tag,HolderLookup.Provider registries){
        var data=tag.getCompound("Ae2tsTimeForge");infiltrated=data.getBoolean("Infiltrated");tier=Math.clamp(data.getInt("Tier"),0,2);status=data.getString("Status");task=data.getBoolean("Task");upgradeTarget=Math.clamp(data.getInt("UpgradeTarget"),0,5);
        var level=host.getBlockEntity().getLevel();
        if(installed()&&(level==null||!level.isClientSide)){logic().readFromNBT(data,registries);managed.loadFromNBT(data.getCompound("Node"));}
        chainTarget=Math.clamp(data.getInt("ChainTarget"),0,5);chainReturning=data.getBoolean("ChainReturning");chainOwner=data.hasUUID("ChainOwner")?data.getUUID("ChainOwner"):null;ownerMissingSince=-1;
        upgradeSteps.clear();for(var entry:data.getList("ChainSteps",Tag.TAG_COMPOUND)){
            var definition=AEItemKey.fromTag(registries,(CompoundTag)entry);
            // BlockEntity.loadStatic reads NBT before attaching a level; processing patterns need no world recipes.
            var step=definition==null?null:level==null?new appeng.crafting.pattern.AEProcessingPattern(definition):appeng.api.crafting.PatternDetailsHelper.decodePattern(definition,level);if(step!=null)upgradeSteps.add(step);
        }
        upgradeMaterials.clear();for(var entry:data.getList("ChainMaterials",Tag.TAG_COMPOUND)){var stack=GenericStack.readTag(registries,(CompoundTag)entry);if(stack!=null)upgradeMaterials.add(stack.what(),stack.amount());}
    }
    private appeng.me.cluster.implementations.CraftingCPUCluster owner(){
        if(chainOwner==null||node()==null||!node().isActive())return null;
        var service=(org.ae2ts.ae2ts.mixin.CraftingServiceAccessor)node().getGrid().getCraftingService();
        for(var cpu:service.ae2ts$getCpus()){
            var job=((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)cpu.craftingLogic).ae2ts$getJob();
            if(job!=null){var link=((org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)job).ae2ts$getLink();if(chainOwner.equals(link.getCraftingID())&&!link.isCanceled())return cpu;}
        }return null;
    }
    private boolean startStep(){
        if(upgradeSteps.isEmpty())return false;
        var step=upgradeSteps.getFirst();var inputs=ForgeUpgradeChain.take(step,upgradeMaterials);
        if(inputs==null){status="recipe";return false;}
        var plan=TimeForgeAccess.plan(host,step,inputs);status=plan.status();statusExpires=host.getBlockEntity().getLevel().getGameTime()+40;
        if(!plan.ready())return false;
        var cost=ForgeUpgradeChain.total(inputs);
        if(!TimeForgeAccess.dispatch(host,plan,inputs))return false;
        for(var e:cost)upgradeMaterials.remove(e.getKey(),e.getLongValue());upgradeMaterials.removeZeros();upgradeSteps.removeFirst();changed();return true;
    }
    private void tickChain(){
        // An offline source pauses; the native in-flight ritual is never forcibly cancelled.
        if(node()==null||!node().isActive())return;
        if(chainOwner!=null&&owner()==null){
            long now=host.getBlockEntity().getLevel().getGameTime();
            // Give restored AE CPUs time to register after a chunk/world load.
            if(ownerMissingSince<0)ownerMissingSince=now;
            if(now-ownerMissingSince>=40)chainReturning=true;
        }else ownerMissingSince=-1;
        if(TimeForgeAccess.active(host))return;
        if(task){
            if(TimeForgeAccess.tier(host)!=upgradeTarget)chainReturning=true;
            task=false;upgradeTarget=0;changed();
        }
        if(!chainReturning&&chainOwner!=null&&owner()==null)return;
        if(!chainReturning&&TimeForgeAccess.tier(host)<chainTarget){
            if(upgradeSteps.isEmpty()){status="recipe";chainReturning=true;changed();return;}
            startStep();return;
        }
        if(!chainReturning){
            var receipt=ForgeUpgradeKey.of(chainTarget);var cpu=owner();
            if(cpu!=null)cpu.craftingLogic.insert(receipt,1,Actionable.MODULATE);
            ((PatternProviderLogicAccessor)(Object)logic).ae2ts$returned(new GenericStack(receipt,1));
        }
        for(var e:upgradeMaterials){long left=e.getLongValue();var inv=logic.getReturnInv();for(int i=0;i<inv.size()&&left>0;i++)left-=inv.insert(i,e.getKey(),left,Actionable.MODULATE);e.setValue(left);}
        upgradeMaterials.removeZeros();
        if(!upgradeMaterials.isEmpty()){chainReturning=true;changed();return;}
        chainTarget=0;chainOwner=null;chainReturning=false;ownerMissingSince=-1;upgradeSteps.clear();status="";changed();
    }
    public final class Logic extends PatternProviderLogic {
        private List<IPatternDetails> cachedRaw,cachedAdvertised;
        private int cachedTier;
        Logic(){super(managed,host,capacity());}
        @Override public void updatePatterns(){cachedRaw=null;cachedAdvertised=null;super.updatePatterns();}
        @Override public List<IPatternDetails> getAvailablePatterns(){
            var raw=super.getAvailablePatterns();var be=host.getBlockEntity();
            if(be.getLevel()==null||be.getLevel().isClientSide)return raw;
            int current=TimeForgeAccess.tier(host);
            if(cachedAdvertised!=null&&cachedTier==current&&raw.equals(cachedRaw))return cachedAdvertised;
            var result=new ArrayList<IPatternDetails>();
            for(var pattern:raw){
                if(pattern.getPrimaryOutput().what() instanceof ForgeUpgradeKey key){
                    var route=ForgeUpgradeChain.route(be.getLevel(),current,key.tier(),raw);
                    // Keep the original entry when no complete chain exists, so a real order can report tier failure.
                    result.add(route==null?pattern:route.advertised());
                }else result.add(pattern);
            }cachedTier=current;cachedRaw=List.copyOf(raw);cachedAdvertised=List.copyOf(result);return cachedAdvertised;
        }
        @Override public boolean pushPattern(IPatternDetails pattern,KeyCounter[] inputs){
            if(!installed()||!managed.isActive()||!getAvailablePatterns().contains(pattern)||getCraftingLockedReason()!=LockCraftingMode.NONE||isBusy())return false;
            if(pattern.getPrimaryOutput().what() instanceof ForgeUpgradeKey key){
                var route=ForgeUpgradeChain.route(host.getBlockEntity().getLevel(),TimeForgeAccess.tier(host),key.tier(),super.getAvailablePatterns());
                if(route!=null&&route.steps().size()>1&&route.advertised().equals(pattern)){
                    var supplied=ForgeUpgradeChain.total(inputs);var required=ForgeUpgradeChain.total(org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern));
                    if(supplied.size()!=required.size())return false;for(var e:required)if(supplied.get(e.getKey())!=e.getLongValue())return false;
                    upgradeSteps.clear();upgradeSteps.addAll(route.steps());upgradeMaterials.clear();upgradeMaterials.addAll(supplied);chainTarget=key.tier();chainReturning=false;chainOwner=ForgeUpgradeChain.dispatchOwner();
                    if(!startStep()){chainTarget=0;chainOwner=null;upgradeSteps.clear();upgradeMaterials.clear();return false;}
                    for(var c:inputs)c.clear();((PatternProviderLogicAccessor)(Object)this).ae2ts$onPushPatternSuccess(pattern);changed();return true;
                }
            }
            var plan=TimeForgeAccess.plan(host,pattern,inputs);status=plan.status();
            statusExpires=host.getBlockEntity().getLevel().getGameTime()+40;
            if(!plan.ready()||!TimeForgeAccess.dispatch(host,plan,inputs))return false;
            ((PatternProviderLogicAccessor)(Object)this).ae2ts$onPushPatternSuccess(pattern);return true;
        }
        @Override public boolean isBusy(){return installed()&&(chainTarget>0||task||TimeForgeAccess.active(host));}
    }
}
