package tabcompletionforwurstclient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;

import tabcompletionforwurstclient.CompletionContext.BlockPosHint;
import tabcompletionforwurstclient.CompletionContext.CommandInfo;
import tabcompletionforwurstclient.CompletionContext.FeatureInfo;
import tabcompletionforwurstclient.CompletionContext.SettingInfo;
import tabcompletionforwurstclient.CompletionContext.SettingKind;

public final class TabCompletionEngine {
    private static final List<String> COMMON_KEYS = List.of(
        "a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m",
        "n", "o", "p", "q", "r", "s", "t", "u", "v", "w", "x", "y", "z",
        "0", "1", "2", "3", "4", "5", "6", "7", "8", "9",
        "f1", "f2", "f3", "f4", "f5", "f6", "f7", "f8", "f9", "f10", "f11", "f12",
        "left.shift", "right.shift", "left.control", "right.control",
        "left.alt", "right.alt", "space", "tab", "grave.accent",
        "semicolon", "apostrophe", "comma", "period", "slash", "backslash",
        "left.bracket", "right.bracket", "minus", "equal",
        "insert", "delete", "home", "end", "page.up", "page.down",
        "mouse.middle", "mouse.4", "mouse.5"
    );

    private static final List<String> COLOR_PRESETS = List.of(
        "#FF0000", "#00FF00", "#0000FF", "#FFFF00", "#00FFFF", "#FF00FF", "#FFFFFF", "#000000"
    );

    private static final List<String> GAMEMODES = List.of(
        "survival", "creative", "adventure", "spectator", "s", "c", "a", "sp", "0", "1", "2", "3"
    );

    private static final List<String> COPYITEM_SLOTS = List.of("hand", "head", "chest", "legs", "feet");

    public record CompletionResult(Suggestions suggestions, List<String> usageLines, int usageStartIndex) {
        public static final CompletionResult EMPTY = new CompletionResult(Suggestions.empty().join(), List.of(), 0);
    }

    private record Token(String text, int start, int end) {}

    private TabCompletionEngine() {}

    public static boolean isWurstCommandInput(String input) {
        if (input == null) {
            return false;
        }
        int dotIndex = findLeadingDotIndex(input);
        return dotIndex >= 0;
    }

    public static CompletionResult complete(CompletionContext ctx, String fullInput, int cursor) {
        if (ctx == null || fullInput == null) {
            return CompletionResult.EMPTY;
        }
        int safeCursor = Math.max(0, Math.min(cursor, fullInput.length()));
        int dotIndex = findLeadingDotIndex(fullInput);
        if (dotIndex < 0 || safeCursor <= dotIndex) {
            return CompletionResult.EMPTY;
        }

        String prefixUpToCursor = fullInput.substring(0, safeCursor);
        List<Token> tokens = tokenize(prefixUpToCursor, dotIndex);
        boolean endsWithSpace = safeCursor > dotIndex && Character.isWhitespace(prefixUpToCursor.charAt(safeCursor - 1));

        // Completing the command name itself (e.g. ".", ".t", ".setm")
        if (tokens.isEmpty() || (tokens.size() == 1 && !endsWithSpace)) {
            Token cmdToken = tokens.isEmpty() ? new Token(".", dotIndex, safeCursor) : tokens.get(0);
            String typed = cmdToken.text().startsWith(".") ? cmdToken.text().substring(1) : cmdToken.text();
            StringRange range = StringRange.between(cmdToken.start(), cmdToken.end());

            List<Suggestion> suggestions = new ArrayList<>();
            for (CommandInfo cmd : ctx.getCommands()) {
                if (startsWithIgnoreCase(cmd.nameWithoutDot(), typed)) {
                    suggestions.add(suggestion(range, cmd.nameWithDot(), cmd.shortDescription()));
                }
            }
            return new CompletionResult(Suggestions.create(fullInput, suggestions), List.of(), cmdToken.start());
        }

        // Completing arguments of a command
        Token cmdToken = tokens.get(0);
        String cmdName = cmdToken.text().startsWith(".") ? cmdToken.text().substring(1) : cmdToken.text();
        Optional<CommandInfo> cmdOpt = ctx.findCommand(cmdName);
        if (cmdOpt.isEmpty()) {
            return CompletionResult.EMPTY;
        }
        CommandInfo cmd = cmdOpt.get();

        // Build argument list and determine current argument index + replacement range
        List<String> completedArgs = new ArrayList<>();
        int argIndex;
        int replaceStart;
        int replaceEnd = safeCursor;
        String currentArg;

        if (endsWithSpace) {
            for (int i = 1; i < tokens.size(); i++) {
                completedArgs.add(tokens.get(i).text());
            }
            argIndex = completedArgs.size();
            replaceStart = safeCursor;
            currentArg = "";
        } else {
            for (int i = 1; i < tokens.size() - 1; i++) {
                completedArgs.add(tokens.get(i).text());
            }
            Token activeToken = tokens.get(tokens.size() - 1);
            argIndex = completedArgs.size();
            replaceStart = activeToken.start();
            replaceEnd = activeToken.end();
            currentArg = activeToken.text();
        }

        CandidateCollector collector = new CandidateCollector(replaceStart, replaceEnd, currentArg);
        suggestArguments(ctx, cmdName.toLowerCase(Locale.ROOT), completedArgs, argIndex, currentArg, collector);

        List<Suggestion> built = collector.build();
        List<String> usageLines = built.isEmpty() ? extractUsageLines(cmd) : List.of();
        return new CompletionResult(
            Suggestions.create(fullInput, built),
            usageLines,
            replaceStart
        );
    }

