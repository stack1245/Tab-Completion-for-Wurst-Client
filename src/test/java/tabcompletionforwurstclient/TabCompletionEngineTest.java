package tabcompletionforwurstclient;

import java.util.List;
import java.util.Optional;

import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import org.junit.jupiter.api.Test;

import tabcompletionforwurstclient.CompletionContext.BlockPosHint;
import tabcompletionforwurstclient.CompletionContext.CommandInfo;
import tabcompletionforwurstclient.CompletionContext.FeatureInfo;
import tabcompletionforwurstclient.CompletionContext.SettingInfo;
import tabcompletionforwurstclient.CompletionContext.SettingKind;
import tabcompletionforwurstclient.TabCompletionEngine.CompletionResult;

import static org.junit.jupiter.api.Assertions.*;

final class TabCompletionEngineTest {

    private static final CompletionContext FIXTURE = new FixtureContext();

    @Test
    void detectsOnlyDotCommands() {
        assertTrue(TabCompletionEngine.isWurstCommandInput("."));
        assertTrue(TabCompletionEngine.isWurstCommandInput(".t Killaura"));
        assertTrue(TabCompletionEngine.isWurstCommandInput("   .help"));
        assertFalse(TabCompletionEngine.isWurstCommandInput("/gamemode creative"));
        assertFalse(TabCompletionEngine.isWurstCommandInput("hello .world"));
        assertFalse(TabCompletionEngine.isWurstCommandInput(""));
        assertFalse(TabCompletionEngine.isWurstCommandInput(null));
    }

    @Test
    void completesCommandNamesWithDescriptions() {
        CompletionResult all = TabCompletionEngine.complete(FIXTURE, ".", 1);
        assertEquals(StringRange.between(0, 1), all.suggestions().getRange());
        List<String> texts = texts(all);
        assertTrue(texts.contains(".t"));
        assertTrue(texts.contains(".setmode"));
        assertTrue(texts.contains(".xray"));

        CompletionResult filtered = TabCompletionEngine.complete(FIXTURE, ".se", 3);
        assertEquals(List.of(".setblock", ".setcheckbox", ".setcolor", ".setmode", ".setslider", ".settings"), texts(filtered));
        assertNotNull(filtered.suggestions().getList().get(0).getTooltip());
    }

    @Test
    void completesToggleHackAndState() {
        CompletionResult hacks = TabCompletionEngine.complete(FIXTURE, ".t ki", 5);
        assertEquals(StringRange.between(3, 5), hacks.suggestions().getRange());
        assertEquals(List.of("Killaura"), texts(hacks));

        CompletionResult states = TabCompletionEngine.complete(FIXTURE, ".t Killaura ", 12);
        assertEquals(StringRange.between(12, 12), states.suggestions().getRange());
        assertEquals(List.of("off", "on"), texts(states));
    }

    @Test
    void completesSetModeSetCheckboxSetSliderSetBlockSetColor() {
        assertEquals(List.of("Killaura", "Nuker"), texts(TabCompletionEngine.complete(FIXTURE, ".setmode ", 9)));
        assertEquals(List.of("Attack_Speed_Mode"), texts(TabCompletionEngine.complete(FIXTURE, ".setmode Killaura ", 18)));
        assertEquals(
            List.of("Fast", "next", "Normal", "prev"),
            texts(TabCompletionEngine.complete(FIXTURE, ".setmode Killaura Attack_Speed_Mode ", 36))
        );

        assertEquals(List.of("Killaura"), texts(TabCompletionEngine.complete(FIXTURE, ".setcheckbox ", 13)));
        assertEquals(List.of("off", "on", "toggle"), texts(TabCompletionEngine.complete(FIXTURE, ".setcheckbox Killaura Filter_Players ", 37)));

        assertEquals(
            List.of("1", "4.25", "4.5", "6", "less", "more"),
            texts(TabCompletionEngine.complete(FIXTURE, ".setslider Killaura Range ", 26))
        );

        assertEquals(
            List.of("deepslate_diamond_ore", "diamond_ore"),
            texts(TabCompletionEngine.complete(FIXTURE, ".setblock Nuker ID d", 20))
        );
        assertEquals(
            List.of("minecraft:deepslate_diamond_ore", "minecraft:diamond_ore"),
            texts(TabCompletionEngine.complete(FIXTURE, ".setblock Nuker ID minecraft:d", 30))
        );

        List<String> colors = texts(TabCompletionEngine.complete(FIXTURE, ".setcolor ClickGUI AC #", 23));
        assertTrue(colors.contains("#112233"));
        assertTrue(colors.contains("#FF0000"));
    }

