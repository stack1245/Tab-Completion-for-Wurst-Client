package tabcompletionforwurstclient.mixin;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.suggestion.Suggestions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.util.FormattedCharSequence;
import net.wurstclient.WurstClient;
import tabcompletionforwurstclient.TabCompletionEngine;
import tabcompletionforwurstclient.TabCompletionEngine.CompletionResult;
import tabcompletionforwurstclient.WurstCompletionContext;

@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private EditBox input;

    @Shadow
    @Final
    private boolean commandsOnly;

    @Shadow
    @Final
    private List<FormattedCharSequence> commandUsage;

    @Shadow
    private int commandUsagePosition;

    @Shadow
    private int commandUsageWidth;

    @Shadow
    private SuggestionBox.Result currentParse;

    @Shadow
    private CompletableFuture<Suggestions> pendingSuggestions;

    @Shadow
    private CommandSuggestions.SuggestionsList suggestions;

    @Shadow
    private boolean currentParseIsCommand;

    @Shadow
    private boolean currentParseIsMessage;

    @Shadow
    private boolean allowSuggestions;

    @Shadow
    private boolean keepSuggestions;

    @Shadow
    public abstract void showSuggestions(boolean narrateFirstSuggestion);

    @Shadow
    protected abstract int getScreenX(int startPos, int width);

    @Shadow
    protected abstract void recomputeUsageBoxWidth();

    @Inject(method = "updateCommandInfo()V", at = @At("HEAD"), cancellable = true)
    private void tabCompletionForWurstClient$onUpdateCommandInfo(CallbackInfo ci) {
        if (this.commandsOnly || !WurstClient.INSTANCE.isEnabled()) {
            return;
        }

        String value = this.input.getValue();
        if (!TabCompletionEngine.isWurstCommandInput(value)) {
            return;
        }

        this.currentParse = null;
        this.currentParseIsCommand = false;
        this.currentParseIsMessage = false;
        this.commandUsage.clear();

        if (this.keepSuggestions) {
            ci.cancel();
            return;
        }

        this.input.setSuggestion(null);
        this.suggestions = null;

        CompletionResult result = TabCompletionEngine.complete(
            WurstCompletionContext.INSTANCE,
            value,
            this.input.getCursorPosition()
        );

        this.pendingSuggestions = CompletableFuture.completedFuture(result.suggestions());

        for (String line : result.usageLines()) {
            this.commandUsage.add(FormattedCharSequence.forward(line, CommandSuggestions.USAGE_FORMAT));
        }
        this.recomputeUsageBoxWidth();
        if (!this.commandUsage.isEmpty()) {
            this.commandUsagePosition = this.getScreenX(result.usageStartIndex(), this.commandUsageWidth);
        } else {
            this.commandUsagePosition = 0;
        }

        if (!result.suggestions().isEmpty()
            && this.allowSuggestions
            && this.minecraft.options.autoSuggestions().get()) {
            this.showSuggestions(false);
        }

        ci.cancel();
    }
}
