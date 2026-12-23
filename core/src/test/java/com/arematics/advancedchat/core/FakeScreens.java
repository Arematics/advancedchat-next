package com.arematics.advancedchat.core;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiTheme;
import com.arematics.advancedchat.api.ui.PanelPlace;
import com.arematics.advancedchat.api.ui.UiHandler;
import com.arematics.advancedchat.api.ui.UiNode;
import com.arematics.advancedchat.api.ui.UiScreens;
import com.arematics.advancedchat.api.ui.UiView;

/** Screens that open on top of each other like in the game, without drawing anything. */
public class FakeScreens implements UiScreens {

    private final Deque<View> open = new ArrayDeque<>();

    @Override
    public UiView open(ChatText title, UiNode root, UiHandler handler, UiTheme theme) {
        if (!open.isEmpty()) handler().onClose();
        View view = new View(root, handler);
        open.push(view);
        return view;
    }

    @Override
    public UiView openPanel(ChatText title, UiNode root, UiHandler handler, UiTheme theme, PanelPlace place) {
        return open(title, root, handler, theme);
    }

    public int depth() {
        return open.size();
    }

    /** @return handler of the screen in front */
    public UiHandler handler() {
        return Objects.requireNonNull(open.peek()).handler;
    }

    /** @return what the screen in front showed at first */
    public UiNode root() {
        return Objects.requireNonNull(open.peek()).root;
    }

    /** @return what was replaced last in each slot of the screen in front */
    public Map<String, UiNode> replaced() {
        return Objects.requireNonNull(open.peek()).replaced;
    }

    public void close() {
        open.pop().handler.onClose();
    }

    private class View implements UiView {

        private final Map<String, UiNode> replaced = new HashMap<>();
        private final UiNode root;
        private final UiHandler handler;

        private View(UiNode root, UiHandler handler) {
            this.root = root;
            this.handler = handler;
        }

        @Override
        public void replace(String slot, UiNode content) {
            replaced.put(slot, content);
        }

        @Override
        public void close() {
            FakeScreens.this.close();
        }

    }

}
