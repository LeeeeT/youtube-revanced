package io.github.leeeet.youtuberevanced.patches.youtube.layout.player.fullscreen

import app.revanced.patcher.extensions.InstructionExtensions.addInstruction
import app.revanced.patcher.patch.bytecodePatch
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResources
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResourcesPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.ListPreference
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.playercontrols.playerControlsPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.playertype.playerTypeHookPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.settingsPatch
import io.github.leeeet.youtuberevanced.patches.youtube.video.information.playerStatusMethod
import io.github.leeeet.youtuberevanced.patches.youtube.video.information.videoInformationPatch
import io.github.leeeet.youtuberevanced.util.indexOfFirstInstructionOrThrow
import com.android.tools.smali.dexlib2.Opcode

@Suppress("unused")
val exitFullscreenPatch = bytecodePatch(
    name = "Exit fullscreen",
    description = "Adds options to automatically exit fullscreen mode when a video reaches the end.",
) {
    compatibleWith(
        "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        ),
    )

    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        addResourcesPatch,
        playerTypeHookPatch,
        playerControlsPatch,
        videoInformationPatch,
    )

    // Cannot declare as top level since this patch is in the same package as
    // other patches that declare same constant name with internal visibility.
    @Suppress("LocalVariableName")
    val EXTENSION_CLASS_DESCRIPTOR =
        "Lapp/revanced/extension/youtube/patches/ExitFullscreenPatch;"

    apply {
        addResources("youtube", "layout.player.fullscreen.exitFullscreenPatch")

        PreferenceScreen.PLAYER.addPreferences(
            ListPreference("revanced_exit_fullscreen"),
        )

        playerStatusMethod.apply {
            // +1 to ensure inserted after the loop logic added by the "Loop video" patch.
            val insertIndex = indexOfFirstInstructionOrThrow(Opcode.SGET_OBJECT) + 1

            addInstruction(
                insertIndex,
                "invoke-static/range { p1 .. p1 }, " +
                        "$EXTENSION_CLASS_DESCRIPTOR->endOfVideoReached(Ljava/lang/Enum;)V",
                )
        }
    }
}
