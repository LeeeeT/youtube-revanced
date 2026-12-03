package io.github.leeeet.youtuberevanced.patches.youtube.misc.navigation

import app.revanced.com.android.tools.smali.dexlib2.mutable.MutableMethod
import app.revanced.com.android.tools.smali.dexlib2.mutable.MutableMethod.Companion.toMutable
import app.revanced.patcher.classDef
import app.revanced.patcher.extensions.addInstruction
import app.revanced.patcher.extensions.addInstructions
import app.revanced.patcher.extensions.getInstruction
import app.revanced.patcher.extensions.instructions
import app.revanced.patcher.extensions.reference
import app.revanced.patcher.extensions.wideLiteral
import app.revanced.patcher.immutableClassDef
import app.revanced.patcher.patch.PatchException
import app.revanced.patcher.patch.bytecodePatch
import app.revanced.patcher.patch.resourcePatch
import io.github.leeeet.youtuberevanced.patches.shared.misc.mapping.ResourceType
import io.github.leeeet.youtuberevanced.patches.shared.misc.mapping.resourceMappingPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.extension.sharedExtensionPatch
import io.github.leeeet.youtuberevanced.patches.youtube.misc.playertype.playerTypeHookPatch
import io.github.leeeet.youtuberevanced.patches.youtube.shared.mainActivityOnBackPressedMethod
import io.github.leeeet.youtuberevanced.util.ResourceGroup
import io.github.leeeet.youtuberevanced.util.copyResources
import io.github.leeeet.youtuberevanced.util.findFreeRegister
import io.github.leeeet.youtuberevanced.util.getReference
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction31i
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.util.MethodUtil
import java.util.Collections
import java.util.IdentityHashMap
import java.util.logging.Logger

internal const val EXTENSION_CLASS_DESCRIPTOR =
    "Lapp/revanced/extension/youtube/shared/NavigationBar;"
internal const val EXTENSION_NAVIGATION_BUTTON_DESCRIPTOR =
    $$"Lapp/revanced/extension/youtube/shared/NavigationBar$NavigationButton;"
private const val EXTENSION_TOOLBAR_INTERFACE =
    $$"Lapp/revanced/extension/youtube/shared/NavigationBar$AppCompatToolbarPatchInterface;"

lateinit var hookNavigationButtonCreated: (String) -> Unit