    private static void suggestArguments(
        CompletionContext ctx,
        String cmd,
        List<String> prevArgs,
        int argIndex,
        String currentArg,
        CandidateCollector out
    ) {
        switch (cmd) {
            case "t" -> {
                if (argIndex == 0) {
                    out.addAll(ctx.getHackNames());
                } else if (argIndex == 1) {
                    out.addAll(List.of("on", "off"));
                }
            }
            case "help" -> {
                if (argIndex == 0) {
                    boolean withDot = currentArg.startsWith(".");
                    for (CommandInfo info : ctx.getCommands()) {
                        out.add(withDot ? info.nameWithDot() : info.nameWithoutDot(), info.shortDescription());
                    }
                }
            }
            case "setcheckbox" -> suggestFeatureSettingValue(ctx, prevArgs, argIndex, SettingKind.CHECKBOX, out, setting -> {
                out.add("on", "Enable " + setting.name());
                out.add("off", "Disable " + setting.name());
                out.add("toggle", "Toggle " + setting.name());
            });
            case "setmode" -> suggestFeatureSettingValue(ctx, prevArgs, argIndex, SettingKind.ENUM, out, setting -> {
                for (String mode : setting.enumValues()) {
                    out.add(mode, mode.equalsIgnoreCase(setting.currentValueHint()) ? "Current mode" : null);
                }
                out.add("next", "Select next mode");
                out.add("prev", "Select previous mode");
            });
            case "setslider" -> suggestFeatureSettingValue(ctx, prevArgs, argIndex, SettingKind.SLIDER, out, setting -> {
                out.add("more", "Increase value");
                out.add("less", "Decrease value");
                if (setting.currentValueHint() != null) {
                    out.add(setting.currentValueHint(), "Current value");
                }
                if (setting.defaultValueHint() != null) {
                    out.add(setting.defaultValueHint(), "Default value");
                }
                if (setting.minValueHint() != null) {
                    out.add(setting.minValueHint(), "Minimum value");
                }
                if (setting.maxValueHint() != null) {
                    out.add(setting.maxValueHint(), "Maximum value");
                }
            });
            case "setblock" -> suggestFeatureSettingValue(ctx, prevArgs, argIndex, SettingKind.BLOCK, out, setting -> {
                out.add("reset", "Reset to default block");
                out.addRegistryIds(ctx.getBlockIds());
            });
            case "setcolor" -> suggestFeatureSettingValue(ctx, prevArgs, argIndex, SettingKind.COLOR, out, setting -> {
                if (setting.currentValueHint() != null) {
                    out.add(setting.currentValueHint(), "Current color");
                }
                out.addAll(COLOR_PRESETS);
            });
            case "blocklist" -> suggestListSettingCommand(ctx, prevArgs, argIndex, SettingKind.BLOCK_LIST, ctx.getBlockIds(), out);
            case "itemlist" -> suggestListSettingCommand(ctx, prevArgs, argIndex, SettingKind.ITEM_LIST, ctx.getItemIds(), out);
            case "xray" -> {
                if (argIndex == 0) {
                    out.addAll(List.of("add", "remove", "list", "reset"));
                } else if (argIndex == 1) {
                    String action = prevArgs.get(0).toLowerCase(Locale.ROOT);
                    if (action.equals("add")) {
                        out.addRegistryIds(ctx.getBlockIds());
                    } else if (action.equals("remove")) {
                        out.addRegistryIds(ctx.getXrayOres());
                    }
                }
            }
            case "bind" -> {
                if (argIndex == 0) {
                    out.addAll(COMMON_KEYS);
                } else {
                    suggestKeybindTargets(ctx, currentArg, out);
                }
            }
            case "unbind" -> {
                if (argIndex == 0) {
                    out.addAll(ctx.getBoundKeys());
                }
            }
            case "binds" -> {
                if (argIndex == 0) {
                    out.addAll(List.of("add", "remove", "list", "load-profile", "save-profile", "list-profiles", "remove-all", "reset"));
                } else {
                    String action = prevArgs.get(0).toLowerCase(Locale.ROOT);
                    if (argIndex == 1) {
                        switch (action) {
                            case "add" -> out.addAll(COMMON_KEYS);
                            case "remove" -> out.addAll(ctx.getBoundKeys());
                            case "load-profile", "save-profile" -> out.addAll(ctx.getKeybindProfiles());
                            default -> {}
                        }
                    } else if (action.equals("add")) {
                        suggestKeybindTargets(ctx, currentArg, out);
                    }
                }
            }
            case "enabledhax" -> suggestProfileCommand(argIndex, prevArgs, ctx.getEnabledHaxProfiles(), out);
            case "settings" -> suggestProfileCommand(argIndex, prevArgs, ctx.getSettingsProfiles(), out);
            case "toomanyhax" -> {
                if (argIndex == 0) {
                    out.addAll(List.of("block", "unblock", "block-all", "unblock-all", "list", "load-profile", "save-profile", "list-profiles"));
                } else if (argIndex == 1) {
                    String action = prevArgs.get(0).toLowerCase(Locale.ROOT);
                    switch (action) {
                        case "block" -> {
                            for (FeatureInfo f : ctx.getFeatures()) {
                                out.add(f.name(), null);
                            }
                        }
                        case "unblock" -> {
                            List<String> blocked = ctx.getBlockedFeatureNames();
                            if (!blocked.isEmpty()) {
                                out.addAll(blocked);
                            } else {
                                for (FeatureInfo f : ctx.getFeatures()) {
                                    out.add(f.name(), null);
                                }
                            }
                        }
                        case "load-profile", "save-profile" -> out.addAll(ctx.getTooManyHaxProfiles());
                        default -> {}
                    }
                }
            }
            case "friends" -> {
                if (argIndex == 0) {
                    out.addAll(List.of("add", "remove", "remove-all", "list"));
                } else if (argIndex == 1) {
                    String action = prevArgs.get(0).toLowerCase(Locale.ROOT);
                    if (action.equals("add")) {
                        out.addAll(ctx.getOnlinePlayers());
                    } else if (action.equals("remove")) {
                        out.addAll(ctx.getFriendNames());
                    }
                }
            }
            case "addalt" -> {
                if (argIndex == 0) {
                    out.add("all", "Add all players on the server");
                    out.addAll(ctx.getOnlinePlayers());
                }
            }
            case "annoy", "invsee" -> {
                if (argIndex == 0) {
                    out.addAll(ctx.getOnlinePlayers());
                }
            }
            case "copyitem" -> {
                if (argIndex == 0) {
                    out.addAll(ctx.getOnlinePlayers());
                } else if (argIndex == 1) {
                    out.addAll(COPYITEM_SLOTS);
                }
            }
            case "follow", "protect", "rv" -> {
                if (argIndex == 0) {
                    out.addAll(ctx.getNearbyEntityNames());
                }
            }
            case "goto" -> {
                if (argIndex == 0) {
                    out.add("-path", "Show path to target");
                    out.addAll(ctx.getNearbyEntityNames());
                    suggestCoordinate(ctx.getPlayerBlockPos(), 0, out);
                } else if (argIndex <= 2 && isNumeric(prevArgs.get(0))) {
                    suggestCoordinate(ctx.getPlayerBlockPos(), argIndex, out);
                }
            }
            case "path" -> {
                if (argIndex == 0) {
                    out.add("-debug", "Toggle debug mode");
                    out.add("-depth", "Toggle depth test");
                    out.add("-refresh", "Refresh current path");
                    out.addAll(ctx.getNearbyEntityNames());
                    suggestCoordinate(ctx.getPlayerBlockPos(), 0, out);
                } else if (argIndex <= 2 && isNumeric(prevArgs.get(0))) {
                    suggestCoordinate(ctx.getPlayerBlockPos(), argIndex, out);
                }
            }
            case "tp" -> {
                if (argIndex == 0) {
                    out.addAll(ctx.getNearbyEntityNames());
                    suggestCoordinate(ctx.getPlayerBlockPos(), 0, out);
                } else if (argIndex <= 2 && isNumeric(prevArgs.get(0))) {
                    suggestCoordinate(ctx.getPlayerBlockPos(), argIndex, out);
                }
            }
            case "excavate" -> {
                if (argIndex < 6) {
                    Optional<BlockPosHint> pos = ctx.getTargetedBlockPos().or(ctx::getPlayerBlockPos);
                    suggestCoordinate(pos, argIndex % 3, out);
                }
            }
            case "give" -> {
                if (argIndex == 0) {
                    out.addRegistryIds(ctx.getItemIds());
                } else if (argIndex == 1) {
                    out.addAll(List.of("1", "16", "32", "64"));
                }
            }
            case "gm" -> {
                if (argIndex == 0) {
                    out.addAll(GAMEMODES);
                }
            }
            case "potion" -> {
                if (argIndex == 0) {
                    out.addAll(List.of("add", "set", "remove"));
                } else {
                    String action = prevArgs.get(0).toLowerCase(Locale.ROOT);
                    if (action.equals("remove") && argIndex == 1) {
                        out.addRegistryIds(ctx.getMobEffectIds());
                    } else if (action.equals("add") || action.equals("set")) {
                        int slot = (argIndex - 1) % 3;
                        if (slot == 0) {
                            out.addRegistryIds(ctx.getMobEffectIds());
                        } else if (slot == 1) {
                            out.addAll(List.of("1", "2", "3", "5", "10", "255"));
                        } else {
                            out.addAll(List.of("30", "60", "180", "300", "600"));
                        }
                    }
                }
            }
            case "modify" -> {
                if (argIndex == 0) {
                    out.addAll(List.of("set", "remove"));
                } else if (argIndex == 1) {
                    out.addRegistryIds(ctx.getDataComponentTypeIds());
                }
            }
            case "viewcomp" -> {
                if (argIndex == 0) {
                    out.add("copy", "Copy component data to clipboard");
                    out.add("type", "Filter by component type");
                } else if (argIndex == 1 && prevArgs.get(0).equalsIgnoreCase("type")) {
                    out.addRegistryIds(ctx.getDataComponentTypeIds());
                }
            }
            case "viewnbt", "getpos", "ip" -> {
                if (argIndex == 0) {
                    out.add("copy", "Copy to clipboard");
                }
            }
            case "blink" -> {
                if (argIndex == 0) {
                    out.addAll(List.of("on", "off", "cancel"));
                }
            }
            case "dig" -> {
                if (argIndex == 0) {
                    out.add("stop", "Stop digging");
                }
            }
            case "drop" -> {
                if (argIndex == 0) {
                    out.add("slow", "Drop items slowly to avoid kicks");
                }
            }
            case "vclip" -> {
                if (argIndex == 0) {
                    out.add("up", "Clip up to nearest open space");
                    out.add("down", "Clip down to nearest open space");
                }
            }
            default -> {
                // Other commands (including future/addon commands) fall back to usage hint lines.
            }
        }
    }

