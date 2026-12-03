package io.github.leeeet.youtuberevanced.patches.youtube.video.quality

import app.revanced.patcher.extensions.addInstruction
import app.revanced.patcher.extensions.getInstruction
import app.revanced.patcher.immutableClassDef
import app.revanced.patcher.patch.bytecodePatch
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResources
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResourcesPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.ListPreference
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.SwitchPreference
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.playertype.playerTypeHookPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.settingsPatch
import io.github.leeeet.youtuberevanced.patches.youtube.shared.videoQualityChangedMethodMatch
import io.github.leeeet.youtuberevanced.patches.youtube.video.information.onCreateHook
import io.github.leeeet.youtuberevanced.patches.youtube.video.information.videoInformationPatch
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction

private const val EXTENSION_CLASS_DESCRIPTOR =
    "Lapp/revanced/extension/youtube/patches/playback/quality/RememberVideoQualityPatch;"

val rememberVideoQualityPatch = bytecodePatch {
    dependsOn(
        sharedExtensionPatch,
        videoInformationPatch,
        playerTypeHookPatch,
        settingsPatch,
        addResourcesPatch,
    )

    apply {
        addResources("youtube", "video.quality.rememberVideoQualityPatch")

        settingsMenuVideoQualityGroup.addAll(
            listOf(
                ListPreference(
                    key = "revanced_video_quality_default_mobile",
                    entriesKey = "revanced_video_quality_default_entries",
                    entryValuesKey = "revanced_video_quality_default_entry_values",
                ),
                ListPreference(
                    key = "revanced_video_quality_default_wifi",
                    entriesKey = "revanced_video_quality_default_entries",
                    entryValuesKey = "revanced_video_quality_default_entry_values",
                ),
                SwitchPreference("revanced_remember_video_quality_last_selected"),

                ListPreference(
                    key = "revanced_shorts_quality_default_mobile",
                    entriesKey = "revanced_shorts_quality_default_entries",
                    entryValuesKey = "revanced_shorts_quality_default_entry_values",
                ),
                ListPreference(
                    key = "revanced_shorts_quality_default_wifi",
                    entriesKey = "revanced_shorts_quality_default_entries",
                    entryValuesKey = "revanced_shorts_quality_default_entry_values",
                ),
                SwitchPreference("revanced_remember_shorts_quality_last_selected"),
                SwitchPreference("revanced_remember_video_quality_last_selected_toast"),
            ),
        )

        onCreateHook(EXTENSION_CLASS_DESCRIPTOR, "newVideoStarted")

        // Inject a call to remember the selected quality for Shorts.
        videoQualityItemOnClickParentMethod.immutableClassDef.getVideoQualityItemOnClickMethod().addInstruction(
            0,
            "invoke-static { p3 }, $EXTENSION_CLASS_DESCRIPTOR->userChangedShortsQuality(I)V",
        )

        // Inject a call to remember the user selected quality for regular videos.
        videoQualityChangedMethodMatch.let { match ->
            val index = match[-1]
            val register = match.method.getInstruction<TwoRegisterInstruction>(index).registerA

            match.method.addInstruction(
                index + 1,
                "invoke-static { v$register }, $EXTENSION_CLASS_DESCRIPTOR->userChangedQuality(I)V",
            )
        }
    }
}
