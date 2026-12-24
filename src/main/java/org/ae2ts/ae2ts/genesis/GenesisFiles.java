package org.ae2ts.ae2ts.genesis;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import net.minecraft.nbt.*;

/** Fail closed on malformed paths or interrupted writes. No fallback to an older ledger. */
public final class GenesisFiles {
    public static CompoundTag read(Path path) throws IOException {
        return NbtIo.readCompressed(path,NbtAccounter.create(256L*1024*1024));
    }
    public static void write(Path path,CompoundTag tag) throws IOException {
        Files.createDirectories(path.getParent());
        Path tmp=Files.createTempFile(path.getParent(),"genesis-",".tmp");
        try {
            NbtIo.writeCompressed(tag,tmp);
            try(var channel=FileChannel.open(tmp,StandardOpenOption.WRITE)){channel.force(true);}
            Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } finally {Files.deleteIfExists(tmp);}
    }
    public static Path child(Path parent,String name) throws IOException {
        if(name.isBlank()||name.equals(".")||name.equals("..")||name.contains("/")||name.contains("\\"))throw new IOException("Invalid save name");
        Path result=parent.resolve(name).toAbsolutePath().normalize();
        if(!result.getParent().equals(parent.toAbsolutePath().normalize())||Files.isSymbolicLink(result))throw new IOException("Invalid save path");
        return result;
    }
    private GenesisFiles(){}
}
