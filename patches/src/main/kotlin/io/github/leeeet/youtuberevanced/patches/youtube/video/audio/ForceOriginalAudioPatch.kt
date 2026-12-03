package io.github.leeeet.youtuberevanced.patches.youtube.video.audio

import app.revanced.patcher.patch.BytecodePatchContext
import io.github.leeeet.youtuberevanced.patches.shared.misc.audio.forceOriginalAudioPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.settingsPatch
import io.github.leeeet.youtuberevanced.patches.youtube.shared.mainActivityOnCreateMethod

@Suppress("unused")
val forceOriginalAudioPatch = forceOriginalAudioPatch(
    block = {
        dependsOn(
            sharedExtensionPatch,
            settingsPatch,
        )

        compatibleWith(
            "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        ),
        )
    },
    fixUseLocalizedAudioTrackFlag = { false },
    getMainActivityOnCreateMethod = BytecodePatchContext::mainActivityOnCreateMethod::get,
    subclassExtensionClassDescriptor = "Lapp/revanced/extension/youtube/patches/ForceOriginalAudioPatch;",
    preferenceScreen = PreferenceScreen.VIDEO,
)
