package io.github.leeeet.youtuberevanced.patches.youtube.layout.startpage

import app.revanced.patcher.*
import app.revanced.patcher.patch.BytecodePatchContext
import com.android.tools.smali.dexlib2.Opcode

internal val BytecodePatchContext.intentActionMethod by gettingFirstMethodDeclaratively(
    "has_handled_intent",
) {
    parameterTypes("Landroid/content/Intent;")
}

internal val BytecodePatchContext.browseIdMethodMatch by composingFirstMethod {
    returnType("L")
    parameterTypes()
    instructions(
        "FEwhat_to_watch"(),
        after(allOf(Opcode.IPUT_OBJECT(), field { type == "Ljava/lang/String;" })),
    )
}
