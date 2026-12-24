package tabcompletionforwurstclient;

import java.util.List;
import java.util.Optional;

public interface CompletionContext {
    enum SettingKind {
        CHECKBOX,
        ENUM,
        SLIDER,
        BLOCK,
        BLOCK_LIST,
        ITEM_LIST,
        COLOR,
        OTHER
    }

    record CommandInfo(String nameWithoutDot, String shortDescription, List<String> syntaxLines) {
        public String nameWithDot() {
            return "." + nameWithoutDot;
        }
    }

    record SettingInfo(
        String name,
        String cliName,
        SettingKind kind,
        List<String> enumValues,
        List<String> listEntries,
        String currentValueHint,
        String defaultValueHint,
        String minValueHint,
        String maxValueHint
    ) {}

    record FeatureInfo(String name, boolean isHack, List<SettingInfo> settings) {}

    record BlockPosHint(int x, int y, int z) {}

    List<CommandInfo> getCommands();

    Optional<CommandInfo> findCommand(String nameWithoutDot);

    List<FeatureInfo> getFeatures();

    Optional<FeatureInfo> findFeature(String name);

    List<String> getHackNames();

    List<String> getOnlinePlayers();

    List<String> getNearbyEntityNames();

    Optional<BlockPosHint> getPlayerBlockPos();

    Optional<BlockPosHint> getTargetedBlockPos();

    List<String> getFriendNames();

    List<String> getBoundKeys();

    List<String> getKeybindProfiles();

    List<String> getEnabledHaxProfiles();

    List<String> getSettingsProfiles();

    List<String> getTooManyHaxProfiles();

    List<String> getBlockedFeatureNames();

    List<String> getXrayOres();

    List<String> getBlockIds();

    List<String> getItemIds();

    List<String> getMobEffectIds();

    List<String> getDataComponentTypeIds();
}
