package com.arematics.advancedchat.platform;

import com.arematics.advancedchat.api.platform.NativeHandle;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The parts of a style the text model does not know: click, hover, insertion, font and shadow. */
record NativeStyle(@NotNull Style style) implements NativeHandle {

    @Override
    public @Nullable String symbol() {
        if (style.getFont() instanceof FontDescription.PlayerSprite) return "player";
        if (!(style.getFont() instanceof FontDescription.AtlasSprite atlasSprite)) return null;

        Identifier sprite = atlasSprite.spriteId();
        boolean vanilla = sprite.getNamespace().equals(Identifier.DEFAULT_NAMESPACE);
        return vanilla ? sprite.getPath() : sprite.toString();
    }

}