    @FunctionalInterface
    private interface SettingValueSuggester {
        void suggest(SettingInfo setting);
    }

    private static void suggestFeatureSettingValue(
        CompletionContext ctx,
        List<String> prevArgs,
        int argIndex,
        SettingKind requiredKind,
        CandidateCollector out,
        SettingValueSuggester valueSuggester
    ) {
        if (argIndex == 0) {
            for (FeatureInfo feature : ctx.getFeatures()) {
                boolean hasKind = feature.settings().stream().anyMatch(s -> s.kind() == requiredKind);
                if (hasKind) {
                    out.add(feature.name(), null);
                }
            }
            return;
        }
        Optional<FeatureInfo> featureOpt = ctx.findFeature(prevArgs.get(0));
        if (featureOpt.isEmpty()) {
            return;
        }
        FeatureInfo feature = featureOpt.get();
        if (argIndex == 1) {
            for (SettingInfo setting : feature.settings()) {
                if (setting.kind() == requiredKind) {
                    out.add(setting.cliName(), setting.name());
                }
            }
            return;
        }
        if (argIndex == 2) {
            findSetting(feature, prevArgs.get(1), requiredKind).ifPresent(valueSuggester::suggest);
        }
    }

    private static void suggestListSettingCommand(
        CompletionContext ctx,
        List<String> prevArgs,
        int argIndex,
        SettingKind requiredKind,
        List<String> allRegistryIds,
        CandidateCollector out
    ) {
        if (argIndex < 2) {
            suggestFeatureSettingValue(ctx, prevArgs, argIndex, requiredKind, out, s -> {});
            return;
        }
        Optional<FeatureInfo> featureOpt = ctx.findFeature(prevArgs.get(0));
        if (featureOpt.isEmpty()) {
            return;
        }
        Optional<SettingInfo> settingOpt = findSetting(featureOpt.get(), prevArgs.get(1), requiredKind);
        if (settingOpt.isEmpty()) {
            return;
        }
        if (argIndex == 2) {
            out.addAll(List.of("add", "remove", "list", "reset"));
        } else if (argIndex == 3) {
            String action = prevArgs.get(2).toLowerCase(Locale.ROOT);
            if (action.equals("add")) {
                out.addRegistryIds(allRegistryIds);
            } else if (action.equals("remove")) {
                out.addRegistryIds(settingOpt.get().listEntries());
            }
        }
    }

