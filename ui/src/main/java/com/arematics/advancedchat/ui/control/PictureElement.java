package com.arematics.advancedchat.ui.control;

import com.arematics.advancedchat.api.ui.Picture;
import com.arematics.advancedchat.ui.Element;
import com.arematics.advancedchat.ui.Frame;
import com.arematics.advancedchat.ui.Length;
import org.jetbrains.annotations.NotNull;

public class PictureElement extends Element {

    private final Picture picture;

    public PictureElement(@NotNull Picture picture, int width, int height) {
        super(Length.fixed(width), Length.fixed(height));
        this.picture = picture;
    }

    @Override
    public void draw(@NotNull Frame frame) {
        frame.canvas().picture(picture, x(), y(), width(), height());
    }

}
