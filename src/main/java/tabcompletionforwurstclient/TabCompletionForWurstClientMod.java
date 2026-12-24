package tabcompletionforwurstclient;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TabCompletionForWurstClientMod implements ClientModInitializer {
    public static final String MOD_ID = "tab_completion_for_wurst_client";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("Tab Completion for Wurst Client initialized.");
    }
}
