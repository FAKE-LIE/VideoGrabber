package com.videograbber.app.i18n

import android.content.Context
import androidx.annotation.StringRes
import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import java.io.IOException

/**
 * Language-neutral text that is resolved only when it is rendered. Messages
 * stored in ViewModel state or background flows must use this type instead of
 * storing an already translated String.
 */
sealed interface UiText {
    data class Res(
        @StringRes val id: Int,
        val args: List<Any> = emptyList(),
    ) : UiText

    data class Raw(
        val text: String,
    ) : UiText

    data class Plural(
        @PluralsRes val id: Int,
        val quantity: Int,
        val args: List<Any> = emptyList(),
    ) : UiText
}

@Composable
@ReadOnlyComposable
fun UiText.asString(): String = resolve(LocalContext.current)

fun UiText.resolve(context: Context): String = when (this) {
    is UiText.Raw -> text
    is UiText.Res -> {
        if (args.isEmpty()) {
            context.getString(id)
        } else {
            val resolvedArgs = args.map { arg ->
                if (arg is UiText) arg.resolve(context) else arg
            }.toTypedArray()
            context.getString(id, *resolvedArgs)
        }
    }
    is UiText.Plural -> {
        if (args.isEmpty()) {
            context.resources.getQuantityString(id, quantity)
        } else {
            val resolvedArgs = args.map { arg ->
                if (arg is UiText) arg.resolve(context) else arg
            }.toTypedArray()
            context.resources.getQuantityString(id, quantity, *resolvedArgs)
        }
    }
}

fun text(@StringRes id: Int, vararg args: Any): UiText =
    UiText.Res(id, args.toList())

fun plural(@PluralsRes id: Int, quantity: Int, vararg args: Any): UiText =
    UiText.Plural(id, quantity, args.toList())

/**
 * Used by repository and extractor code so failures can travel through
 * Result/IOException paths without resolving a translated String early.
 */
class LocalizedException(
    val uiText: UiText,
) : IOException()