    private static void suggestProfileCommand(
        int argIndex,
        List<String> prevArgs,
        List<String> profiles,
        CandidateCollector out
    ) {
        if (argIndex == 0) {
            out.addAll(List.of("load-profile", "save-profile", "list-profiles"));
        } else if (argIndex == 1) {
            String action = prevArgs.get(0).toLowerCase(Locale.ROOT);
            if (action.equals("load-profile") || action.equals("save-profile")) {
                out.addAll(profiles);
            }
        }
    }

    private static void suggestKeybindTargets(CompletionContext ctx, String currentArg, CandidateCollector out) {
        int lastSemi = currentArg.lastIndexOf(';');
        if (lastSemi >= 0) {
            out.shiftStart(lastSemi + 1);
        }
        String segment = out.currentPrefix();
        boolean startsWithDot = segment.startsWith(".");

        if (!startsWithDot) {
            for (String hack : ctx.getHackNames()) {
                out.add(hack, "Hack");
            }
        }
        for (CommandInfo info : ctx.getCommands()) {
            out.add(startsWithDot ? info.nameWithDot() : info.nameWithoutDot(), info.shortDescription());
        }
    }

    private static void suggestCoordinate(Optional<BlockPosHint> posOpt, int axis, CandidateCollector out) {
        if (posOpt.isEmpty()) {
            return;
        }
        BlockPosHint pos = posOpt.get();
        int coord = switch (axis) {
            case 0 -> pos.x();
            case 1 -> pos.y();
            default -> pos.z();
        };
        String label = switch (axis) {
            case 0 -> "X coordinate";
            case 1 -> "Y coordinate";
            default -> "Z coordinate";
        };
        out.add(Integer.toString(coord), label);
    }

