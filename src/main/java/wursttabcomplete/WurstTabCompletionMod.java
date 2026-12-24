package wursttabcomplete;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WurstTabCompletionMod implements ClientModInitializer {
    public static final String MOD_ID = "wurst_tab_completion";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("Wurst Client Tab Completion addon initialized.");
    }
}
