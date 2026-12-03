package io.github.leeeet.youtuberevanced.patches.youtube.misc.audiofocus

import app.revanced.patcher.extensions.ExternalLabel
import app.revanced.patcher.extensions.addInstructions
import app.revanced.patcher.extensions.addInstructionsWithLabels
import app.revanced.patcher.extensions.getInstruction
import app.revanced.patcher.patch.bytecodePatch
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResources
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResourcesPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.SwitchPreference
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.settingsPatch

private const val EXTENSION_CLASS_DESCRIPTOR = "Lapp/revanced/extension/youtube/patches/PauseOnAudioInterruptPatch;"

val pauseOnAudioInterruptPatch = bytecodePatch(
    name = "Pause on audio interrupt",
    description = "Adds an option to pause playback instead of lowering volume when other audio plays.",
) {
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        addResourcesPatch,
    )

    compatibleWith(
        "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        ),
    )

    apply {
        addResources("youtube", "misc.audiofocus.pauseOnAudioInterruptPatch")

        PreferenceScreen.MISC.addPreferences(
            SwitchPreference("revanced_pause_on_audio_interrupt"),
        )

        // Hook the builder method that creates AudioFocusRequest.
        // At the start, set the willPauseWhenDucked field (b) to true if setting is enabled.
        val builderClass = audioFocusRequestBuilderMethod.definingClass

        audioFocusRequestBuilderMethod.addInstructionsWithLabels(
            0,
            """
                invoke-static {}, $EXTENSION_CLASS_DESCRIPTOR->shouldPauseOnAudioInterrupt()Z
                move-result v0
                if-eqz v0, :skip_override
                const/4 v0, 0x1
                iput-boolean v0, p0, $builderClass->b:Z
            """,
            ExternalLabel("skip_override", audioFocusRequestBuilderMethod.getInstruction(0)),
        )

        // Also hook the audio focus change listener as a backup.
        audioFocusChangeListenerMethod.addInstructions(
            0,
            """
                invoke-static/range { p1 .. p1 }, $EXTENSION_CLASS_DESCRIPTOR->overrideAudioFocusChange(I)I
                move-result p1
            """,
        )
    }
}