val navigationBarHookPatch = bytecodePatch(description = "Hooks the active navigation or search bar.") {
    dependsOn(
        sharedExtensionPatch,
        playerTypeHookPatch, // Required to detect the search bar in all situations.
        resourceMappingPatch, // Used to find methods
        resourcePatch {
            // Copy missing notification icon.
            apply {
                copyResources(
                    "navigationbuttons",
                    ResourceGroup(
                        "drawable",
                        "revanced_fill_bell_cairo_black_24.xml",
                    ),
                )
            }
        },
    )

    apply {
        fun MutableMethod.addHook(hook: NavigationHook, insertPredicate: Instruction.() -> Boolean) {
            val filtered = instructions.filter(insertPredicate)
            if (filtered.isEmpty()) throw PatchException("Could not find insert indexes")
            filtered.forEach {
                val insertIndex = it.location.index + 2
                val register = getInstruction<OneRegisterInstruction>(insertIndex - 1).registerA

                addInstruction(
                    insertIndex,
                    "invoke-static { v$register }, " +
                        "$EXTENSION_CLASS_DESCRIPTOR->${hook.methodName}(${hook.parameters})V",
                )
            }
        }

        pivotBarConstructorMethod.immutableClassDef.getInitializeButtonsMethod().apply {
            // Hook the current navigation bar enum value. Note, the 'You' tab does not have an enum value.
            val navigationEnumClassName = navigationEnumMethod.classDef.type
            addHook(NavigationHook.SET_LAST_APP_NAVIGATION_ENUM) {
                opcode == Opcode.INVOKE_STATIC &&
                    getReference<MethodReference>()?.definingClass == navigationEnumClassName
            }

            // Hook the creation of navigation tab views.
            // All tabs are created with the same method. Regular tabs use the image with text layout,
            // while the 'Create' and 'You' tabs use other layouts.
            val createViewMethod = pivotBarButtonsCreateResourceStyledViewMethod
            val regularTabLayoutId = ResourceType.LAYOUT["image_with_text_tab"]

            fun Instruction.isCreateViewCall(): Boolean = MethodUtil.methodSignaturesMatch(
                getReference<MethodReference>() ?: return false,
                createViewMethod,
            )

            // Calls preceded by the regular tab layout, since the previous call.
            val regularTabCalls = Collections.newSetFromMap(IdentityHashMap<Instruction, Boolean>())
            var usesRegularTabLayout = false
            instructions.forEach { instruction ->
                if (instruction.wideLiteral == regularTabLayoutId) {
                    usesRegularTabLayout = true
                } else if (instruction.isCreateViewCall()) {
                    if (usesRegularTabLayout) regularTabCalls += instruction
                    usesRegularTabLayout = false
                }
            }
            if (regularTabCalls.isEmpty()) throw PatchException("Could not find the creation of regular tabs")

            addHook(NavigationHook.NAVIGATION_TAB_LOADED) {
                isCreateViewCall() && this in regularTabCalls
            }

            addHook(NavigationHook.NAVIGATION_IMAGE_RESOURCE_TAB_LOADED) {
                isCreateViewCall() && this !in regularTabCalls
            }
        }

        pivotBarButtonsViewSetSelectedMethodMatch.method.apply {
            val index = pivotBarButtonsViewSetSelectedMethodMatch[0]
            val instruction = getInstruction<FiveRegisterInstruction>(index)
            val viewRegister = instruction.registerC
            val isSelectedRegister = instruction.registerD

            addInstruction(
                index + 1,
                "invoke-static { v$viewRegister, v$isSelectedRegister }, " +
                    "$EXTENSION_CLASS_DESCRIPTOR->navigationTabSelected(Landroid/view/View;Z)V",
            )
        }

        // Hook onto back button pressed. Needed to fix race problem with
        // Litho filtering based on navigation tab before the tab is updated.
        mainActivityOnBackPressedMethod.addInstruction(
            0,
            "invoke-static { p0 }, $EXTENSION_CLASS_DESCRIPTOR->onBackPressed(Landroid/app/Activity;)V",
        )

        // Hook the search bar.

        // Two different layouts are used at the hooked code.
        // Insert before the first ViewGroup method call after inflating,
        // so this works regardless which layout is used.
        actionBarSearchResultsMethodMatch.let {
            it.method.apply {
                val instructionIndex = it[-1]
                val viewRegister = getInstruction<FiveRegisterInstruction>(instructionIndex).registerC

                addInstruction(
                    instructionIndex,
                    "invoke-static { v$viewRegister }, " +
                        "$EXTENSION_CLASS_DESCRIPTOR->searchBarResultsViewLoaded(Landroid/view/View;)V",
                )
            }
        }

        // Hook the back button visibility.

        toolbarLayoutMethodMatch.let {
            it.method.apply {
                val index = it[-1]
                val register = getInstruction<OneRegisterInstruction>(index).registerA

                addInstruction(
                    index + 1,
                    "invoke-static { v$register }, $EXTENSION_CLASS_DESCRIPTOR->setToolbar(Landroid/widget/FrameLayout;)V",
                )
            }
        }

        // Add interface for extensions code to call obfuscated methods.
        appCompatToolbarBackButtonMethod.classDef.apply {
            interfaces.add(EXTENSION_TOOLBAR_INTERFACE)

            val definingClass = type
            val obfuscatedMethodName = appCompatToolbarBackButtonMethod.name
            val returnType = "Landroid/graphics/drawable/Drawable;"

            methods.add(
                ImmutableMethod(
                    definingClass,
                    "patch_getNavigationIcon",
                    listOf(),
                    returnType,
                    AccessFlags.PUBLIC.value or AccessFlags.FINAL.value,
                    null,
                    null,
                    MutableMethodImplementation(2),
                ).toMutable().apply {
                    addInstructions(
                        0,
                        """
                                invoke-virtual { p0 }, $definingClass->$obfuscatedMethodName()$returnType
                                move-result-object v0
                                return-object v0
                            """,
                    )
                },
            )
        }

        hookNavigationButtonCreated = { extensionClassDescriptor ->
            navigationBarHookCallbackMethod.addInstruction(
                0,
                "invoke-static { p0, p1 }, $extensionClassDescriptor->navigationTabCreated" +
                    "(${EXTENSION_NAVIGATION_BUTTON_DESCRIPTOR}Landroid/view/View;)V",
            )
        }

        // Fix YT bug of notification tab missing the filled icon.
        val cairoNotificationEnumReference =
            imageEnumConstructorMethodMatch.method.getInstruction(imageEnumConstructorMethodMatch[-1]).reference

        setEnumMapMethodMatch.apply {
            val setEnumIntegerIndex = setEnumMapMethodMatch[-1]
            method.apply {
                val enumMapRegister = getInstruction<FiveRegisterInstruction>(setEnumIntegerIndex).registerC
                val insertIndex = setEnumIntegerIndex + 1
                val freeRegister = findFreeRegister(insertIndex, enumMapRegister)

                addInstructions(
                    insertIndex,
                    """
                        sget-object v$freeRegister, $cairoNotificationEnumReference
                        invoke-static { v$enumMapRegister, v$freeRegister }, $EXTENSION_CLASS_DESCRIPTOR->setCairoNotificationFilledIcon(Ljava/util/EnumMap;Ljava/lang/Enum;)V
                    """,
                )
            }
        }
    }
}

private enum class NavigationHook(val methodName: String, val parameters: String) {
    SET_LAST_APP_NAVIGATION_ENUM("setLastAppNavigationEnum", "Ljava/lang/Enum;"),
    NAVIGATION_TAB_LOADED("navigationTabLoaded", "Landroid/view/View;"),
    NAVIGATION_IMAGE_RESOURCE_TAB_LOADED("navigationImageResourceTabLoaded", "Landroid/view/View;"),
}
