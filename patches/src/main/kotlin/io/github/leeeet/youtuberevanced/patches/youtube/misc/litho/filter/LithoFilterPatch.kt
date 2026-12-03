@file:Suppress("SpellCheckingInspection")

package io.github.leeeet.youtuberevanced.patches.youtube.misc.litho.filter

import app.revanced.patcher.extensions.addInstruction
import app.revanced.patcher.patch.BytecodePatchContext
import io.github.leeeet.youtuberevanced.patches.youtube.shared.conversionContextToStringMethod
import io.github.leeeet.youtuberevanced.patches.shared.misc.litho.filter.EXTENSION_CLASS_DESCRIPTOR
import io.github.leeeet.youtuberevanced.patches.shared.misc.litho.filter.lithoFilterPatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.litho.filter.protobufBufferReferenceLegacyMethod
import io.github.leeeet.youtuberevanced.patches.shared.misc.litho.filter.protobufBufferReferenceMethodMatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.util.indexOfFirstInstructionOrThrow
import io.github.leeeet.youtuberevanced.util.insertLiteralOverride
import io.github.leeeet.youtuberevanced.util.returnLate
import com.android.tools.smali.dexlib2.Opcode

val lithoFilterPatch = lithoFilterPatch(
    componentCreateInsertionIndex = {
        indexOfFirstInstructionOrThrow(Opcode.RETURN_OBJECT)
    },
    insertProtobufHook = {
        // Hook method that bridges between UPB buffer native code and FB Litho.
        // Method is found in 19.25+, but is forcefully turned off for 20.21 and lower.
        protobufBufferReferenceMethodMatch.let {
            // Hook the buffer after the call to jniDecode().
            it.method.addInstruction(
                it[-1] + 1,
                "invoke-static { p1 }, $EXTENSION_CLASS_DESCRIPTOR->setProtoBuffer([B)V",
            )
        }

        // Legacy non-native buffer.
        protobufBufferReferenceLegacyMethod.addInstruction(
            0,
            "invoke-static { p2 }, $EXTENSION_CLASS_DESCRIPTOR->setProtoBuffer(Ljava/nio/ByteBuffer;)V",
        )
    },
    getConversionContextToStringMethod = BytecodePatchContext::conversionContextToStringMethod::get,
    getExtractIdentifierFromBuffer = { true },
) {
    dependsOn(sharedExtensionPatch)
}
