package io.github.leeeet.youtuberevanced.patches.youtube.layout.branding

import app.revanced.patcher.patch.BytecodePatchContext
import io.github.leeeet.youtuberevanced.patches.shared.layout.branding.baseCustomBrandingPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.gms.Constants.YOUTUBE_MAIN_ACTIVITY_NAME
import io.github.leeeet.youtuberevanced.patches.youtube.misc.gms.Constants.YOUTUBE_PACKAGE_NAME
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import io.github.leeeet.youtuberevanced.patches.youtube.shared.mainActivityOnCreateMethod

@Suppress("unused")
val customBrandingPatch = baseCustomBrandingPatch(
    addResourcePatchName = "youtube",
    originalLauncherIconName = "ic_launcher",
    originalAppName = "@string/application_name",
    originalAppPackageName = YOUTUBE_PACKAGE_NAME,
    isYouTubeMusic = false,
    numberOfPresetAppNames = 5,
    getMainActivityOnCreate = BytecodePatchContext::mainActivityOnCreateMethod::get,
    mainActivityName = YOUTUBE_MAIN_ACTIVITY_NAME,
    activityAliasNameWithIntents = $$"com.google.android.youtube.app.honeycomb.Shell$HomeActivity",
    preferenceScreen = PreferenceScreen.GENERAL,

    block = {
        dependsOn(sharedExtensionPatch)

        compatibleWith(
            "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        ),
        )
    },
)
