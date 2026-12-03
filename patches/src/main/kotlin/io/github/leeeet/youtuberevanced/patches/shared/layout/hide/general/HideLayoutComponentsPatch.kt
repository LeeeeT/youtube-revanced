package io.github.leeeet.youtuberevanced.patches.shared.layout.hide.general

import app.revanced.patcher.patch.BytecodePatchContext
import app.revanced.patcher.patch.Patch
import app.revanced.patcher.patch.bytecodePatch
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResources
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResourcesPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.litho.filter.addLithoFilter
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.BasePreferenceScreen
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.InputType
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.SwitchPreference
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.TextPreference
import kotlin.collections.toTypedArray

internal fun hideLayoutComponentsPatch(
    lithoFilterPatch: Patch,
    settingsPatch: Patch,
    generalSettingsScreen: BasePreferenceScreen.Screen,
    additionalDependencies: Set<Patch> = emptySet(),
    filterClasses: Set<String>,
    vararg compatibleWithPackages: Pair<String, Set<String>?>,
    executeBlock: BytecodePatchContext.() -> Unit = {},
) = bytecodePatch(
    name = "Hide layout components",
    description = "Adds options to hide general layout components.",
) {
    dependsOn(
        lithoFilterPatch,
        settingsPatch,
        *additionalDependencies.toTypedArray(),
        addResourcesPatch,
    )

    compatibleWith(packages = compatibleWithPackages)

    apply {
        addResources("shared", "layout.hide.general.hideLayoutComponentsPatch")

        generalSettingsScreen.addPreferences(
            PreferenceScreenPreference(
                key = "revanced_custom_filter_screen",
                sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference("revanced_custom_filter"),
                    TextPreference("revanced_custom_filter_strings", inputType = InputType.TEXT_MULTI_LINE),
                ),
            ),
        )

        filterClasses.forEach { className -> addLithoFilter(className) }

        executeBlock()
    }
}
