package io.github.leeeet.youtuberevanced.patches.youtube.video.speed

import app.revanced.patcher.patch.bytecodePatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.BasePreference
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.PreferenceCategory
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import io.github.leeeet.youtuberevanced.patches.youtube.video.speed.button.playbackSpeedButtonPatch
import io.github.leeeet.youtuberevanced.patches.youtube.video.speed.custom.customPlaybackSpeedPatch
import io.github.leeeet.youtuberevanced.patches.youtube.video.speed.remember.rememberPlaybackSpeedPatch

/**
 * Speed menu settings. Used to organize all speed related settings together.
 */
internal val settingsMenuVideoSpeedGroup = mutableSetOf<BasePreference>()

@Suppress("unused")
val playbackSpeedPatch = bytecodePatch(
    name = "Playback speed",
    description = "Adds options to customize available playback speeds, set a default playback speed, " +
            "and show a speed dialog button in the video player.",
) {
    dependsOn(
        customPlaybackSpeedPatch,
        rememberPlaybackSpeedPatch,
        playbackSpeedButtonPatch,
    )

    compatibleWith(
        "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        )
    )

    apply {
        PreferenceScreen.VIDEO.addPreferences(
            PreferenceCategory(
                key = "revanced_zz_video_key", // Dummy key to force the speed settings last.
                titleKey = null,
                sorting = Sorting.UNSORTED,
                tag = "app.revanced.extension.shared.settings.preference.NoTitlePreferenceCategory",
                preferences = settingsMenuVideoSpeedGroup
            )
        )
    }
}
