package io.github.leeeet.youtuberevanced.patches.youtube.ad.general

import app.revanced.patcher.extensions.addInstructionsWithLabels
import app.revanced.patcher.extensions.fieldReference
import app.revanced.patcher.extensions.getInstruction
import app.revanced.patcher.extensions.instructions
import app.revanced.patcher.extensions.methodReference
import app.revanced.patcher.extensions.replaceInstruction
import app.revanced.patcher.extensions.wideLiteral
import app.revanced.patcher.patch.bytecodePatch
import app.revanced.patcher.patch.resourcePatch
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResources
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResourcesPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.fix.verticalscroll.verticalScrollPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.mapping.ResourceType
import io.github.leeeet.youtuberevanced.patches.shared.misc.mapping.resourceMappingPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.SwitchPreference
import io.github.leeeet.youtuberevanced.patches.youtube.misc.contexthook.Endpoint
import io.github.leeeet.youtuberevanced.patches.youtube.misc.contexthook.addOSNameHook
import io.github.leeeet.youtuberevanced.patches.shared.misc.litho.filter.addLithoFilter
import io.github.leeeet.youtuberevanced.patches.youtube.misc.contexthook.hookClientContextPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.engagement.addEngagementPanelIdHook
import io.github.leeeet.youtuberevanced.patches.youtube.misc.engagement.engagementPanelHookPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.fix.backtoexitgesture.fixBackToExitGesturePatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.litho.filter.lithoFilterPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.settingsPatch
import io.github.leeeet.youtuberevanced.util.addInstructionsAtControlFlowLabel
import io.github.leeeet.youtuberevanced.util.cloneMutableAndPreserveParameters
import io.github.leeeet.youtuberevanced.util.findFreeRegister
import io.github.leeeet.youtuberevanced.util.forEachInstructionAsSequence
import io.github.leeeet.youtuberevanced.util.indexOfFirstInstructionReversedOrThrow
import io.github.leeeet.youtuberevanced.util.injectHideViewCall
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction

private const val EXTENSION_CLASS_DESCRIPTOR =
    "Lapp/revanced/extension/youtube/patches/litho/AdsFilter;"

internal var adAttributionId = -1L
    private set

private val hideAdsResourcePatch = resourcePatch {
    dependsOn(
        lithoFilterPatch,
        settingsPatch,
        resourceMappingPatch,
        addResourcesPatch,
        hookClientContextPatch,
        engagementPanelHookPatch,
    )

    apply {
        addResources("youtube", "ad.general.hideAdsResourcePatch")

        PreferenceScreen.ADS.addPreferences(
            SwitchPreference("revanced_hide_end_screen_store_banner"),
            SwitchPreference("revanced_hide_fullscreen_ads"),
            SwitchPreference("revanced_hide_general_ads"),
            SwitchPreference("revanced_hide_merchandise_banners"),
            SwitchPreference("revanced_hide_paid_promotion_label"),
            SwitchPreference("revanced_hide_player_popup_ads"),
            SwitchPreference("revanced_hide_self_sponsor_ads"),
            SwitchPreference("revanced_hide_shopping_links"),
            SwitchPreference("revanced_hide_view_products_banner"),
            SwitchPreference("revanced_hide_youtube_premium_promotions")
        )

        addLithoFilter("Lapp/revanced/extension/youtube/patches/litho/AdsFilter;")
        addEngagementPanelIdHook("$EXTENSION_CLASS_DESCRIPTOR->hidePlayerPopupAds(Ljava/lang/String;)Z")

        adAttributionId = ResourceType.ID["ad_attribution"]
    }
}

