package grami.qol.client;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.util.function.Consumer;

/** Native file picker windows (.wav for sounds). */
final class FileDialog {
    private FileDialog() {}

    private static void open(String title, String pattern, String desc, Consumer<String> onPicked) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer filters = stack.mallocPointer(1);
            filters.put(stack.UTF8(pattern)).flip();
            String path = TinyFileDialogs.tinyfd_openFileDialog(title, "", filters, desc, false);
            if (path != null && !path.isBlank()) {
                onPicked.accept(path);
                SbConfig.save();
            }
        } catch (Throwable t) {
            SbConfig.LOGGER.warn("File dialog failed: {}", t.toString());
        }
    }

    static void pick(Consumer<String> onPicked) {
        open("Select a .wav file", "*.wav", "WAV audio (*.wav)", onPicked);
    }
}
