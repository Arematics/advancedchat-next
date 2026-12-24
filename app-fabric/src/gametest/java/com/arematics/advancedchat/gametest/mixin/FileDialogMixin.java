package com.arematics.advancedchat.gametest.mixin;

import com.arematics.advancedchat.gametest.ChosenFile;
import com.arematics.advancedchat.platform.SystemFileChooser;
import org.lwjgl.sdl.SDL_DialogFileCallbackI;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = SystemFileChooser.class, remap = false)
public class FileDialogMixin {

    @Redirect(method = "open", at = @At(
            value = "INVOKE",
            target = "Lorg/lwjgl/sdl/SDLDialog;SDL_ShowOpenFileDialog(Lorg/lwjgl/sdl/SDL_DialogFileCallbackI;JJ"
                     + "Lorg/lwjgl/sdl/SDL_DialogFileFilter$Buffer;Ljava/lang/CharSequence;Z)V"
    ))
    private void advancedchat$answer(
            SDL_DialogFileCallbackI callback,
            long userdata,
            long window,
            SDL_DialogFileFilter.Buffer filters,
            CharSequence folder,
            boolean many
    ) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long files = stack.pointers(stack.UTF8(ChosenFile.take().toString())).address();
            callback.invoke(userdata, files, 0);
        }
    }

}
