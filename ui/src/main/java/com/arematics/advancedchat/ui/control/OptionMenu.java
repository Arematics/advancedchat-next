package com.arematics.advancedchat.ui.control;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import com.arematics.advancedchat.api.text.ChatText;
import com.arematics.advancedchat.api.ui.UiNode.Direction;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.Flow;
import com.arematics.advancedchat.ui.Insets;
import com.arematics.advancedchat.ui.Length;
import com.arematics.advancedchat.ui.Scroll;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The list of a {@link ChoiceButton}. Scrolls if there are many options. */
public class OptionMenu extends Flow {

    private static final int VISIBLE_OPTIONS = 5;
    private static final int PADDING = 2;

    /** @param stars marks and unmarks favorites in front of the options, or null if there are none */
    public OptionMenu(
            @NotNull Theme theme,
            @NotNull List<String> options,
            @NotNull String selected,
            @Nullable Stars stars,
            @NotNull Consumer<String> onChoose
    ) {
        super(Direction.COLUMN, Length.content(), Length.content(), 0);
        setPadding(Insets.all(PADDING));
        setBackground(theme.menu());

        int textWidth = options.stream().map(ChatText::of).mapToInt(theme.font()::width).max().orElse(0);
        boolean scrolls = options.size() > VISIBLE_OPTIONS;
        Flow list = scrolls ? new Flow(Direction.COLUMN, Length.content(), Length.content(), 0) : this;
        int optionHeight = theme.font().lineHeight() + Option.PADDING.vertical();
        for (String name : options) {
            Option option = new Option(theme, name, name.equals(selected), textWidth, () -> onChoose.accept(name));
            list.add(stars == null ? option : withStar(theme, optionHeight, stars, name, option));
        }
        if (!scrolls) return;

        list.setPadding(Insets.right(Theme.SCROLLBAR_WIDTH));
        add(new Scroll(
                Direction.COLUMN, Length.content(), Length.fixed(VISIBLE_OPTIONS * optionHeight), list,
                Theme.SCROLLBAR_WIDTH, theme.scrollbar()
        ));
    }

    private static Element withStar(Theme theme, int size, Stars stars, String name, Option option) {
        Star star = new Star(theme, size, stars.isMarked.test(name), () -> stars.onPress.accept(name));
        star.setId(stars.id + ":" + name);
        return new Flow(Direction.ROW, Length.content(), Length.content(), 0).add(star).add(option);
    }

    public record Stars(@NotNull String id, @NotNull Predicate<String> isMarked, @NotNull Consumer<String> onPress) {

    }

}
