package org.ae2ts.ae2ts.crafting.amount;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.win32.StdCallLibrary;
import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.awt.datatransfer.*;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFWNativeWin32;

/** File drop for chat clients and plain UTF-8 log content for text editors. */
final class PlannerClipboard {
    private PlannerClipboard() {}

    static String copy(Minecraft mc, Path path, String text) {
        try {
            if (Util.getPlatform() == Util.OS.WINDOWS) {
                // Minecraft normally runs with headless AWT, so use its existing GLFW window.
                var window = GLFWNativeWin32.glfwGetWin32Window(mc.getWindow().getWindow());
                if (window != 0 && Windows.copy(window, path, text)) return "copied";
            } else if (!GraphicsEnvironment.isHeadless()) {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new FilesAndText(path, text), null);
                return "copied";
            }
        } catch (RuntimeException | LinkageError | java.awt.AWTError unavailable) {
            org.slf4j.LoggerFactory.getLogger(PlannerClipboard.class).debug("File clipboard unavailable", unavailable);
        }
        try {
            mc.keyboardHandler.setClipboard(text);
            if (text.equals(mc.keyboardHandler.getClipboard())) return "text";
        } catch (RuntimeException | LinkageError ignored) {}
        return "saved";
    }

    private record FilesAndText(Path path, String text) implements Transferable {
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[]{DataFlavor.javaFileListFlavor, DataFlavor.stringFlavor};
        }
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return DataFlavor.javaFileListFlavor.equals(flavor) || DataFlavor.stringFlavor.equals(flavor);
        }
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException, IOException {
            if (DataFlavor.javaFileListFlavor.equals(flavor)) return List.of(path.toFile());
            if (DataFlavor.stringFlavor.equals(flavor)) return text;
            throw new UnsupportedFlavorException(flavor);
        }
    }

    static byte[] fileDrop(Path path) {
        // Win32 DROPFILES followed by a double-NUL terminated UTF-16 path list.
        byte[] name = path.toAbsolutePath().toString().getBytes(StandardCharsets.UTF_16LE);
        return ByteBuffer.allocate(20 + name.length + 4).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(20).putInt(0).putInt(0).putInt(0).putInt(1).put(name).array();
    }

    private static final class Windows {
        private interface Clipboard extends StdCallLibrary {
            boolean OpenClipboard(Pointer hwnd);
            boolean EmptyClipboard();
            Pointer SetClipboardData(int format, Pointer handle);
            boolean CloseClipboard();
        }
        private interface Heap extends StdCallLibrary {
            Pointer GlobalAlloc(int flags, com.sun.jna.platform.win32.BaseTSD.SIZE_T bytes);
            Pointer GlobalLock(Pointer handle);
            boolean GlobalUnlock(Pointer handle);
            Pointer GlobalFree(Pointer handle);
        }
        private static final Clipboard USER = Native.load("user32", Clipboard.class);
        private static final Heap HEAP = Native.load("kernel32", Heap.class);
        private static final int CF_HDROP = 15, CF_UNICODETEXT = 13, GMEM_MOVEABLE = 2;

        static boolean copy(long window, Path path, String text) {
            if (!USER.OpenClipboard(new Pointer(window))) return false;
            try {
                if (!USER.EmptyClipboard() || !put(CF_HDROP, fileDrop(path))) return false;
                put(CF_UNICODETEXT, (text.replace("\n", "\r\n") + '\0').getBytes(StandardCharsets.UTF_16LE));
                return true;
            } finally { USER.CloseClipboard(); }
        }
        private static boolean put(int format, byte[] data) {
            var handle = HEAP.GlobalAlloc(GMEM_MOVEABLE, new com.sun.jna.platform.win32.BaseTSD.SIZE_T(data.length));
            if (handle == null) return false;
            boolean transferred = false;
            try {
                var ptr = HEAP.GlobalLock(handle);
                if (ptr == null) return false;
                try { ptr.write(0, data, 0, data.length); }
                finally { HEAP.GlobalUnlock(handle); }
                transferred = USER.SetClipboardData(format, handle) != null;
                return transferred;
            } finally {
                // Win32 owns every handle successfully passed to SetClipboardData.
                if (!transferred) HEAP.GlobalFree(handle);
            }
        }
    }
}
