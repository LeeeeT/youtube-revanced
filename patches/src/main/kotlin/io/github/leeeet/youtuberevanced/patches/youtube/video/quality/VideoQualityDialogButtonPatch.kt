package io.github.leeeet.youtuberevanced.patches.youtube.video.quality

import app.revanced.patcher.patch.bytecodePatch
import app.revanced.patcher.patch.resourcePatch
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResources
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResourcesPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.SwitchPreference
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.playercontrols.*
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.settingsPatch
import io.github.leeeet.youtuberevanced.util.ResourceGroup
import io.github.leeeet.youtuberevanced.util.copyResources

private val videoQualityButtonResourcePatch = resourcePatch {
    dependsOn(playerControlsPatch)

    apply {
        copyResources(
            "qualitybutton",
            ResourceGroup(
                "drawable",
                "revanced_video_quality_dialog_button_rectangle.xml",
            ),
        )

        addBottomControl("qualitybutton")
    }
}

private const val QUALITY_BUTTON_CLASS_DESCRIPTOR =
    "Lapp/revanced/extension/youtube/videoplayer/VideoQualityDialogButton;"

val videoQualityDialogButtonPatch = bytecodePatch(
    description = "Adds the option to display video quality dialog button in the video player.",
) {
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        addResourcesPatch,
        rememberVideoQualityPatch,
        videoQualityButtonResourcePatch,
        playerControlsPatch,
    )

    apply {
        addResources("youtube", "video.quality.button.videoQualityDialogButtonPatch")

        PreferenceScreen.PLAYER.addPreferences(
            SwitchPreference("revanced_video_quality_dialog_button"),
        )

        initializeBottomControl(QUALITY_BUTTON_CLASS_DESCRIPTOR)
        injectVisibilityCheckCall(QUALITY_BUTTON_CLASS_DESCRIPTOR)
    }
}
