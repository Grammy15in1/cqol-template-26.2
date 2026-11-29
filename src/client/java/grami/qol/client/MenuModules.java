package grami.qol.client;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Declares every module and setting shown in the menu. */
final class MenuModules {
    private MenuModules() {}

    private static Setting wav(String label, java.util.function.Supplier<String> get, Consumer<String> set) {
        return Setting.action(label, () -> FileDialog.pick(set));
    }

    static Map<String, List<MenuModule>> build() {
        Map<String, List<MenuModule>> panels = new LinkedHashMap<>();

        // VISUAL
        List<MenuModule> visual = new ArrayList<>();
        List<Setting> fishColor = new ArrayList<>();
        Setting.addColor(fishColor, "Color", () -> SbConfig.INSTANCE.fishingColor, v -> SbConfig.INSTANCE.fishingColor = v);
        visual.add(new MenuModule("FishingAlert")
                .toggle(() -> SbConfig.INSTANCE.fishingEnabled, v -> SbConfig.INSTANCE.fishingEnabled = v)
                .addAll(fishColor)
                .add(Setting.cycle("Style", FishingOverlay.STYLES, () -> SbConfig.INSTANCE.fishingStyle, v -> SbConfig.INSTANCE.fishingStyle = v))
                .add(Setting.slider("Opacity", 0, 100, () -> SbConfig.INSTANCE.fishingOpacity, v -> SbConfig.INSTANCE.fishingOpacity = v))
                .add(Setting.toggle("Play sound", () -> SbConfig.INSTANCE.fishingSoundEnabled, v -> SbConfig.INSTANCE.fishingSoundEnabled = v))
                .add(Setting.cycle("Sound", SoundPresets.forAlert(), () -> SbConfig.INSTANCE.fishingSoundPreset, v -> SbConfig.INSTANCE.fishingSoundPreset = v))
                .add(Setting.text("Custom .wav", () -> SbConfig.INSTANCE.fishingSoundPath, v -> SbConfig.INSTANCE.fishingSoundPath = v))
                .add(wav("Browse .wav", () -> SbConfig.INSTANCE.fishingSoundPath, path -> SbConfig.INSTANCE.fishingSoundPath = path))
                .add(Setting.slider("Volume %", 0, 1000, () -> SbConfig.INSTANCE.fishingSoundVolume, v -> SbConfig.INSTANCE.fishingSoundVolume = v))
                .add(Setting.action("Test", FishingAlert::test)));

        visual.add(new MenuModule("Crosshair")
                .toggle(() -> SbConfig.INSTANCE.crosshairEnabled, v -> SbConfig.INSTANCE.crosshairEnabled = v)
                .add(Setting.action("Open editor", GqolClient::openCrosshairEditor)));

        List<Setting> hitColor = new ArrayList<>();
        Setting.addColor(hitColor, "Hit color", () -> SbConfig.INSTANCE.hitMarkerColor, v -> SbConfig.INSTANCE.hitMarkerColor = v);
        visual.add(new MenuModule("HitFeedback")
                .toggle(() -> SbConfig.INSTANCE.hitEnabled, v -> SbConfig.INSTANCE.hitEnabled = v)
                .add(Setting.toggle("Melee swings", () -> SbConfig.INSTANCE.hitMelee, v -> SbConfig.INSTANCE.hitMelee = v))
                .add(Setting.toggle("Damage numbers", () -> SbConfig.INSTANCE.hitUseTags, v -> SbConfig.INSTANCE.hitUseTags = v))
                .add(Setting.toggle("Hitmarker", () -> SbConfig.INSTANCE.hitMarkerEnabled, v -> SbConfig.INSTANCE.hitMarkerEnabled = v))
                .add(Setting.toggle("Kill marker", () -> SbConfig.INSTANCE.killMarkerEnabled, v -> SbConfig.INSTANCE.killMarkerEnabled = v))
                .add(Setting.toggle("Sounds", () -> SbConfig.INSTANCE.hitSoundEnabled, v -> SbConfig.INSTANCE.hitSoundEnabled = v))
                .add(Setting.cycle("Hit sound", SoundPresets.forHits(), () -> SbConfig.INSTANCE.hitSoundPreset, v -> SbConfig.INSTANCE.hitSoundPreset = v))
                .add(Setting.cycle("Kill sound", SoundPresets.forHits(), () -> SbConfig.INSTANCE.killSoundPreset, v -> SbConfig.INSTANCE.killSoundPreset = v))
                .add(Setting.text("Hit .wav", () -> SbConfig.INSTANCE.hitSoundPath, v -> SbConfig.INSTANCE.hitSoundPath = v))
                .add(wav("Browse hit", () -> SbConfig.INSTANCE.hitSoundPath, path -> SbConfig.INSTANCE.hitSoundPath = path))
                .add(Setting.text("Kill .wav", () -> SbConfig.INSTANCE.killSoundPath, v -> SbConfig.INSTANCE.killSoundPath = v))
                .add(wav("Browse kill", () -> SbConfig.INSTANCE.killSoundPath, path -> SbConfig.INSTANCE.killSoundPath = path))
                .add(Setting.slider("Volume %", 0, 1000, () -> SbConfig.INSTANCE.hitVolume, v -> SbConfig.INSTANCE.hitVolume = v))
                .add(Setting.slider("Marker size", 3, 14, () -> SbConfig.INSTANCE.hitMarkerSize, v -> SbConfig.INSTANCE.hitMarkerSize = v))
                .addAll(hitColor)
                .add(Setting.color("Crit color", () -> SbConfig.INSTANCE.hitCritColor, v -> SbConfig.INSTANCE.hitCritColor = v))
                .add(Setting.toggle("Kill streak", () -> SbConfig.INSTANCE.killStreak, v -> SbConfig.INSTANCE.killStreak = v))
                .add(Setting.action("Test", HitFeedback::test)));

        // stile HUD
        List<Setting> hudAccentSettings = new ArrayList<>();
        Setting.addColor(hudAccentSettings, "Accent", () -> SbConfig.INSTANCE.hudAccent, v -> SbConfig.INSTANCE.hudAccent = v);
        visual.add(new MenuModule("ScoreboardStyle")
                .add(Setting.cycle("Preset", HudStyle.PRESETS, () -> SbConfig.INSTANCE.sbPreset, v -> SbConfig.INSTANCE.sbPreset = v))
                .add(Setting.slider("Opacity", 0, 100, () -> SbConfig.INSTANCE.sbOpacity, v -> SbConfig.INSTANCE.sbOpacity = v)));
        visual.add(new MenuModule("TabListStyle")
                .add(Setting.cycle("Preset", HudStyle.PRESETS, () -> SbConfig.INSTANCE.tabPreset, v -> SbConfig.INSTANCE.tabPreset = v))
                .add(Setting.slider("Opacity", 0, 100, () -> SbConfig.INSTANCE.tabOpacity, v -> SbConfig.INSTANCE.tabOpacity = v)));
        visual.add(new MenuModule("HotbarStyle")
                .add(Setting.cycle("Preset", HudStyle.PRESETS, () -> SbConfig.INSTANCE.hotbarPreset, v -> SbConfig.INSTANCE.hotbarPreset = v))
                .add(Setting.slider("Opacity", 0, 100, () -> SbConfig.INSTANCE.hotbarOpacity, v -> SbConfig.INSTANCE.hotbarOpacity = v))
                .add(Setting.toggle("Slot numbers", () -> SbConfig.INSTANCE.hotbarNumbers, v -> SbConfig.INSTANCE.hotbarNumbers = v))
                .add(Setting.toggle("Slide selection", () -> SbConfig.INSTANCE.hotbarSlide, v -> SbConfig.INSTANCE.hotbarSlide = v)));
        visual.add(new MenuModule("IslandTheme")
                .add(Setting.cycle("Preview island", IslandTheme.previewOptions(), () -> SbConfig.INSTANCE.islandPreview, v -> SbConfig.INSTANCE.islandPreview = v))
                .add(Setting.action("Show detected area", () -> {
                    var mc = net.minecraft.client.Minecraft.getInstance();
                    if (mc.player != null) mc.player.sendSystemMessage(Component.literal("[CQOL] Area: " + IslandTheme.areaName() + " -> " + IslandTheme.pal().name()));
                })));
        visual.add(new MenuModule("HudAccent").addAll(hudAccentSettings));

        // nametag
        List<Setting> ntColor = new ArrayList<>();
        Setting.addColor(ntColor, "Color", () -> SbConfig.INSTANCE.ntColor, v -> SbConfig.INSTANCE.ntColor = v);
        List<Setting> ntAccent = new ArrayList<>();
        Setting.addColor(ntAccent, "Accent", () -> SbConfig.INSTANCE.ntAccentColor, v -> SbConfig.INSTANCE.ntAccentColor = v);
        visual.add(new MenuModule("NameTagStyle")
                .toggle(() -> SbConfig.INSTANCE.ntEnabled, v -> SbConfig.INSTANCE.ntEnabled = v)
                .add(Setting.cycle("Shape", NameTagStyle.SHAPES, () -> SbConfig.INSTANCE.ntShape, v -> SbConfig.INSTANCE.ntShape = v))
                .addAll(ntColor)
                .add(Setting.slider("Opacity", 0, 100, () -> SbConfig.INSTANCE.ntOpacity, v -> SbConfig.INSTANCE.ntOpacity = v))
                .add(Setting.slider("Padding X", 0, 8, () -> SbConfig.INSTANCE.ntPadX, v -> SbConfig.INSTANCE.ntPadX = v))
                .add(Setting.slider("Padding Y", 0, 6, () -> SbConfig.INSTANCE.ntPadY, v -> SbConfig.INSTANCE.ntPadY = v))
                .add(Setting.slider("Corner radius", 1, 6, () -> SbConfig.INSTANCE.ntRadius, v -> SbConfig.INSTANCE.ntRadius = v))
                .add(Setting.toggle("Accent line", () -> SbConfig.INSTANCE.ntAccent, v -> SbConfig.INSTANCE.ntAccent = v))
                .addAll(ntAccent));

        panels.put("VISUAL", visual);

        // VIEW
        List<MenuModule> view = new ArrayList<>();
        view.add(new MenuModule("ViewModel")
                .toggle(() -> SbConfig.INSTANCE.vmEnabled, v -> SbConfig.INSTANCE.vmEnabled = v)
                .add(Setting.action("Open live editor", GqolClient::openViewModelEditor))
                .add(Setting.slider("Pos X", -150, 150, () -> SbConfig.INSTANCE.vmX, v -> SbConfig.INSTANCE.vmX = v))
                .add(Setting.slider("Pos Y", -150, 150, () -> SbConfig.INSTANCE.vmY, v -> SbConfig.INSTANCE.vmY = v))
                .add(Setting.slider("Pos Z", -150, 150, () -> SbConfig.INSTANCE.vmZ, v -> SbConfig.INSTANCE.vmZ = v))
                .add(Setting.slider("Rot X", -180, 180, () -> SbConfig.INSTANCE.vmRotX, v -> SbConfig.INSTANCE.vmRotX = v))
                .add(Setting.slider("Rot Y", -180, 180, () -> SbConfig.INSTANCE.vmRotY, v -> SbConfig.INSTANCE.vmRotY = v))
                .add(Setting.slider("Rot Z", -180, 180, () -> SbConfig.INSTANCE.vmRotZ, v -> SbConfig.INSTANCE.vmRotZ = v))
                .add(Setting.slider("Scale X %", 10, 300, () -> SbConfig.INSTANCE.vmScaleX, v -> SbConfig.INSTANCE.vmScaleX = v))
                .add(Setting.slider("Scale Y %", 10, 300, () -> SbConfig.INSTANCE.vmScaleY, v -> SbConfig.INSTANCE.vmScaleY = v))
                .add(Setting.slider("Scale Z %", 10, 300, () -> SbConfig.INSTANCE.vmScaleZ, v -> SbConfig.INSTANCE.vmScaleZ = v))
                .add(Setting.toggle("Apply to hand", () -> SbConfig.INSTANCE.vmAffectHand, v -> SbConfig.INSTANCE.vmAffectHand = v))
                .add(Setting.toggle("Apply to offhand", () -> SbConfig.INSTANCE.vmAffectOffhand, v -> SbConfig.INSTANCE.vmAffectOffhand = v))
                .add(Setting.cycle("Equip style", ViewModel.EQUIP_STYLES, () -> SbConfig.INSTANCE.vmEquipStyle, v -> SbConfig.INSTANCE.vmEquipStyle = v))
                .add(Setting.slider("Equip anim %", 0, 200, () -> SbConfig.INSTANCE.vmEquip, v -> SbConfig.INSTANCE.vmEquip = v))
                .add(Setting.cycle("Swing style", ViewModel.SWING_STYLES, () -> SbConfig.INSTANCE.vmSwingStyle, v -> SbConfig.INSTANCE.vmSwingStyle = v))
                .add(Setting.slider("Swing ms (0=vanilla)", 0, 1000, () -> SbConfig.INSTANCE.vmSwingMs, v -> SbConfig.INSTANCE.vmSwingMs = v))
                .add(Setting.toggle("Ignore haste", () -> SbConfig.INSTANCE.vmIgnoreHaste, v -> SbConfig.INSTANCE.vmIgnoreHaste = v))
                .add(Setting.cycle("Swing mode", new String[]{"Restart", "Queue", "Ignore"},
                        () -> SbConfig.INSTANCE.vmSwingMode, v -> SbConfig.INSTANCE.vmSwingMode = v))
                .add(Setting.slider("Swing move %", 0, 300, () -> SbConfig.INSTANCE.vmSwingMove, v -> SbConfig.INSTANCE.vmSwingMove = v))
                .add(Setting.slider("Swing rot %", 0, 300, () -> SbConfig.INSTANCE.vmSwingRot, v -> SbConfig.INSTANCE.vmSwingRot = v))
                .add(Setting.toggle("Sword block", () -> SbConfig.INSTANCE.vmBlock, v -> SbConfig.INSTANCE.vmBlock = v))
                .add(Setting.toggle("Block-hit", () -> SbConfig.INSTANCE.vmBlockHit, v -> SbConfig.INSTANCE.vmBlockHit = v))
                .add(Setting.cycle("Inspect style", new String[]{"Flip", "Spin", "Roll", "Showcase", "Twirl", "Karambit", "Random"},
                        () -> SbConfig.INSTANCE.vmInspectStyle, v -> SbConfig.INSTANCE.vmInspectStyle = v))
                .add(Setting.slider("Inspect ms", 600, 5000, () -> SbConfig.INSTANCE.vmInspectMs, v -> SbConfig.INSTANCE.vmInspectMs = v))
                .add(Setting.action("Inspect now", ViewModel::triggerInspect))
                .add(Setting.action("Reset all (vanilla)", ViewModel::reset)));
        view.add(new MenuModule("AspectRatio")
                .toggle(() -> SbConfig.INSTANCE.aspectEnabled, v -> SbConfig.INSTANCE.aspectEnabled = v)
                .add(Setting.slider("Width", 1, 32, () -> SbConfig.INSTANCE.aspectNum, v -> SbConfig.INSTANCE.aspectNum = v))
                .add(Setting.slider("Height", 1, 32, () -> SbConfig.INSTANCE.aspectDen, v -> SbConfig.INSTANCE.aspectDen = v))
                .add(Setting.action("Preset 4:3", () -> { SbConfig.INSTANCE.aspectNum = 4; SbConfig.INSTANCE.aspectDen = 3; SbConfig.INSTANCE.aspectEnabled = true; }))
                .add(Setting.action("Preset 5:4", () -> { SbConfig.INSTANCE.aspectNum = 5; SbConfig.INSTANCE.aspectDen = 4; SbConfig.INSTANCE.aspectEnabled = true; }))
                .add(Setting.action("Preset 3:2", () -> { SbConfig.INSTANCE.aspectNum = 3; SbConfig.INSTANCE.aspectDen = 2; SbConfig.INSTANCE.aspectEnabled = true; })));
        panels.put("VIEW", view);

        // FUN
        List<MenuModule> fun = new ArrayList<>();
        fun.add(new MenuModule("FakeBan")
                .toggle(() -> SbConfig.INSTANCE.fakeBanOnDeath, v -> SbConfig.INSTANCE.fakeBanOnDeath = v)
                .add(Setting.slider("Ban hours", 1, 2000, () -> SbConfig.INSTANCE.fakeBanHours, v -> SbConfig.INSTANCE.fakeBanHours = v))
                .add(Setting.slider("Auto close s", 0, 30, () -> SbConfig.INSTANCE.fakeBanAutoCloseSeconds, v -> SbConfig.INSTANCE.fakeBanAutoCloseSeconds = v))
                .add(Setting.text("Reason", () -> SbConfig.INSTANCE.fakeBanReason, v -> SbConfig.INSTANCE.fakeBanReason = v))
                .add(Setting.action("Preview", FakeScreens::openBan)));
        fun.add(new MenuModule("FakeDisconnect")
                .add(Setting.action("Preview", FakeScreens::openDisconnect)));
        fun.add(new MenuModule("FakeDrop")
                .add(Setting.text("Template", () -> SbConfig.INSTANCE.fakeDropTemplate, v -> SbConfig.INSTANCE.fakeDropTemplate = v))
                .add(Setting.text("Item", () -> SbConfig.INSTANCE.fakeDropItem, v -> SbConfig.INSTANCE.fakeDropItem = v))
                .add(Setting.slider("Magic Find", 0, 500, () -> SbConfig.INSTANCE.fakeDropMagicFind, v -> SbConfig.INSTANCE.fakeDropMagicFind = v))
                .add(Setting.action("Trigger", () -> GqolClient.later(FakeScreens::fakeDrop))));
        fun.add(new MenuModule("OwnNick")
                .toggle(() -> SbConfig.INSTANCE.ownNickEnabled, v -> SbConfig.INSTANCE.ownNickEnabled = v)
                .add(Setting.text("Nick", () -> SbConfig.INSTANCE.ownNick, v -> SbConfig.INSTANCE.ownNick = v)));
        fun.add(new MenuModule("LobbyNicks")
                .toggle(() -> SbConfig.INSTANCE.lobbyNickEnabled, v -> SbConfig.INSTANCE.lobbyNickEnabled = v)
                .add(Setting.text("Base name", () -> SbConfig.INSTANCE.lobbyNickBase, v -> SbConfig.INSTANCE.lobbyNickBase = v))
                .add(Setting.action("Reroll", Replacer::reroll)));
        panels.put("FUN", fun);

        // CHAT
        List<MenuModule> chat = new ArrayList<>();
        chat.add(new MenuModule("ReplaceWords")
                .toggle(() -> SbConfig.INSTANCE.replaceEnabled, v -> SbConfig.INSTANCE.replaceEnabled = v)
                .add(Setting.toggle("Tab + scoreboard", () -> SbConfig.INSTANCE.replaceTabScoreboard, v -> SbConfig.INSTANCE.replaceTabScoreboard = v))
                .add(Setting.action("Edit rules", GqolClient::openReplaceEditor)));
        panels.put("CHAT", chat);

        // HEALTH
        List<MenuModule> health = new ArrayList<>();
        health.add(new MenuModule("PlaytimeLimit")
                .toggle(() -> SbConfig.INSTANCE.limitEnabled, v -> SbConfig.INSTANCE.limitEnabled = v)
                .add(Setting.slider("Minutes/day", 5, 720, () -> SbConfig.INSTANCE.limitMinutes, v -> SbConfig.INSTANCE.limitMinutes = v))
                .add(Setting.toggle("Auto disconnect", () -> SbConfig.INSTANCE.limitAutoDisconnect, v -> SbConfig.INSTANCE.limitAutoDisconnect = v))
                .add(Setting.slider("Grace s", 5, 60, () -> SbConfig.INSTANCE.limitGraceSeconds, v -> SbConfig.INSTANCE.limitGraceSeconds = v))
                .add(Setting.toggle("Hypixel only", () -> SbConfig.INSTANCE.limitOnlyHypixel, v -> SbConfig.INSTANCE.limitOnlyHypixel = v))
                .add(Setting.action("Reset today", PlaytimeLimit::resetToday)));
        panels.put("HEALTH", health);

        // CLIENT
        List<MenuModule> client = new ArrayList<>();
        client.add(new MenuModule("Menu")
                .add(Setting.cycle("Theme", new String[]{"Aqua Aero", "Demo Disc", "BIOS"}, () -> SbConfig.INSTANCE.menuTheme, v -> SbConfig.INSTANCE.menuTheme = v))
                .add(Setting.cycle("Menu font", FontSwap.options(), () -> SbConfig.INSTANCE.menuFont, v -> SbConfig.INSTANCE.menuFont = v))
                .add(Setting.cycle("Effects quality", new String[]{"Low", "Medium", "High"}, () -> SbConfig.INSTANCE.menuQuality, v -> SbConfig.INSTANCE.menuQuality = v))
                .add(Setting.toggle("Sounds", () -> SbConfig.INSTANCE.uiSounds, v -> SbConfig.INSTANCE.uiSounds = v))
                .add(Setting.toggle("Animations", () -> SbConfig.INSTANCE.uiAnimations, v -> SbConfig.INSTANCE.uiAnimations = v))
                .add(Setting.toggle("Floating bubbles", () -> SbConfig.INSTANCE.uiParticles, v -> SbConfig.INSTANCE.uiParticles = v))
                );
        client.add(new MenuModule("Font")
                .add(Setting.cycle("Font", FontSwap.options(), () -> SbConfig.INSTANCE.fontName, v -> SbConfig.INSTANCE.fontName = v)));
        client.add(new MenuModule("GuiScale")
                .add(Setting.slider("Containers (0=off)", 0, 6, () -> SbConfig.INSTANCE.containerScale, v -> SbConfig.INSTANCE.containerScale = v)));
        panels.put("CLIENT", client);
        return panels;
    }
}
