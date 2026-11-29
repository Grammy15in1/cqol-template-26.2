package grami.qol.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.ConcurrentLinkedQueue;

public class GqolClient implements ClientModInitializer {
    public static KeyMapping openGuiKey;
    public static KeyMapping inspectKey;
    private static final ConcurrentLinkedQueue<Runnable> LATER = new ConcurrentLinkedQueue<>();

    /** Runs something as soon as no screen is open (needed to open screens from commands). */
    public static void later(Runnable r) {
        LATER.add(r);
    }

    public static void openReplaceEditor() {
        Minecraft mc = Minecraft.getInstance();
        mc.gui.setScreen(new ReplaceEditorScreen(mc.gui.screen()));
    }

    public static void openViewModelEditor() {
        Minecraft mc = Minecraft.getInstance();
        mc.gui.setScreen(new ViewModelScreen(mc.gui.screen()));
    }

    public static void openCrosshairEditor() {
        Minecraft mc = Minecraft.getInstance();
        mc.gui.setScreen(new CrosshairScreen(mc.gui.screen()));
    }

    @Override
    public void onInitializeClient() {
        SbConfig.load();

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("gqol", "main"));
        openGuiKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.gqol.open_gui", GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        inspectKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.gqol.inspect", GLFW.GLFW_KEY_I, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            FishingAlert.tick(mc);
            HitFeedback.tick(mc);
            IslandTheme.tick(mc);
            PlaytimeLimit.tick(mc);
            while (inspectKey.consumeClick()) ViewModel.triggerInspectKey();
            ViewModel.setInspectHeld(mc.gui.screen() == null && inspectKey.isDown());
            while (openGuiKey.consumeClick()) {
                later(() -> mc.gui.setScreen(new ClickGui()));
            }
            if (mc.gui.screen() == null) {
                Runnable r = LATER.poll();
                if (r != null) r.run();
            }
        });

        FishingOverlay.register();
        CrosshairRenderer.register();
        HitFeedback.register();
        ContainerScale.register();
        // replace/nick on the tab list and scoreboard every frame (every tick made it flicker)
        HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath("gqol", "data_replacer"),
                (graphics, deltaTracker) -> DataReplacer.tick(Minecraft.getInstance()));

        // incoming chat: read the original text first, then modify it (replace/nick)
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (!overlay) ChatFeatures.onIncoming(message.getString());
            return true;
        });
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> overlay ? message : Replacer.apply(message));

        // item tooltips (only the shown text, the items are not modified)
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> lines.replaceAll(Replacer::apply));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommands.literal("sbx")
                .then(ClientCommands.literal("gui").executes(ctx -> {
                    later(() -> Minecraft.getInstance().gui.setScreen(new ClickGui()));
                    return 1;
                }))
                .then(ClientCommands.literal("fishtest").executes(ctx -> {
                    FishingAlert.test();
                    return 1;
                }))
                .then(ClientCommands.literal("fakeban").executes(ctx -> {
                    later(FakeScreens::openBan);
                    return 1;
                }))
                .then(ClientCommands.literal("fakedc").executes(ctx -> {
                    later(FakeScreens::openDisconnect);
                    return 1;
                }))
                .then(ClientCommands.literal("fakedrop").executes(ctx -> {
                    FakeScreens.fakeDrop();
                    return 1;
                }))
                .then(ClientCommands.literal("limit").executes(ctx -> {
                    long rem = Math.max(0, PlaytimeLimit.remainingMs() / 60000);
                    ctx.getSource().sendFeedback(Component.literal("Playtime left today: " + rem + " min"));
                    return 1;
                }))
                .then(ClientCommands.literal("limittest").executes(ctx -> {
                    later(() -> Minecraft.getInstance().gui.setScreen(new BlackScreen(8)));
                    return 1;
                }))
                .then(ClientCommands.literal("fonts").executes(ctx -> {
                    for (String l : FontSwap.report()) ctx.getSource().sendFeedback(Component.literal(l));
                    return 1;
                }))
                .then(ClientCommands.literal("nearby").executes(ctx -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player == null || mc.level == null) return 0;
                    for (Entity e : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(8))) {
                        if (e.getCustomName() != null) {
                            ctx.getSource().sendFeedback(Component.literal(
                                    e.getClass().getSimpleName() + ": " + e.getCustomName().getString()));
                        }
                    }
                    return 1;
                })));
        });
    }
}