    @Test
    void completesBlockListItemListAndXray() {
        assertEquals(List.of("add", "list", "remove", "reset"), texts(TabCompletionEngine.complete(FIXTURE, ".blocklist Nuker MultiID_List ", 30)));
        assertEquals(List.of("gravel"), texts(TabCompletionEngine.complete(FIXTURE, ".blocklist Nuker MultiID_List remove ", 37)));

        assertEquals(List.of("diamond_sword", "dirt"), texts(TabCompletionEngine.complete(FIXTURE, ".itemlist AutoDrop Items add d", 30)));
        assertEquals(List.of("diamond_sword"), texts(TabCompletionEngine.complete(FIXTURE, ".itemlist AutoDrop Items add diam", 33)));
        assertEquals(List.of("dirt"), texts(TabCompletionEngine.complete(FIXTURE, ".itemlist AutoDrop Items remove ", 32)));

        assertEquals(List.of("diamond_ore"), texts(TabCompletionEngine.complete(FIXTURE, ".xray remove d", 14)));
        assertEquals(List.of("deepslate_diamond_ore", "diamond_ore"), texts(TabCompletionEngine.complete(FIXTURE, ".xray add d", 11)));
    }

    @Test
    void completesKeybindsIncludingSemicolonChaining() {
        List<String> keys = texts(TabCompletionEngine.complete(FIXTURE, ".bind r", 7));
        assertTrue(keys.contains("r"));
        assertTrue(keys.contains("right.shift"));

        CompletionResult chained = TabCompletionEngine.complete(FIXTURE, ".bind r Killaura;cr", 19);
        assertEquals(StringRange.between(17, 19), chained.suggestions().getRange());
        assertEquals(List.of("Criticals"), texts(chained));

        assertEquals(List.of("r", "right.shift"), texts(TabCompletionEngine.complete(FIXTURE, ".unbind ", 8)));
        assertEquals(List.of("pvp.json"), texts(TabCompletionEngine.complete(FIXTURE, ".binds load-profile ", 20)));
    }

    @Test
    void completesPlayersEntitiesCoordinatesAndPotions() {
        assertEquals(List.of("Alex", "all", "Steve"), texts(TabCompletionEngine.complete(FIXTURE, ".addalt ", 8)));
        assertEquals(List.of("chest", "feet", "hand", "head", "legs"), texts(TabCompletionEngine.complete(FIXTURE, ".copyitem Steve ", 16)));
        assertEquals(List.of("Alex"), texts(TabCompletionEngine.complete(FIXTURE, ".friends remove ", 16)));

        assertEquals(List.of("-path", "100", "Alex", "Steve", "Zombie"), texts(TabCompletionEngine.complete(FIXTURE, ".goto ", 6)));
        assertEquals(List.of("64"), texts(TabCompletionEngine.complete(FIXTURE, ".goto 100 ", 10)));
        assertEquals(List.of("-200"), texts(TabCompletionEngine.complete(FIXTURE, ".goto 100 64 ", 13)));

        assertEquals(List.of("speed", "strength"), texts(TabCompletionEngine.complete(FIXTURE, ".potion add s", 13)));
        assertEquals(List.of("1", "10", "2", "255", "3", "5"), texts(TabCompletionEngine.complete(FIXTURE, ".potion add speed ", 18)));
        assertEquals(List.of("180", "30", "300", "60", "600"), texts(TabCompletionEngine.complete(FIXTURE, ".potion add speed 2 ", 20)));
        assertEquals(List.of("strength"), texts(TabCompletionEngine.complete(FIXTURE, ".potion add speed 2 60 str", 26)));
    }

