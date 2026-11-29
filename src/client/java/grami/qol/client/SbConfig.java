package grami.qol.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Every setting of the mod. Saved to config/cqol.json (an old config/gqol.json is picked up automatically). */
public final class SbConfig {
    public static final Logger LOGGER = LoggerFactory.getLogger("cqol");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("cqol.json");
    private static final Path LEGACY_FILE = FabricLoader.getInstance().getConfigDir().resolve("gqol.json");

    public static SbConfig INSTANCE = new SbConfig();

    public static class ReplaceRule {
        public String from = "";
        public String to = "";
        public boolean ignoreCase = true;
    }

    // Fishing alert
    public boolean fishingEnabled = true;
    public String fishingColor = "#00FF00";
    public int fishingOpacity = 35;
    public String fishingStyle = "Fill";            // Fill, Pulse, Edges, Flash
    public boolean fishingSoundEnabled = false;
    public String fishingSoundPreset = "Ding";
    public String fishingSoundPath = "";
    public int fishingSoundVolume = 80;             // percent, can go up to 1000

    // Crosshair
    public boolean crosshairEnabled = false;
    public String crosshairShape = "CROSS";         // CROSS, T, DOT, CIRCLE, X, PLUSDOT, SQUARE
    public String crosshairColor = "#FFFFFF";
    public int crosshairOpacity = 85;
    public int crosshairSize = 5;
    public int crosshairGap = 2;
    public int crosshairThickness = 1;
    public boolean crosshairOutline = true;
    public int crosshairOutlineWidth = 1;
    public boolean crosshairCenterDot = false;

    // Hit feedback
    public boolean hitEnabled = false;
    public boolean hitMelee = true;
    public boolean hitUseTags = true;               // also react to damage numbers (magic, bows, whips...)
    public boolean hitMarkerEnabled = true;
    public boolean killMarkerEnabled = true;
    public boolean killStreak = true;
    public boolean hitSoundEnabled = true;
    public String hitSoundPreset = "Vanilla";
    public String killSoundPreset = "Vanilla";
    public String hitSoundPath = "";
    public String killSoundPath = "";
    public int hitVolume = 80;
    public int hitMarkerSize = 6;
    public String hitMarkerColor = "#FFFFFF";
    public String hitCritColor = "#FFD23F";
    public String killMarkerColor = "#FF3030";

    // Fake screens
    public boolean fakeBanOnDeath = false;
    public int fakeBanHours = 597;
    public String fakeBanReason = "WATCHDOG CHEAT DETECTION";
    public int fakeBanAutoCloseSeconds = 6;
    /** & or \u00a7 for colour codes. {item} and {mf} are filled in. */
    public String fakeDropTemplate = "&6&lRARE DROP! &r&9{item} &r&b(+{mf}% \u272F Magic Find)";
    public String fakeDropItem = "Giant's Sword";
    public int fakeDropMagicFind = 120;

    // Nicknames and word replacement
    public boolean ownNickEnabled = false;
    public String ownNick = "";
    public boolean lobbyNickEnabled = false;
    public String lobbyNickBase = "michele";
    public boolean replaceEnabled = true;
    public boolean replaceTabScoreboard = true;
    public List<ReplaceRule> replaceRules = new ArrayList<>();

    // Playtime limit
    public boolean limitEnabled = false;
    public int limitMinutes = 120;
    public boolean limitAutoDisconnect = false;
    public int limitGraceSeconds = 15;
    public boolean limitOnlyHypixel = true;
    public long limitDay = 0;
    public long limitUsedMs = 0;