    private static Optional<SettingInfo> findSetting(FeatureInfo feature, String rawSettingName, SettingKind requiredKind) {
        String normalized = rawSettingName.replace('_', ' ');
        for (SettingInfo setting : feature.settings()) {
            if (setting.kind() == requiredKind
                && (setting.name().equalsIgnoreCase(normalized) || setting.cliName().equalsIgnoreCase(rawSettingName))) {
                return Optional.of(setting);
            }
        }
        return Optional.empty();
    }

    private static List<String> extractUsageLines(CommandInfo cmd) {
        List<String> lines = new ArrayList<>();
        for (String line : cmd.syntaxLines()) {
            if (line == null || line.isBlank()) {
                continue;
            }
            lines.add(line);
            if (lines.size() >= 3) {
                break;
            }
        }
        if (lines.isEmpty() && !cmd.shortDescription().isBlank()) {
            lines.add(cmd.nameWithDot() + " - " + cmd.shortDescription());
        }
        return lines;
    }

    private static int findLeadingDotIndex(String input) {
        int i = 0;
        while (i < input.length() && Character.isWhitespace(input.charAt(i))) {
            i++;
        }
        if (i < input.length() && input.charAt(i) == '.') {
            return i;
        }
        return -1;
    }

    private static List<Token> tokenize(String text, int startIndex) {
        List<Token> tokens = new ArrayList<>();
        int i = startIndex;
        int len = text.length();
        while (i < len) {
            while (i < len && Character.isWhitespace(text.charAt(i))) {
                i++;
            }
            if (i >= len) {
                break;
            }
            int start = i;
            while (i < len && !Character.isWhitespace(text.charAt(i))) {
                i++;
            }
            tokens.add(new Token(text.substring(start, i), start, i));
        }
        return tokens;
    }

