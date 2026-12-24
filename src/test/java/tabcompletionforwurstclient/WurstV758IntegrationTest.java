package tabcompletionforwurstclient;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

import net.minecraft.client.gui.components.CommandSuggestions;
import net.wurstclient.command.CmdList;
import net.wurstclient.command.Command;
import org.junit.jupiter.api.Test;

import tabcompletionforwurstclient.CompletionContext.CommandInfo;
import tabcompletionforwurstclient.TabCompletionEngine.CompletionResult;

import static org.junit.jupiter.api.Assertions.*;

final class WurstV758IntegrationTest {

    @Test
    void commandSuggestionsMixinTargetsExistOnMinecraft26_4() throws Exception {
        Class<?> cls = CommandSuggestions.class;

        // Verify methods shadowed/injected by CommandSuggestionsMixin
        Method updateCommandInfo = cls.getDeclaredMethod("updateCommandInfo");
        assertEquals(void.class, updateCommandInfo.getReturnType());

        Method showSuggestions = cls.getDeclaredMethod("showSuggestions", boolean.class);
        assertEquals(void.class, showSuggestions.getReturnType());

        Method getScreenX = cls.getDeclaredMethod("getScreenX", int.class, int.class);
        assertEquals(int.class, getScreenX.getReturnType());

        Method recomputeUsageBoxWidth = cls.getDeclaredMethod("recomputeUsageBoxWidth");
        assertEquals(void.class, recomputeUsageBoxWidth.getReturnType());

        // Verify all shadowed fields exist
        for (String fieldName : List.of(
            "minecraft", "input", "commandsOnly", "commandUsage",
            "commandUsagePosition", "commandUsageWidth", "currentParse",
            "pendingSuggestions", "suggestions", "currentParseIsCommand",
            "currentParseIsMessage", "allowSuggestions", "keepSuggestions"
        )) {
            Field f = cls.getDeclaredField(fieldName);
            assertNotNull(f, "Missing expected field on CommandSuggestions: " + fieldName);
        }
    }

    @Test
    void allRealWurstV758CommandsConvertAndCompleteCleanly() {
        CmdList cmdList = new CmdList();
        assertTrue(cmdList.countCmds() >= 50, "Expected at least 50 Wurst v7.58 commands, found " + cmdList.countCmds());

        List<CommandInfo> commandInfos = cmdList.getAllCmds().stream()
            .map(WurstCompletionContext::toCommandInfo)
            .toList();

        CompletionContext liveCmdOnlyContext = new CompletionContext() {
            @Override public List<CommandInfo> getCommands() { return commandInfos; }
            @Override public Optional<CommandInfo> findCommand(String nameWithoutDot) {
                Command c = cmdList.getCmdByName(nameWithoutDot);
                return c == null ? Optional.empty() : Optional.of(WurstCompletionContext.toCommandInfo(c));
            }
            @Override public List<FeatureInfo> getFeatures() { return List.of(); }
            @Override public Optional<FeatureInfo> findFeature(String name) { return Optional.empty(); }
            @Override public List<String> getHackNames() { return List.of(); }
            @Override public List<String> getOnlinePlayers() { return List.of(); }
            @Override public List<String> getNearbyEntityNames() { return List.of(); }
            @Override public Optional<BlockPosHint> getPlayerBlockPos() { return Optional.empty(); }
            @Override public Optional<BlockPosHint> getTargetedBlockPos() { return Optional.empty(); }
            @Override public List<String> getFriendNames() { return List.of(); }
            @Override public List<String> getBoundKeys() { return List.of(); }
            @Override public List<String> getKeybindProfiles() { return List.of(); }
            @Override public List<String> getEnabledHaxProfiles() { return List.of(); }
            @Override public List<String> getSettingsProfiles() { return List.of(); }
            @Override public List<String> getTooManyHaxProfiles() { return List.of(); }
            @Override public List<String> getBlockedFeatureNames() { return List.of(); }
            @Override public List<String> getXrayOres() { return List.of(); }
            @Override public List<String> getBlockIds() { return List.of(); }
            @Override public List<String> getItemIds() { return List.of(); }
            @Override public List<String> getMobEffectIds() { return List.of(); }
            @Override public List<String> getDataComponentTypeIds() { return List.of(); }
        };

        CompletionResult root = TabCompletionEngine.complete(liveCmdOnlyContext, ".", 1);
        assertEquals(cmdList.countCmds(), root.suggestions().getList().size());

        // Every single Wurst command must complete its own name and not throw when given trailing space
        for (CommandInfo info : commandInfos) {
            CompletionResult nameRes = TabCompletionEngine.complete(liveCmdOnlyContext, info.nameWithDot(), info.nameWithDot().length());
            assertTrue(
                nameRes.suggestions().getList().stream().anyMatch(s -> s.getText().equalsIgnoreCase(info.nameWithDot())),
                "Expected command self-completion for " + info.nameWithDot()
            );

            String withSpace = info.nameWithDot() + " ";
            assertDoesNotThrow(() -> TabCompletionEngine.complete(liveCmdOnlyContext, withSpace, withSpace.length()));
        }
    }
}
