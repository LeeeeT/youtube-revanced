package io.github.leeeet.youtuberevanced.patches.youtube.layout.hide.autoplaypreview

import app.revanced.patcher.extensions.ExternalLabel
import app.revanced.patcher.extensions.addInstructionsWithLabels
import app.revanced.patcher.extensions.getInstruction
import app.revanced.patcher.extensions.methodReference
import app.revanced.patcher.patch.bytecodePatch
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResources
import io.github.leeeet.youtuberevanced.patches.shared.misc.mapping.resourceMappingPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.SwitchPreference
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.settingsPatch
import io.github.leeeet.youtuberevanced.patches.youtube.shared.getLayoutConstructorMethodMatch
import io.github.leeeet.youtuberevanced.util.findFreeRegister
import io.github.leeeet.youtuberevanced.util.indexOfFirstInstructionOrThrow
import io.github.leeeet.youtuberevanced.util.indexOfFirstResourceIdOrThrow
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import kotlin.collections.first

private const val EXTENSION_CLASS_DESCRIPTOR =
    "Lapp/revanced/extension/youtube/patches/HideAutoplayPreviewPatch;"

@Suppress("unused")
val hideAutoplayPreviewPatch = bytecodePatch(
    name = "Hide autoplay preview",
    description = "Adds an option to hide the autoplay preview at the end of videos.",
) {
    dependsOn(
        settingsPatch,
        sharedExtensionPatch,
        resourceMappingPatch
    )

    compatibleWith(
        "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        )
    )

    apply {
        addResources("youtube", "layout.hide.autoplaypreview.hideAutoplayPreviewPatch")

        PreferenceScreen.PLAYER.addPreferences(
            SwitchPreference("revanced_hide_autoplay_preview")
        )

        getLayoutConstructorMethodMatch().method.apply {
            val constIndex = indexOfFirstResourceIdOrThrow("autonav_preview_stub")
            val inflateIndex = indexOfFirstInstructionOrThrow(constIndex) {
                val parameterTypes = methodReference?.parameterTypes
                opcode == Opcode.INVOKE_VIRTUAL &&
                        parameterTypes?.size == 2 &&
                        parameterTypes.first() == "Landroid/view/ViewStub;"
            }
            val inflateInstruction = getInstruction<FiveRegisterInstruction>(inflateIndex)
            val freeRegister = findFreeRegister(
                inflateIndex,
                inflateInstruction.registerC,
                inflateInstruction.registerD,
                inflateInstruction.registerE,
            )

            // Skip only the call that inflates the stub, since the
            // instructions before it can set registers that are used later.
            addInstructionsWithLabels(
                inflateIndex,
                """
                    invoke-static {}, $EXTENSION_CLASS_DESCRIPTOR->hideAutoplayPreview()Z
                    move-result v$freeRegister
                    if-nez v$freeRegister, :hidden
                """,
                ExternalLabel("hidden", getInstruction(inflateIndex + 1)),
            )
        }
    }
}
