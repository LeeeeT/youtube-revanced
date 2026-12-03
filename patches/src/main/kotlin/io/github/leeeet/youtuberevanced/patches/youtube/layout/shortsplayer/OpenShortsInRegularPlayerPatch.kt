package io.github.leeeet.youtuberevanced.patches.youtube.layout.shortsplayer

import io.github.leeeet.youtuberevanced.util.findFreeRegister
import io.github.leeeet.youtuberevanced.util.registersUsed
import app.revanced.patcher.extensions.ExternalLabel
import app.revanced.patcher.extensions.addInstruction
import app.revanced.patcher.extensions.addInstructions
import app.revanced.patcher.extensions.addInstructionsWithLabels
import app.revanced.patcher.extensions.getInstruction
import app.revanced.patcher.extensions.methodReference
import app.revanced.patcher.patch.bytecodePatch
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResources
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResourcesPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.mapping.resourceMappingPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.ListPreference
import io.github.leeeet.youtuberevanced.patches.youtube.layout.player.fullscreen.openVideosFullscreenHookPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.navigation.navigationBarHookPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.settingsPatch
import io.github.leeeet.youtuberevanced.patches.youtube.shared.mainActivityOnCreateMethod
import io.github.leeeet.youtuberevanced.patches.youtube.video.information.playbackStartDescriptorToStringMethodMatch
import io.github.leeeet.youtuberevanced.util.addInstructionsAtControlFlowLabel
import io.github.leeeet.youtuberevanced.util.findInstructionIndicesReversedOrThrow
import io.github.leeeet.youtuberevanced.util.getReference
import io.github.leeeet.youtuberevanced.util.indexOfFirstInstruction
import io.github.leeeet.youtuberevanced.util.indexOfFirstInstructionOrThrow
import io.github.leeeet.youtuberevanced.util.indexOfFirstInstructionReversedOrThrow
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val EXTENSION_CLASS_DESCRIPTOR =
    "Lapp/revanced/extension/youtube/patches/OpenShortsInRegularPlayerPatch;"

@Suppress("unused")
val openShortsInRegularPlayerPatch = bytecodePatch(
    name = "Open Shorts in regular player",
    description = "Adds options to open Shorts in the regular video player.",
) {
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        addResourcesPatch,
        openVideosFullscreenHookPatch,
        navigationBarHookPatch,
        resourceMappingPatch,
    )

    compatibleWith(
        "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        ),
    )

    apply {
        addResources("youtube", "layout.shortsplayer.shortsPlayerTypePatch")

        PreferenceScreen.SHORTS.addPreferences(
            ListPreference("revanced_shorts_player_type"),
        )

        // Activity is used as the context to launch an Intent.
        mainActivityOnCreateMethod.addInstruction(
            0,
            "invoke-static/range { p0 .. p0 }, $EXTENSION_CLASS_DESCRIPTOR->" +
                    "setMainActivity(Landroid/app/Activity;)V",
        )

        val playbackStartVideoIdMethod = playbackStartDescriptorToStringMethodMatch.let {
            navigate(it.method).to(it[1]).original()
        }

        shortsPlaybackIntentMethod.addInstructionsWithLabels(
            0,
            """
                move-object/from16 v0, p1
                
                invoke-virtual { v0 }, $playbackStartVideoIdMethod
                move-result-object v1
                invoke-static { v1 }, ${EXTENSION_CLASS_DESCRIPTOR}->openShort(Ljava/lang/String;)Z
                move-result v1
                if-eqz v1, :disabled
                return-void
                
                :disabled
                nop
            """
        )

        // Fix issue with back button exiting the app instead of minimizing the player.
        // Without this change this issue can be difficult to reproduce, but seems to occur
        // most often with 'open video in regular player' and not open in fullscreen player.
        exitVideoPlayerMethod.apply {
            findInstructionIndicesReversedOrThrow {
                val methodReference = methodReference
                methodReference?.name == "finish" && methodReference.parameterTypes.isEmpty()
            }.forEach { index ->
                // Exclude the registers of the finish call that follows the inserted code.
                val freeRegister = findFreeRegister(index, getInstruction(index).registersUsed)

                addInstructionsAtControlFlowLabel(
                    index,
                    """
                        invoke-static { }, ${EXTENSION_CLASS_DESCRIPTOR}->overrideBackPressToExit()Z
                        move-result v$freeRegister
                        if-nez v$freeRegister, :finish
                        return-void
                        :finish
                        nop
                    """,
                )
            }
        }
    }
}
