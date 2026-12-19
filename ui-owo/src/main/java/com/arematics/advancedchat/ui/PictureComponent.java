package com.arematics.advancedchat.ui;

import com.arematics.advancedchat.api.ui.Picture;
import io.wispforest.owo.ui.base.BaseUIComponent;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import io.wispforest.owo.ui.core.Sizing;
import org.jetbrains.annotations.NotNull;

class PictureComponent extends BaseUIComponent {

    private final Theme theme;
    private final Picture picture;

    PictureComponent(@NotNull Theme theme, @NotNull Picture picture, int width, int height) {
        this.theme = theme;
        this.picture = picture;
        sizing(Sizing.fixed(width), Sizing.fixed(height));
    }

    @Override
    public void draw(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
        theme.canvases().apply(graphics).picture(picture, x, y, width, height);
    }

}
