package io.github.leeeet.youtuberevanced.patches.youtube.layout.buttons.action

import app.revanced.patcher.patch.resourcePatch
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResources
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResourcesPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.mapping.resourceMappingPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.SwitchPreference
import io.github.leeeet.youtuberevanced.patches.shared.misc.litho.filter.addLithoFilter
import io.github.leeeet.youtuberevanced.patches.youtube.misc.litho.filter.lithoFilterPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import java.util.logging.Logger

@Suppress("unused")
val hideVideoActionButtonsPatch = resourcePatch(
    name = "Hide video action buttons",
    description = "Adds options to hide action buttons (such as the Download button) under videos."
) {
    dependsOn(
        resourceMappingPatch,
        lithoFilterPatch,
        addResourcesPatch,
    )

    compatibleWith(
        "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        ),
    )

    apply {
        addResources("youtube", "layout.buttons.action.hideButtonsPatch")

        val preferences = mutableSetOf(
            SwitchPreference("revanced_disable_like_subscribe_glow"),
            SwitchPreference("revanced_hide_download_button"),
            SwitchPreference("revanced_hide_like_dislike_button"),
            SwitchPreference("revanced_hide_comments_button"),
            SwitchPreference("revanced_hide_save_button"),
            SwitchPreference("revanced_hide_remix_button"),
            SwitchPreference("revanced_hide_share_button"),

            )

        // 20.22+ cannot hide all action buttons because of buffer changes.

        PreferenceScreen.PLAYER.addPreferences(
            PreferenceScreenPreference(
                "revanced_hide_buttons_screen",
                preferences = preferences,
            ),
        )

        addLithoFilter("Lapp/revanced/extension/youtube/patches/litho/VideoActionButtonsFilter;")
    }
}