    private static boolean isNumeric(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        try {
            Double.parseDouble(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean startsWithIgnoreCase(String value, String prefix) {
        if (prefix.isEmpty()) {
            return true;
        }
        return value.length() >= prefix.length()
            && value.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    private static Suggestion suggestion(StringRange range, String text, String tooltip) {
        if (tooltip != null && !tooltip.isBlank()) {
            return new Suggestion(range, text, new LiteralMessage(tooltip));
        }
        return new Suggestion(range, text);
    }

    private static final class CandidateCollector {
        private int start;
        private final int end;
        private String prefix;
        private final Map<String, Suggestion> deduped = new LinkedHashMap<>();

        CandidateCollector(int start, int end, String prefix) {
            this.start = start;
            this.end = end;
            this.prefix = prefix;
        }

        void shiftStart(int offset) {
            this.start += offset;
            this.prefix = this.prefix.substring(offset);
        }

        String currentPrefix() {
            return prefix;
        }

        void add(String candidate, String tooltip) {
            if (candidate == null || candidate.isEmpty()) {
                return;
            }
            if (!startsWithIgnoreCase(candidate, prefix)) {
                return;
            }
            String key = candidate.toLowerCase(Locale.ROOT);
            deduped.putIfAbsent(key, suggestion(StringRange.between(start, end), candidate, tooltip));
        }

        void addAll(List<String> candidates) {
            for (String c : candidates) {
                add(c, null);
            }
        }

        void addRegistryIds(List<String> ids) {
            boolean includeNamespace = prefix.contains(":");
            for (String id : ids) {
                if (id == null || id.isEmpty()) {
                    continue;
                }
                if (includeNamespace) {
                    add(id, null);
                } else {
                    String shortName = id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
                    add(shortName, null);
                }
            }
        }

        List<Suggestion> build() {
            return new ArrayList<>(deduped.values());
        }
    }
}
