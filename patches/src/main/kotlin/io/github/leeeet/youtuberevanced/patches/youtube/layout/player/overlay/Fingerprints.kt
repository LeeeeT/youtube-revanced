package io.github.leeeet.youtuberevanced.patches.youtube.layout.player.overlay

import app.revanced.patcher.*
import app.revanced.patcher.patch.BytecodePatchContext
import io.github.leeeet.youtuberevanced.patches.shared.misc.mapping.ResourceType
import com.android.tools.smali.dexlib2.Opcode

internal val BytecodePatchContext.createPlayerOverviewMethodMatch by composingFirstMethod {
    returnType("V")
    instructions(
        ResourceType.ID("scrim_overlay"),
        afterAtMost(10, allOf(Opcode.CHECK_CAST(), type("Landroid/widget/ImageView;"))),
    )
}
