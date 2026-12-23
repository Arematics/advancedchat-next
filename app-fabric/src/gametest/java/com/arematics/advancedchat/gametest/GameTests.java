package com.arematics.advancedchat.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Chooses what runs. Never touches the mod itself, since it can be an older one here. */
public class GameTests implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        if (System.getProperty("advancedchat.test.servers") == null) {
            new AdapterTest().runTest(context);
        } else {
            new RealServersTest(context).run();
        }
    }

}
