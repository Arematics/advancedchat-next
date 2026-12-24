package com.arematics.advancedchat.core.profile;

import java.util.function.Consumer;
import com.arematics.advancedchat.api.platform.ClientActions;
import com.arematics.advancedchat.api.platform.FileChooser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ProfileSharing {

    private static final int MAX_BYTES_PER_CHARACTER = 3;

    private final Profiles profiles;
    private final ClientActions actions;
    private final FileChooser files;
    private final Runnable saveSettings;

    /** @param saveSettings called before another profile is used, so the current one keeps its latest changes */
    public ProfileSharing(
            @NotNull Profiles profiles,
            @NotNull ClientActions actions,
            @NotNull FileChooser files,
            @NotNull Runnable saveSettings
    ) {
        this.profiles = profiles;
        this.actions = actions;
        this.files = files;
        this.saveSettings = saveSettings;
    }

    void copy(@NotNull String name) {
        actions.copyToClipboard(SharedProfile.write(profiles.active(), name));
    }

    boolean paste(@NotNull String unnamed) {
        return load(actions.clipboard(), unnamed);
    }

    void chooseFile(@NotNull String unnamed, @NotNull Consumer<Boolean> onLoaded) {
        files.chooseJson(
                SharedProfile.MAX_LENGTH * MAX_BYTES_PER_CHARACTER,
                content -> onLoaded.accept(load(content, unnamed))
        );
    }

    private boolean load(@Nullable String content, String unnamed) {
        if (content == null) return false;

        Profile loaded;
        try {
            loaded = SharedProfile.read(content, unnamed);
        } catch (IllegalArgumentException exception) {
            return false;
        }
        saveSettings.run();
        profiles.load(loaded);
        return true;
    }

}