@Suppress("unused")
val hideAdsPatch = bytecodePatch(
    name = "Hide ads",
    description = "Adds options to remove general ads.",
) {
    dependsOn(
        hideAdsResourcePatch,
        verticalScrollPatch,
        fixBackToExitGesturePatch,
    )

    compatibleWith(
        "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        ),
    )

    apply {
        // Hide fullscreen ad

        lithoDialogBuilderMethodMatch.let {
            // Find the class name of the custom dialog
            val dialogClass = it.method.getInstruction(it[0]).methodReference!!.definingClass

            // The original code reuses the parameter registers, so preserve the parameters.
            it.method.cloneMutableAndPreserveParameters().apply {
                // The dialog can be closed after dialog.show(),
                // and it is better to close the dialog after the layout of the dialog has changed
                val insertIndex = indexOfFirstInstructionReversedOrThrow {
                    opcode == Opcode.IPUT_OBJECT && fieldReference?.type == dialogClass
                }
                val insertRegister =
                    getInstruction<TwoRegisterInstruction>(insertIndex).registerA
                val freeRegister = findFreeRegister(insertIndex, insertRegister)

                addInstructionsAtControlFlowLabel(
                    insertIndex,
                    """
                        move-object/from16 v$freeRegister, p1
                        invoke-static { v$insertRegister, v$freeRegister }, ${EXTENSION_CLASS_DESCRIPTOR}->closeFullscreenAd(Ljava/lang/Object;[B)V
                    """
                )
            }
        }

        // Hide get premium

        getPremiumViewMethodMatch.method.apply {
            // The layout width and height are passed to setMeasuredDimension().
            val setMeasuredDimensionIndex = getPremiumViewMethodMatch[0]
            val instruction = getInstruction<FiveRegisterInstruction>(setMeasuredDimensionIndex)
            val measuredWidthRegister = instruction.registerD
            val measuredHeightRegister = instruction.registerE
            val tempRegister = findFreeRegister(
                setMeasuredDimensionIndex,
                instruction.registerC,
                measuredWidthRegister,
                measuredHeightRegister,
            )

            addInstructionsWithLabels(
                setMeasuredDimensionIndex,
                """
                    # Override the internal measurement of the layout with zero values.
                    invoke-static {}, ${EXTENSION_CLASS_DESCRIPTOR}->hideGetPremiumView()Z
                    move-result v$tempRegister
                    if-eqz v$tempRegister, :allow
                    const/4 v$measuredWidthRegister, 0x0
                    const/4 v$measuredHeightRegister, 0x0
                    :allow
                    nop
                """,
            )
        }

        // Hide player overlay view. This can be hidden with a regular litho filter
        // but an empty space remains.
        playerOverlayTimelyShelfMethodMatch.let {
            it.method.apply {
                val index = it[-1]
                val register = getInstruction<TwoRegisterInstruction>(index).registerA

                addInstructionsAtControlFlowLabel(
                    index,
                    """
                        invoke-static {}, ${EXTENSION_CLASS_DESCRIPTOR}->hideAds()Z
                        move-result v$register
                        if-eqz v$register, :show
                        return-void
                        :show
                        nop
                    """,
                )
            }
        }

        // Hide end screen store banner.

        fullScreenEngagementAdContainerMethodMatch.let {
            it.method.apply {
                val insertIndex = it[3]
                val insertInstruction = getInstruction<FiveRegisterInstruction>(insertIndex)
                val listRegister = insertInstruction.registerC
                val objectRegister = insertInstruction.registerD

                replaceInstruction(
                    insertIndex,
                    "invoke-static { v$listRegister, v$objectRegister }, " +
                            "${EXTENSION_CLASS_DESCRIPTOR}->" +
                            "hideEndScreenStoreBanner(Ljava/util/List;Ljava/lang/Object;)V"
                )
            }
        }

        // Hide ad views.

        forEachInstructionAsSequence({ _, method, instruction, index ->
            if (instruction.opcode != Opcode.CONST) return@forEachInstructionAsSequence null
            if (instruction.wideLiteral != adAttributionId) return@forEachInstructionAsSequence null

            val insertIndex = index + 1

            // Call to get the view with the id adAttribution.
            if (method.instructions.elementAt(insertIndex).opcode != Opcode.INVOKE_VIRTUAL) return@forEachInstructionAsSequence null
            val viewRegister = method.getInstruction<FiveRegisterInstruction>(insertIndex).registerC

            return@forEachInstructionAsSequence insertIndex to viewRegister

        }) { method, (insertIndex, viewRegister) ->
            method.injectHideViewCall(
                insertIndex,
                viewRegister,
                EXTENSION_CLASS_DESCRIPTOR,
                "hideAdAttributionView"
            )
        }

        setOf(
            Endpoint.BROWSE,
            Endpoint.SEARCH,
        ).forEach { endpoint ->
            addOSNameHook(
                endpoint,
                "$EXTENSION_CLASS_DESCRIPTOR->hideAds(Ljava/lang/String;)Ljava/lang/String;",
            )
        }
    }
}
