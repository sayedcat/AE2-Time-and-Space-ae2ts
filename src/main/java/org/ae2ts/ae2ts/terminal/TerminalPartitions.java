package org.ae2ts.ae2ts.terminal;

import com.google.gson.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.fml.loading.FMLPaths;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;

/** Client display preferences only; stable item IDs intentionally include every NBT variant. */
public final class TerminalPartitions {
    public static final String OTHER="unassigned";
    private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private static TerminalPartitions current;
    public static final class Zone {
        public String id=UUID.randomUUID().toString();
        public String name="";
        public boolean collapsed;
        public LinkedHashSet<String> items=new LinkedHashSet<>();
    }
    private static final class Data {
        int version=1;
        ArrayList<Zone> zones=new ArrayList<>();
        LinkedHashSet<String> favorites=new LinkedHashSet<>();
        boolean otherCollapsed;
    }
    private final Path path;
    private Data data=new Data();
    private final Map<String,String> assignment=new HashMap<>();
    private long revision;
    private String error="";
    public static TerminalPartitions get(){if(current==null)current=new TerminalPartitions(FMLPaths.CONFIGDIR.get().resolve("ae2ts-terminal-partitions.json"));return current;}
    public static TerminalPartitions empty(){return new TerminalPartitions(null);}
    public static TerminalPartitions scoped(String identity){
        try{
            String hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(identity.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            var path=FMLPaths.CONFIGDIR.get().resolve("ae2ts-terminal-partitions").resolve(hash+".json");
            return new TerminalPartitions(path);
        }catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    public TerminalPartitions(Path path){this.path=path;read();}
    public List<Zone> zones(){return Collections.unmodifiableList(data.zones);}
    public Set<String> favorites(){return Collections.unmodifiableSet(data.favorites);}
    public String zoneOf(String item){return assignment.getOrDefault(item,OTHER);}
    public long revision(){return revision;}
    public String error(){return error;}
    public Zone find(String id){return data.zones.stream().filter(z->z.id.equals(id)).findFirst().orElse(null);}
    public static String itemId(Item item){return BuiltInRegistries.ITEM.getKey(item).toString();}
    public static ItemStack icon(String id){var key=ResourceLocation.tryParse(id);var item=key==null?Items.AIR:BuiltInRegistries.ITEM.get(key);return item==null?ItemStack.EMPTY:new ItemStack(item);}
    public String create(String name){if(data.zones.size()>=128)return null;var z=new Zone();z.name=clean(name);if(z.name.isEmpty())return null;data.zones.add(z);changed();return z.id;}
    public void rename(String id,String name){var z=find(id);name=clean(name);if(z!=null&&!name.isEmpty()){z.name=name;changed();}}
    public void remove(String id){if(data.zones.removeIf(z->z.id.equals(id)))changed();}
    public void move(String id,int direction){var z=find(id);int at=data.zones.indexOf(z),to=at+Integer.signum(direction);if(at>=0&&to>=0&&to<data.zones.size()){Collections.swap(data.zones,at,to);changed();}}
    public void favorite(ItemStack stack){if(!stack.isEmpty()&&data.favorites.size()<16384&&data.favorites.add(itemId(stack.getItem())))changed();}
    public void unfavorite(String id){if(data.favorites.remove(id))changed();}
    public void assign(String item,String zone){if(!valid(item))return;var target=find(zone);if(target==null&&!OTHER.equals(zone))return;for(var z:data.zones)z.items.remove(item);if(target!=null)target.items.add(item);changed();}
    public boolean collapsed(String id){var z=find(id);return z==null?data.otherCollapsed:z.collapsed;}
    public void toggle(String id){var z=find(id);if(z==null)data.otherCollapsed=!data.otherCollapsed;else z.collapsed=!z.collapsed;changed();}
    public void reset(){data=new Data();changed();}
    private void changed(){index();revision++;save();}
    private void index(){assignment.clear();for(var z:data.zones)for(var item:z.items)assignment.put(item,z.id);}
    private static String clean(String s){if(s==null)return "";s=s.replaceAll("[\\p{Cntrl}]","").strip();return s.substring(0,Math.min(48,s.length()));}
    private static boolean valid(String id){return id!=null&&ResourceLocation.tryParse(id)!=null;}
    private void read(){
        if(path==null||!Files.exists(path))return;
        try {
            if(Files.size(path)>4_194_304)throw new IOException("Preference file exceeds 4 MiB");
            var loaded=JSON.fromJson(Files.readString(path),Data.class);
            if(loaded==null||loaded.zones==null||loaded.favorites==null)throw new IOException("Invalid partition preferences");
            var ids=new HashSet<String>();var items=new HashSet<String>();var sanitized=new ArrayList<Zone>();
            for(var z:loaded.zones){
                if(z==null||z.id==null||z.id.equals(OTHER)||!ids.add(z.id)||z.items==null)continue;
                z.name=clean(z.name);if(z.name.isEmpty())continue;
                z.items.removeIf(i->!valid(i)||!items.add(i));sanitized.add(z);if(sanitized.size()>=128)break;
            }
            loaded.zones=sanitized;loaded.favorites.removeIf(i->!valid(i));data=loaded;index();
        }catch(Exception e){error=e.getMessage();org.slf4j.LoggerFactory.getLogger(TerminalPartitions.class).warn("Cannot read terminal partitions {}; keeping the original file",path,e);}
    }
    private void save(){
        // An unreadable original is never overwritten by incidental clicks.
        if(path==null||!error.isEmpty())return;
        try {
            Files.createDirectories(path.toAbsolutePath().getParent());var temp=path.resolveSibling(path.getFileName()+".tmp");
            Files.writeString(temp,JSON.toJson(data));
            try{Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException e){Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);}
        }catch(IOException e){error=e.getMessage();org.slf4j.LoggerFactory.getLogger(TerminalPartitions.class).warn("Cannot save terminal partitions",e);}
    }
}