    @Test
    void completesProfilesTooManyHaxModifyAndUsageFallback() {
        assertEquals(List.of("default.json"), texts(TabCompletionEngine.complete(FIXTURE, ".settings load-profile ", 23)));
        assertEquals(List.of("combat.json"), texts(TabCompletionEngine.complete(FIXTURE, ".enabledhax load-profile ", 25)));
        assertEquals(List.of("Killaura"), texts(TabCompletionEngine.complete(FIXTURE, ".toomanyhax unblock ", 20)));
        assertEquals(List.of("custom_name"), texts(TabCompletionEngine.complete(FIXTURE, ".modify set c", 13)));
        assertEquals(List.of("custom_name"), texts(TabCompletionEngine.complete(FIXTURE, ".viewcomp type c", 16)));

        CompletionResult usageOnly = TabCompletionEngine.complete(FIXTURE, ".damage ", 8);
        assertTrue(usageOnly.suggestions().isEmpty());
        assertFalse(usageOnly.usageLines().isEmpty());
        assertTrue(usageOnly.usageLines().get(0).contains(".damage <amount>"));
    }

    private static List<String> texts(CompletionResult result) {
        return result.suggestions().getList().stream().map(Suggestion::getText).toList();
    }

    private static final class FixtureContext implements CompletionContext {
        private final List<CommandInfo> commands = List.of(
            cmd("addalt", "Adds a player to your alt list.", "Syntax: .addalt <player>"),
            cmd("bind", "Shortcut for '.binds add'.", "Syntax: .bind <key> <hacks>"),
            cmd("binds", "Allows you to manage keybinds.", "Syntax: .binds add <key> <hacks>"),
            cmd("blocklist", "Changes a BlockList setting.", "Syntax: .blocklist <feature> <setting> add <block>"),
            cmd("copyitem", "Copies items from another player.", "Syntax: .copyitem <player> <slot>"),
            cmd("damage", "Applies damage.", "Syntax: .damage <amount>"),
            cmd("enabledhax", "Manages enabled hacks profiles.", "Syntax: .enabledhax load-profile <file>"),
            cmd("friends", "Manages your friends list.", "Syntax: .friends add <name>"),
            cmd("goto", "Walks or flies to a location.", "Syntax: .goto <x> <y> <z>"),
            cmd("help", "Shows help.", "Syntax: .help <command>"),
            cmd("itemlist", "Changes an ItemList setting.", "Syntax: .itemlist <feature> <setting> add <item>"),
            cmd("modify", "Modifies component data.", "Syntax: .modify set <type> <value>"),
            cmd("potion", "Changes potion effects.", "Syntax: .potion add (<effect> <amplifier> <duration>)..."),
            cmd("setblock", "Changes a block setting.", "Syntax: .setblock <feature> <setting> <block>"),
            cmd("setcheckbox", "Changes a checkbox setting.", "Syntax: .setcheckbox <feature> <setting> (on|off)"),
            cmd("setcolor", "Changes a color setting.", "Syntax: .setcolor <feature> <setting> <RGB>"),
            cmd("setmode", "Changes a mode setting.", "Syntax: .setmode <feature> <setting> <mode>"),
            cmd("setslider", "Changes a slider setting.", "Syntax: .setslider <feature> <setting> <value>"),
            cmd("settings", "Manages settings profiles.", "Syntax: .settings load-profile <file>"),
            cmd("t", "Toggles a hack.", "Syntax: .t <hack> [on|off]"),
            cmd("toomanyhax", "Manages blocked hacks.", "Syntax: .toomanyhax block <feature>"),
            cmd("unbind", "Shortcut for '.binds remove'.", "Syntax: .unbind <key>"),
            cmd("viewcomp", "Shows component data.", "Syntax: .viewcomp type <query>"),
            cmd("xray", "Shortcut for '.blocklist X-Ray Ores'.", "Syntax: .xray add <block>")
        );

