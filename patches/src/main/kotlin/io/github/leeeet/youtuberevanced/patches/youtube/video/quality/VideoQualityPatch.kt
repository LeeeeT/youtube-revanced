package io.github.leeeet.youtuberevanced.patches.youtube.video.quality

import app.revanced.patcher.patch.bytecodePatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.BasePreference
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.PreferenceCategory
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen

/**
 * Video quality settings. Used to organize all speed related settings together.
 */
internal val settingsMenuVideoQualityGroup = mutableSetOf<BasePreference>()

@Suppress("unused")
val videoQualityPatch = bytecodePatch(
    name = "Video quality",
    description = "Adds options to set default video qualities and always use the advanced video quality menu.",
) {
    dependsOn(
        rememberVideoQualityPatch,
        advancedVideoQualityMenuPatch,
        hidePremiumVideoQualityPatch,
        videoQualityDialogButtonPatch,
    )

    compatibleWith(
        "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        ),
    )

    apply {
        PreferenceScreen.VIDEO.addPreferences(
            // Keep the preferences organized together.
            PreferenceCategory(
                key = "revanced_01_video_key", // Dummy key to force the quality preferences first.
                titleKey = null,
                sorting = Sorting.UNSORTED,
                tag = "app.revanced.extension.shared.settings.preference.NoTitlePreferenceCategory",
                preferences = settingsMenuVideoQualityGroup,
            ),
        )
    }
}
