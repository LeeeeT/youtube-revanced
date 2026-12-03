package io.github.leeeet.youtuberevanced.patches.youtube.misc.privacy

import io.github.leeeet.youtuberevanced.patches.shared.misc.privacy.sanitizeSharingLinksPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.settingsPatch

@Suppress("unused")
val sanitizeSharingLinksPatch = sanitizeSharingLinksPatch(
    block = {
        dependsOn(
            sharedExtensionPatch,
            settingsPatch,
        )

        compatibleWith(
            "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        )
        )
    },
    preferenceScreen = PreferenceScreen.MISC
)
