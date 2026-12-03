package io.github.leeeet.youtuberevanced.patches.youtube.misc.extension

import io.github.leeeet.youtuberevanced.patches.shared.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.hooks.*

val sharedExtensionPatch = sharedExtensionPatch("youtube",
    applicationInitHook, applicationInitOnCrateHook)
