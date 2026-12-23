package com.arematics.advancedchat.platform;

import java.util.concurrent.atomic.AtomicReference;
import com.arematics.advancedchat.api.platform.Symbols;
import com.arematics.advancedchat.api.text.TextStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MinecraftSymbols implements Symbols {

    private final Minecraft minecraft;

    public MinecraftSymbols(@NotNull Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    @Override
    public @Nullable TextStyle find(@NotNull String name) {
        Identifier sprite = Identifier.tryParse(name);
        if (sprite == null) return null;

        AtomicReference<Identifier> found = new AtomicReference<>();
        minecraft.getAtlasManager().forEach((id, atlas) -> {
            if (found.get() == null && atlas.getSprite(sprite) != atlas.missingSprite()) found.set(id);
        });
        if (found.get() == null) return null;

        Style style = Style.EMPTY.withFont(new FontDescription.AtlasSprite(found.get(), sprite));
        return new TextStyle(null, false, false, false, false, false, new NativeStyle(style));
    }

}
