package com.arematics.advancedchat.core;

import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.NativeHandle;

/** A client that only has a clipboard. */
public class FakeClipboard implements ClientActions {

    private String content = "something else";

    @Override
    public void sendChat(String message) {
    }

    @Override
    public void sendCommand(String command) {
    }

    @Override
    public void copyToClipboard(String text) {
        content = text;
    }

    @Override
    public String clipboard() {
        return content;
    }

    @Override
    public void performClick(NativeHandle handle) {
    }

}
