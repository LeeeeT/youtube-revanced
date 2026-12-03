package io.github.leeeet.youtuberevanced.patches.youtube.misc.check

import io.github.leeeet.youtuberevanced.patches.shared.misc.checks.checkEnvironmentPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.shared.mainActivityOnCreateMethod

internal val checkEnvironmentPatch = checkEnvironmentPatch(
    getMainActivityOnCreateMethod = { mainActivityOnCreateMethod },
    extensionPatch = sharedExtensionPatch,
    "com.google.android.youtube",
)
