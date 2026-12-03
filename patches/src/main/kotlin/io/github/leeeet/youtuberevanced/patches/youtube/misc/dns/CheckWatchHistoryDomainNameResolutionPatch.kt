package io.github.leeeet.youtuberevanced.patches.youtube.misc.dns

import app.revanced.patcher.patch.BytecodePatchContext
import io.github.leeeet.youtuberevanced.patches.shared.misc.dns.checkWatchHistoryDomainNameResolutionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.shared.mainActivityOnCreateMethod

val checkWatchHistoryDomainNameResolutionPatch = checkWatchHistoryDomainNameResolutionPatch(
    block = {
        dependsOn(
            sharedExtensionPatch,
        )

        compatibleWith(
            "com.google.android.youtube"(
            "21.47.483-SECONDARY",
        ),
        )
    },
    getMainActivityMethod = BytecodePatchContext::mainActivityOnCreateMethod::get,
)
