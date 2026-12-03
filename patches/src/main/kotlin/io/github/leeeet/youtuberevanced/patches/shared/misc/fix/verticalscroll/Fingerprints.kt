package io.github.leeeet.youtuberevanced.patches.shared.misc.fix.verticalscroll

import app.revanced.patcher.*
import app.revanced.patcher.patch.BytecodePatchContext
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode

internal val BytecodePatchContext.canScrollVerticallyMethodMatch by composingFirstMethod {
    definingClass("SwipeRefreshLayout;")
    accessFlags(AccessFlags.PUBLIC, AccessFlags.FINAL)
    returnType("Z")
    parameterTypes()
    instructions(
        method { toString() == "Landroid/view/View;->canScrollVertically(I)Z" },
        after(Opcode.MOVE_RESULT()),
    )
}
