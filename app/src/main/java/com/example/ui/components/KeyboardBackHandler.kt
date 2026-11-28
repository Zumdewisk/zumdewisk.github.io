package com.example.ui.components

import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.launch

fun isSoftwareKeyboardVisible(view: View): Boolean {
    val rootInsets = ViewCompat.getRootWindowInsets(view) ?: return false
    return rootInsets.isVisible(WindowInsetsCompat.Type.ime()) ||
        rootInsets.getInsets(WindowInsetsCompat.Type.ime()).bottom > 0
}

fun dismissSoftwareKeyboard(
    view: View,
    keyboardController: SoftwareKeyboardController?,
    focusManager: FocusManager
) {
    keyboardController?.hide()
    focusManager.clearFocus(force = true)
    val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    imm?.hideSoftInputFromWindow(view.windowToken, 0)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun isComposeOrWindowImeVisible(): Boolean {
    val view = LocalView.current
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    return WindowInsets.isImeVisible || imeBottom > 0 || isSoftwareKeyboardVisible(view)
}

/**
 * Intercepts system Back presses while the software keyboard (IME) is open so that the first
 * Back press dismisses the keyboard and clears focus instead of navigating back.
 */
@Composable
fun DismissKeyboardOnBackHandler(enabled: Boolean = true) {
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val imeVisible = isComposeOrWindowImeVisible()

    BackHandler(enabled = enabled && imeVisible) {
        dismissSoftwareKeyboard(view, keyboardController, focusManager)
    }
}

/**
 * Back handler for Dialog / AlertDialog using DialogProperties(dismissOnBackPress = false).
 * Dismisses the software keyboard first if open; otherwise dismisses the dialog.
 */
@Composable
fun KeyboardAwareDialogBackHandler(
    onDismiss: () -> Unit,
    dismissWhenKeyboardClosed: Boolean = true
) {
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val imeVisible = isComposeOrWindowImeVisible()

    BackHandler(enabled = true) {
        if (imeVisible || isSoftwareKeyboardVisible(view)) {
            dismissSoftwareKeyboard(view, keyboardController, focusManager)
        } else if (dismissWhenKeyboardClosed) {
            onDismiss()
        }
    }
}

/**
 * Drop-in replacement for Material3 ModalBottomSheet that prevents system Back presses from
 * closing the sheet (or navigating behind it) while the software keyboard is open.
 * First Back press hides the keyboard and clears focus; second Back press hides the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyboardAwareModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = 0.dp,
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.windowInsets },
    dismissOnBackWhenKeyboardClosed: Boolean = true,
    onBeforeBackDismiss: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        sheetMaxWidth = sheetMaxWidth,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        scrimColor = scrimColor,
        dragHandle = dragHandle,
        contentWindowInsets = contentWindowInsets,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false)
    ) {
        val view = LocalView.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        val imeVisible = isComposeOrWindowImeVisible()

        BackHandler(enabled = true) {
            if (imeVisible || isSoftwareKeyboardVisible(view)) {
                dismissSoftwareKeyboard(view, keyboardController, focusManager)
            } else if (dismissOnBackWhenKeyboardClosed) {
                onBeforeBackDismiss?.invoke()
                coroutineScope.launch {
                    try {
                        sheetState.hide()
                    } catch (_: Exception) {
                    }
                }.invokeOnCompletion {
                    if (!sheetState.isVisible) {
                        onDismissRequest()
                    }
                }
            }
        }

        content()
    }
}
