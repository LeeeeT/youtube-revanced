package io.github.leeeet.youtuberevanced.patches.youtube.misc.debugging

import app.revanced.com.android.tools.smali.dexlib2.mutable.MutableMethod.Companion.toMutable
import app.revanced.patcher.extensions.addInstructions
import app.revanced.patcher.firstClassDef
import io.github.leeeet.youtuberevanced.patches.shared.misc.debugging.enableDebuggingPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.featureflag.booleanFeatureFlagHookPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.featureflag.indexedBooleanFeatureFlagMethod
import io.github.leeeet.youtuberevanced.patches.youtube.misc.featureflag.hookBooleanFeatureFlags
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.PreferenceScreen
import io.github.leeeet.youtuberevanced.patches.youtube.misc.settings.settingsPatch
import io.github.leeeet.youtuberevanced.util.cloneMutable
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod

private const val EXTENSION_CLASS_DESCRIPTOR =
    "Lapp/revanced/extension/shared/patches/EnableDebuggingPatch;"

@Suppress("unused")
val enableDebuggingPatch = enableDebuggingPatch(
    block = {
        dependsOn(
            sharedExtensionPatch,
            settingsPatch,
            booleanFeatureFlagHookPatch,
        )

        compatibleWith(
            "com.google.android.youtube"(
                "21.47.483-SECONDARY",
            ),
        )
    },
    hookStringFeatureFlag = { true },
    hookLongFeatureFlag = { true },
    hookDoubleFeatureFlag = { true },
    hookFeatureFlags = {
        hookBooleanFeatureFlags("$EXTENSION_CLASS_DESCRIPTOR->isBooleanFeatureFlagEnabled(ZJ)Z")

        // The other accessors are in the same class as the boolean accessor.
        val flagsClass = firstClassDef(indexedBooleanFeatureFlagMethod.definingClass)

        // Accessor parameters are the index of the flag, the flag and the default value.
        // The original accessor code is moved to a helper method,
        // and the accessor is replaced with a method that passes the value to the extension.
        fun hookAccessor(valueType: String, wrapperRegisters: Int, wrapperSmali: (String) -> String) {
            val accessor = flagsClass.methods.single { method ->
                method.returnType == valueType && method.parameterTypes.map { it.toString() } == listOf("I", "J", valueType)
            }
            val helperMethod = accessor.cloneMutable(name = "patch_" + accessor.name)

            val wrapperMethod = ImmutableMethod(
                accessor.definingClass,
                accessor.name,
                accessor.parameters,
                accessor.returnType,
                accessor.accessFlags,
                null,
                null,
                MutableMethodImplementation(wrapperRegisters),
            ).toMutable().apply {
                addInstructions(wrapperSmali(helperMethod.toString()))
            }

            flagsClass.methods.apply {
                remove(accessor)
                add(helperMethod)
                add(wrapperMethod)
            }
        }

        // v0-v1 value, v2-v3 flag, v4-v5 default value,
        // p0 this, p1 index, p2-p3 flag, p4-p5 default value.
        listOf(
            "J" to "isLongFeatureFlagEnabled(JJJ)J",
            "D" to "isDoubleFeatureFlagEnabled(DJD)D",
        ).forEach { (type, extensionMethod) ->
            hookAccessor(type, 12) { helperMethod ->
                """
                    invoke-virtual/range { p0 .. p5 }, $helperMethod
                    move-result-wide v0
                    move-wide v2, p2
                    move-wide v4, p4
                    invoke-static/range { v0 .. v5 }, $EXTENSION_CLASS_DESCRIPTOR->$extensionMethod
                    move-result-wide v0
                    return-wide v0
                """
            }
        }

        // v0 value, p0 this, p1 index, p2-p3 flag, p4 default value.
        hookAccessor("Ljava/lang/String;", 6) { helperMethod ->
            """
                invoke-virtual { p0, p1, p2, p3, p4 }, $helperMethod
                move-result-object v0
                invoke-static { v0, p2, p3, p4 }, $EXTENSION_CLASS_DESCRIPTOR->isStringFeatureFlagEnabled(Ljava/lang/String;JLjava/lang/String;)Ljava/lang/String;
                move-result-object v0
                return-object v0
            """
        }
    },
    preferenceScreen = PreferenceScreen.MISC,
)
