package io.github.leeeet.youtuberevanced.patches.youtube.misc.announcements

import app.revanced.patcher.extensions.addInstruction
import app.revanced.patcher.patch.bytecodePatch
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResources
import io.github.leeeet.youtuberevanced.patches.all.misc.resources.addResourcesPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.settings.preference.SwitchPreference
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.settingsPatch
import io.github.leeeet.youtuberevanced.patches.youtube.shared.mainActivityOnCreateMethod

private const val EXTENSION_CLASS_DESCRIPTOR =
    "Lapp/revanced/extension/youtube/patches/announcements/AnnouncementsPatch;"

@Suppress("unused")
val announcementsPatch = bytecodePatch(
    name = "Announcements",
    description = "Adds an option to show announcements from ReVanced on app startup.",
) {
    dependsOn(
        settingsPatch,
        addResourcesPatch,
    )

    compatibleWith(
        "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        ),
    )

    apply {
        addResources("youtube", "misc.announcements.announcementsPatch")

        PreferenceScreen.MISC.addPreferences(
            SwitchPreference("revanced_announcements"),
        )

        mainActivityOnCreateMethod.addInstruction(
            0,
            "invoke-static/range { p0 .. p0 }, $EXTENSION_CLASS_DESCRIPTOR->showAnnouncement(Landroid/app/Activity;)V",
        )
    }
}