    // View model
    public boolean vmEnabled = false;
    public int vmX = 0, vmY = 0, vmZ = 0;                       // hundredths of a block
    public int vmRotX = 0, vmRotY = 0, vmRotZ = 0;              // degrees
    public int vmScaleX = 100, vmScaleY = 100, vmScaleZ = 100;  // percent
    public boolean vmAffectHand = true;                         // also applies to the empty hand
    public boolean vmAffectOffhand = true;
    public String vmEquipStyle = "Vanilla";
    public int vmEquip = 100;                                   // equip animation speed in percent
    public String vmSwingStyle = "Vanilla";
    public int vmSwingMs = 0;                                   // 0 = vanilla duration
    public boolean vmIgnoreHaste = false;                       // fixed swing duration, whatever the haste
    public String vmSwingMode = "Restart";                      // Restart (vanilla), Queue, Ignore
    public int vmSwingMove = 100;                               // swing movement amplitude in percent
    public int vmSwingRot = 100;                                // swing rotation amplitude in percent
    public boolean vmBlock = false;                             // 1.7 sword block while holding right click
    public boolean vmBlockHit = true;                           // keep swinging while blocking
    public String vmInspectStyle = "Flip";                      // Flip, Spin, Roll, Showcase, Twirl, Karambit, Random
    public int vmInspectMs = 2200;

    // Aspect ratio and container GUI scale
    public boolean aspectEnabled = false;
    public int aspectNum = 4;
    public int aspectDen = 3;
    public int containerScale = 0;                              // 0 = off

    // Font and nametags
    public String fontName = "Default";
    public boolean ntEnabled = false;
    public String ntShape = "Rounded";                          // Rect, Rounded, Pill, None
    public String ntColor = "#000000";
    public int ntOpacity = 45;
    public int ntPadX = 2;
    public int ntPadY = 1;
    public int ntRadius = 3;
    public boolean ntAccent = false;
    public String ntAccentColor = "#7B2FF7";

    // HUD styles
    public String sbPreset = "Vanilla";
    public int sbOpacity = 100;
    public String tabPreset = "Vanilla";
    public int tabOpacity = 100;
    public String hotbarPreset = "Vanilla";
    public int hotbarOpacity = 100;
    public boolean hotbarNumbers = false;
    public boolean hotbarSlide = true;                          // the selection slides between slots
    public String hudAccent = "#7B2FF7";
    public String islandPreview = "Auto";                       // Auto = follow the Skyblock area you are in

    // Menu
    public String menuTheme = "Aqua Aero";                      // Aqua Aero, Demo Disc, BIOS
    public String menuFont = "Poppins Bold";
    public String menuQuality = "Medium";                       // Low, Medium, High
    public boolean uiSounds = true;
    public boolean uiAnimations = true;
    public boolean uiParticles = true;

    public static void load() {
        try {
            Path source = Files.exists(FILE) ? FILE : (Files.exists(LEGACY_FILE) ? LEGACY_FILE : null);
            if (source != null) {
                String text = Files.readString(source);
                SbConfig loaded = GSON.fromJson(text, SbConfig.class);
                if (loaded != null) {
                    if (loaded.replaceRules == null) loaded.replaceRules = new ArrayList<>();
                    keepOldCustomSounds(loaded, JsonParser.parseString(text).getAsJsonObject());
                    INSTANCE = loaded;
                }
            }
        } catch (Exception e) {
            LOGGER.error("Could not read config, using defaults", e);
        }
        save();
    }

    /** Configs written before sound presets existed keep playing their own .wav file. */
    private static void keepOldCustomSounds(SbConfig c, JsonObject json) {
        if (!json.has("fishingSoundPreset") && !c.fishingSoundPath.isBlank()) c.fishingSoundPreset = SoundPresets.CUSTOM;
        if (!json.has("hitSoundPreset") && !c.hitSoundPath.isBlank()) c.hitSoundPreset = SoundPresets.CUSTOM;
        if (!json.has("killSoundPreset") && !c.killSoundPath.isBlank()) c.killSoundPreset = SoundPresets.CUSTOM;
    }

    public static synchronized void save() {
        try {
            Files.writeString(FILE, GSON.toJson(INSTANCE));
        } catch (Exception e) {
            LOGGER.error("Could not save config", e);
        }
    }
}
