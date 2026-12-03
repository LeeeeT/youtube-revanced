package io.github.leeeet.youtuberevanced.patches.youtube.misc.featureflag

import app.revanced.patcher.accessFlags
import app.revanced.patcher.custom
import app.revanced.patcher.field
import app.revanced.patcher.firstMethodDeclaratively
import app.revanced.patcher.gettingFirstMethodDeclaratively
import app.revanced.patcher.instructions
import app.revanced.patcher.method
import app.revanced.patcher.parameterTypes
import app.revanced.patcher.patch.BytecodePatchContext
import app.revanced.patcher.returnType
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.iface.ClassDef

/**
 * The accessor used for nearly all boolean feature flags: `(index, flag, default)`.
 * The index is used to look the flag up in a precomputed table.
 */
internal val BytecodePatchContext.indexedBooleanFeatureFlagMethod by gettingFirstMethodDeclaratively {
    accessFlags(AccessFlags.PUBLIC, AccessFlags.FINAL)
    returnType("Z")
    parameterTypes("I", "J", "Z")

    var methodDefiningClass = ""
    custom {
        methodDefiningClass = definingClass
        true
    }

    instructions(
        field { type == "Ljava/util/function/BiConsumer;" },
        // Falls back to the non-indexed accessor.
        method {
            definingClass == methodDefiningClass &&
                returnType == "Z" &&
                parameterTypes.map { it.toString() } == listOf("J", "Z")
        },
    )
}

/**
 * Same as [indexedBooleanFeatureFlagMethod] but without a default value parameter: `(index, flag)`.
 * Matches using the class of [indexedBooleanFeatureFlagMethod].
 */
context(_: BytecodePatchContext)
internal fun ClassDef.getIndexedBooleanFeatureFlagNoDefaultMethod() = firstMethodDeclaratively {
    accessFlags(AccessFlags.PUBLIC, AccessFlags.FINAL)
    returnType("Z")
    parameterTypes("I", "J")
}

/**
 * The non-indexed accessor: `(flag, default)`.
 * Matches using the class of [indexedBooleanFeatureFlagMethod].
 */
context(_: BytecodePatchContext)
internal fun ClassDef.getBooleanFeatureFlagMethod() = firstMethodDeclaratively {
    accessFlags(AccessFlags.PUBLIC, AccessFlags.FINAL)
    returnType("Z")
    parameterTypes("J", "Z")
}

/**
 * The non-indexed accessor without a default value parameter: `(flag)`.
 */
internal val BytecodePatchContext.booleanFeatureFlagNoDefaultMethod by gettingFirstMethodDeclaratively {
    accessFlags(AccessFlags.PUBLIC, AccessFlags.FINAL)
    returnType("Z")
    parameterTypes("J")
    instructions(
        method { toString() == "Ljava/lang/Boolean;->booleanValue()Z" },
        method { returnType == "Z" && parameterTypes.map { it.toString() } == listOf("J", "Z") },
    )
}