        private final List<FeatureInfo> features = List.of(
            new FeatureInfo("AutoDrop", true, List.of(
                new SettingInfo("Items", "Items", SettingKind.ITEM_LIST, List.of(), List.of("minecraft:dirt"), null, null, null, null)
            )),
            new FeatureInfo("ClickGUI", false, List.of(
                new SettingInfo("AC", "AC", SettingKind.COLOR, List.of(), List.of(), "#112233", null, null, null)
            )),
            new FeatureInfo("Criticals", true, List.of()),
            new FeatureInfo("Killaura", true, List.of(
                new SettingInfo("Attack Speed Mode", "Attack_Speed_Mode", SettingKind.ENUM, List.of("Normal", "Fast"), List.of(), "Normal", null, null, null),
                new SettingInfo("Filter Players", "Filter_Players", SettingKind.CHECKBOX, List.of(), List.of(), "off", null, null, null),
                new SettingInfo("Range", "Range", SettingKind.SLIDER, List.of(), List.of(), "4.25", "4.5", "1", "6")
            )),
            new FeatureInfo("Nuker", true, List.of(
                new SettingInfo("Mode", "Mode", SettingKind.ENUM, List.of("Normal", "ID"), List.of(), "Normal", null, null, null),
                new SettingInfo("ID", "ID", SettingKind.BLOCK, List.of(), List.of(), null, null, null, null),
                new SettingInfo("MultiID List", "MultiID_List", SettingKind.BLOCK_LIST, List.of(), List.of("minecraft:gravel"), null, null, null, null)
            ))
        );

        private static CommandInfo cmd(String name, String desc, String syntax) {
            return new CommandInfo(name, desc, List.of(syntax));
        }

        @Override public List<CommandInfo> getCommands() { return commands; }
        @Override public Optional<CommandInfo> findCommand(String nameWithoutDot) {
            return commands.stream().filter(c -> c.nameWithoutDot().equalsIgnoreCase(nameWithoutDot)).findFirst();
        }
        @Override public List<FeatureInfo> getFeatures() { return features; }
        @Override public Optional<FeatureInfo> findFeature(String name) {
            return features.stream().filter(f -> f.name().equalsIgnoreCase(name)).findFirst();
        }
        @Override public List<String> getHackNames() {
            return features.stream().filter(FeatureInfo::isHack).map(FeatureInfo::name).toList();
        }
        @Override public List<String> getOnlinePlayers() { return List.of("Alex", "Steve"); }
        @Override public List<String> getNearbyEntityNames() { return List.of("Alex", "Steve", "Zombie"); }
        @Override public Optional<BlockPosHint> getPlayerBlockPos() { return Optional.of(new BlockPosHint(100, 64, -200)); }
        @Override public Optional<BlockPosHint> getTargetedBlockPos() { return Optional.of(new BlockPosHint(105, 65, -198)); }
        @Override public List<String> getFriendNames() { return List.of("Alex"); }
        @Override public List<String> getBoundKeys() { return List.of("r", "right.shift"); }
        @Override public List<String> getKeybindProfiles() { return List.of("pvp.json"); }
        @Override public List<String> getEnabledHaxProfiles() { return List.of("combat.json"); }
        @Override public List<String> getSettingsProfiles() { return List.of("default.json"); }
        @Override public List<String> getTooManyHaxProfiles() { return List.of("safe.json"); }
        @Override public List<String> getBlockedFeatureNames() { return List.of("Killaura"); }
        @Override public List<String> getXrayOres() { return List.of("minecraft:diamond_ore", "minecraft:iron_ore"); }
        @Override public List<String> getBlockIds() { return List.of("minecraft:diamond_ore", "minecraft:deepslate_diamond_ore", "minecraft:stone"); }
        @Override public List<String> getItemIds() { return List.of("minecraft:diamond_sword", "minecraft:dirt"); }
        @Override public List<String> getMobEffectIds() { return List.of("minecraft:speed", "minecraft:strength", "minecraft:regeneration"); }
        @Override public List<String> getDataComponentTypeIds() { return List.of("minecraft:custom_name", "minecraft:enchantments"); }
    }
}
