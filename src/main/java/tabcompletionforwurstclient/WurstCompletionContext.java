package tabcompletionforwurstclient;

import java.awt.Color;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.StreamSupport;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.wurstclient.Feature;
import net.wurstclient.WurstClient;
import net.wurstclient.command.Command;
import net.wurstclient.hack.Hack;
import net.wurstclient.keybinds.Keybind;
import net.wurstclient.settings.BlockListSetting;
import net.wurstclient.settings.BlockSetting;
import net.wurstclient.settings.CheckboxSetting;
import net.wurstclient.settings.ColorSetting;
import net.wurstclient.settings.EnumSetting;
import net.wurstclient.settings.ItemListSetting;
import net.wurstclient.settings.Setting;
import net.wurstclient.settings.SliderSetting;

public enum WurstCompletionContext implements CompletionContext {
    INSTANCE;

    @Override
    public List<CommandInfo> getCommands() {
        WurstClient wurst = WurstClient.INSTANCE;
        if (wurst.getCmds() == null) {
            return List.of();
        }
        return wurst.getCmds().getAllCmds().stream()
            .map(WurstCompletionContext::toCommandInfo)
            .sorted(Comparator.comparing(CommandInfo::nameWithoutDot, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    @Override
    public Optional<CommandInfo> findCommand(String nameWithoutDot) {
        WurstClient wurst = WurstClient.INSTANCE;
        if (wurst.getCmds() == null || nameWithoutDot == null || nameWithoutDot.isEmpty()) {
            return Optional.empty();
        }
        Command cmd = wurst.getCmds().getCmdByName(nameWithoutDot);
        return cmd == null ? Optional.empty() : Optional.of(toCommandInfo(cmd));
    }

    @Override
    public List<FeatureInfo> getFeatures() {
        WurstClient wurst = WurstClient.INSTANCE;
        if (wurst.getNavigator() == null) {
            return List.of();
        }
        return wurst.getNavigator().getList().stream()
            .map(WurstCompletionContext::toFeatureInfo)
            .sorted(Comparator.comparing(FeatureInfo::name, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    @Override
    public Optional<FeatureInfo> findFeature(String name) {
        WurstClient wurst = WurstClient.INSTANCE;
        if (wurst.getNavigator() == null || name == null || name.isEmpty()) {
            return Optional.empty();
        }
        for (Feature f : wurst.getNavigator().getList()) {
            if (name.equalsIgnoreCase(f.getName())) {
                return Optional.of(toFeatureInfo(f));
            }
        }
        return Optional.empty();
    }

    @Override
    public List<String> getHackNames() {
        WurstClient wurst = WurstClient.INSTANCE;
        if (wurst.getHax() == null) {
            return List.of();
        }
        return wurst.getHax().getAllHax().stream()
            .map(Hack::getName)
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
    }

    @Override
    public List<String> getOnlinePlayers() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return List.of();
        }
        ClientPacketListener connection = mc.getConnection();
        if (connection == null) {
            return List.of();
        }
        Set<String> names = new LinkedHashSet<>();
        for (PlayerInfo info : connection.getOnlinePlayers()) {
            if (info.getProfile() != null && info.getProfile().name() != null && !info.getProfile().name().isBlank()) {
                names.add(info.getProfile().name());
            }
        }
        return names.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    @Override
    public List<String> getNearbyEntityNames() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null) {
            return List.of();
        }
        Set<String> names = new LinkedHashSet<>(getOnlinePlayers());
        for (Entity entity : StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).toList()) {
            if (entity == mc.player) {
                continue;
            }
            String entityName = entity.getName().getString();
            if (entityName != null && !entityName.isBlank() && !entityName.contains(" ")) {
                names.add(entityName);
            }
        }
        return names.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    @Override
    public Optional<BlockPosHint> getPlayerBlockPos() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) {
            return Optional.empty();
        }
        BlockPos pos = mc.player.blockPosition();
        return Optional.of(new BlockPosHint(pos.getX(), pos.getY(), pos.getZ()));
    }

    @Override
    public Optional<BlockPosHint> getTargetedBlockPos() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return Optional.empty();
        }
        BlockPos pos = hit.getBlockPos();
        return Optional.of(new BlockPosHint(pos.getX(), pos.getY(), pos.getZ()));
    }

    @Override
    public List<String> getFriendNames() {
        WurstClient wurst = WurstClient.INSTANCE;
        if (wurst.getFriends() == null) {
            return List.of();
        }
        return wurst.getFriends().toList().stream()
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
    }

    @Override
    public List<String> getBoundKeys() {
        WurstClient wurst = WurstClient.INSTANCE;
        if (wurst.getKeybinds() == null) {
            return List.of();
        }
        Set<String> keys = new LinkedHashSet<>();
        for (Keybind kb : wurst.getKeybinds().getAllKeybinds()) {
            String raw = kb.getKey();
            if (raw != null && !raw.isEmpty()) {
                keys.add(raw.replace("key.keyboard.", ""));
            }
        }
        return new ArrayList<>(keys);
    }

    @Override
    public List<String> getKeybindProfiles() {
        WurstClient wurst = WurstClient.INSTANCE;
        if (wurst.getKeybinds() == null) {
            return List.of();
        }
        return extractFileNames(wurst.getKeybinds().listProfiles());
    }

    @Override
    public List<String> getEnabledHaxProfiles() {
        WurstClient wurst = WurstClient.INSTANCE;
        if (wurst.getHax() == null) {
            return List.of();
        }
        return extractFileNames(wurst.getHax().listProfiles());
    }

    @Override
    public List<String> getSettingsProfiles() {
        WurstClient wurst = WurstClient.INSTANCE;
        return extractFileNames(wurst.listSettingsProfiles());
    }

    @Override
    public List<String> getTooManyHaxProfiles() {
        WurstClient wurst = WurstClient.INSTANCE;
        if (wurst.getHax() == null || wurst.getHax().tooManyHaxHack == null) {
            return List.of();
        }
        return extractFileNames(wurst.getHax().tooManyHaxHack.listProfiles());
    }

    @Override
    public List<String> getBlockedFeatureNames() {
        WurstClient wurst = WurstClient.INSTANCE;
        if (wurst.getHax() == null || wurst.getHax().tooManyHaxHack == null) {
            return List.of();
        }
        return wurst.getHax().tooManyHaxHack.getBlockedFeatures().stream()
            .map(Feature::getName)
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
    }

    @Override
    public List<String> getXrayOres() {
        WurstClient wurst = WurstClient.INSTANCE;
        if (wurst.getHax() == null || wurst.getHax().xRayHack == null) {
            return List.of();
        }
        Setting ores = wurst.getHax().xRayHack.getSettings().get("ores");
        if (ores instanceof BlockListSetting blockList) {
            return blockList.getBlockNames();
        }
        return List.of();
    }

    @Override
    public List<String> getBlockIds() {
        return toRegistryIds(BuiltInRegistries.BLOCK.keySet());
    }

    @Override
    public List<String> getItemIds() {
        return toRegistryIds(BuiltInRegistries.ITEM.keySet());
    }

    @Override
    public List<String> getMobEffectIds() {
        return toRegistryIds(BuiltInRegistries.MOB_EFFECT.keySet());
    }

    @Override
    public List<String> getDataComponentTypeIds() {
        return toRegistryIds(BuiltInRegistries.DATA_COMPONENT_TYPE.keySet());
    }

    private static List<String> toRegistryIds(Collection<Identifier> keys) {
        return keys.stream()
            .map(Identifier::toString)
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
    }

    private static List<String> extractFileNames(List<Path> paths) {
        if (paths == null) {
            return List.of();
        }
        return paths.stream()
            .map(p -> p.getFileName().toString())
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
    }

    public static CommandInfo toCommandInfo(Command cmd) {
        String rawName = cmd.getName();
        String withoutDot = rawName.startsWith(".") ? rawName.substring(1) : rawName;
        String desc = cmd.getDescription();
        String firstLine = desc == null ? "" : desc.split("\n", 2)[0].trim();
        List<String> syntax = cmd.getSyntax() == null ? List.of() : List.of(cmd.getSyntax());
        return new CommandInfo(withoutDot, firstLine, syntax);
    }

    public static FeatureInfo toFeatureInfo(Feature feature) {
        List<SettingInfo> settings = new ArrayList<>();
        for (Setting setting : feature.getSettings().values()) {
            settings.add(toSettingInfo(setting));
        }
        settings.sort(Comparator.comparing(SettingInfo::cliName, String.CASE_INSENSITIVE_ORDER));
        return new FeatureInfo(feature.getName(), feature instanceof Hack, settings);
    }

    public static SettingInfo toSettingInfo(Setting setting) {
        String name = setting.getName();
        String cliName = name.replace(' ', '_');
        if (setting instanceof CheckboxSetting checkbox) {
            return new SettingInfo(
                name, cliName, SettingKind.CHECKBOX, List.of(), List.of(),
                checkbox.isChecked() ? "on" : "off", null, null, null
            );
        }
        if (setting instanceof EnumSetting<?> enumSetting) {
            List<String> values = new ArrayList<>();
            for (Enum<?> value : enumSetting.getValues()) {
                values.add(value.toString().replace(' ', '_'));
            }
            String current = enumSetting.getSelected() == null
                ? null
                : enumSetting.getSelected().toString().replace(' ', '_');
            return new SettingInfo(
                name, cliName, SettingKind.ENUM, values, List.of(),
                current, null, null, null
            );
        }
        if (setting instanceof SliderSetting slider) {
            return new SettingInfo(
                name, cliName, SettingKind.SLIDER, List.of(), List.of(),
                formatNumber(slider.getValue()),
                formatNumber(slider.getDefaultValue()),
                formatNumber(slider.getMinimum()),
                formatNumber(slider.getMaximum())
            );
        }
        if (setting instanceof BlockSetting) {
            return new SettingInfo(name, cliName, SettingKind.BLOCK, List.of(), List.of(), null, null, null, null);
        }
        if (setting instanceof BlockListSetting blockList) {
            return new SettingInfo(name, cliName, SettingKind.BLOCK_LIST, List.of(), blockList.getBlockNames(), null, null, null, null);
        }
        if (setting instanceof ItemListSetting itemList) {
            return new SettingInfo(name, cliName, SettingKind.ITEM_LIST, List.of(), itemList.getItemNames(), null, null, null, null);
        }
        if (setting instanceof ColorSetting colorSetting) {
            Color c = colorSetting.getColor();
            String hex = String.format(Locale.ROOT, "#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
            return new SettingInfo(name, cliName, SettingKind.COLOR, List.of(), List.of(), hex, null, null, null);
        }
        return new SettingInfo(name, cliName, SettingKind.OTHER, List.of(), List.of(), null, null, null, null);
    }

    private static String formatNumber(double value) {
        if (Math.floor(value) == value && !Double.isInfinite(value)) {
            return Long.toString((long) value);
        }
        String formatted = String.format(Locale.ROOT, "%.2f", value);
        while (formatted.contains(".") && (formatted.endsWith("0") || formatted.endsWith("."))) {
            formatted = formatted.substring(0, formatted.length() - 1);
        }
        return formatted;
    }
}
