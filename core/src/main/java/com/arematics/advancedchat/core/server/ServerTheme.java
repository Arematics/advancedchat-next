package com.arematics.advancedchat.core.server;

import java.util.Base64;
import com.arematics.advancedchat.api.config.SettingType;
import com.arematics.advancedchat.api.ui.Picture;
import com.arematics.advancedchat.api.ui.UiTheme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Own colors and logo of a server, as it sends them. Missing parts look as usual.
 *
 * @param accent like {@code #FFAA00}, also the other colors
 * @param logo   PNG as Base64
 */
public record ServerTheme(
        @Nullable String accent,
        @Nullable String background,
        @Nullable String border,
        @Nullable String logo
) {

    private static final SettingType.Color COLOR = new SettingType.Color();

    /** @throws IllegalArgumentException if a color or the logo is not valid */
    public ServerTheme {
        create(accent, background, border, logo);
    }

    public boolean hasColors() {
        return accent != null || background != null || border != null;
    }

    /** @param showLogo only true if the player has agreed to this logo */
    public @NotNull UiTheme toUi(boolean showLogo) {
        return create(accent, background, border, showLogo ? logo : null);
    }

    private static UiTheme create(String accent, String background, String border, String logo) {
        return new UiTheme(
                accent == null ? UiTheme.DEFAULT.accent() : COLOR.parse(accent),
                background == null ? UiTheme.DEFAULT.background() : COLOR.parse(background),
                border == null ? null : COLOR.parse(border),
                logo == null ? null : new Picture(Base64.getDecoder().decode(logo))
        );
    }

}
