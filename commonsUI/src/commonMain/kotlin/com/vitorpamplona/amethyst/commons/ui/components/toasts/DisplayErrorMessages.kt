/*
 * Copyright (c) 2025 Vitor Pamplona
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in
 * the Software without restriction, including without limitation the rights to use,
 * copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
 * Software, and to permit persons to whom the Software is furnished to do so,
 * subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
 * FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
 * COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN
 * AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION
 * WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */
package com.vitorpamplona.amethyst.commons.ui.components.toasts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vitorpamplona.amethyst.commons.icons.symbols.Icon
import com.vitorpamplona.amethyst.commons.icons.symbols.MaterialSymbols
import com.vitorpamplona.amethyst.commons.notices.ui.NoticeDialog
import com.vitorpamplona.amethyst.commons.notices.ui.renderText
import com.vitorpamplona.amethyst.commons.notices.ui.text
import com.vitorpamplona.amethyst.commons.resources.Res
import com.vitorpamplona.amethyst.commons.resources.error_dialog_button_ok
import com.vitorpamplona.amethyst.commons.ui.components.InformationDialog
import com.vitorpamplona.amethyst.commons.ui.components.toasts.ActionableStringToastMsg
import com.vitorpamplona.amethyst.commons.ui.components.toasts.ResourceToastMsg
import com.vitorpamplona.amethyst.commons.ui.components.toasts.StringToastMsg
import com.vitorpamplona.amethyst.commons.ui.components.toasts.ThrowableToastMsg
import com.vitorpamplona.amethyst.commons.ui.components.toasts.ThrowableToastMsg2
import com.vitorpamplona.amethyst.commons.ui.components.toasts.ToastManager
import com.vitorpamplona.amethyst.commons.ui.components.toasts.multiline.MultiErrorToastMsg
import com.vitorpamplona.amethyst.commons.ui.components.toasts.multiline.MultiUserErrorMessageDialog
import com.vitorpamplona.amethyst.commons.ui.navigation.navs.INav
import com.vitorpamplona.amethyst.commons.ui.screen.LocalDisplaySettings
import com.vitorpamplona.amethyst.commons.ui.stringRes
import com.vitorpamplona.amethyst.commons.viewmodels.AccountViewModel
import kotlinx.coroutines.delay

private const val PILL_TOAST_DURATION_MS = 3500L
private val PillToastShape = RoundedCornerShape(50)
private val PillToastBackground = Color(0xE01A1A1A)
private val PillToastRim = Color.White.copy(alpha = 0.14f)

@Composable
fun DisplayErrorMessages(
    toastManager: ToastManager,
    accountViewModel: AccountViewModel,
    nav: INav,
) {
    val openDialogMsg = toastManager.toasts.collectAsStateWithLifecycle(null)
    val usePillToasts = LocalDisplaySettings.current.modernFloatingToasts

    openDialogMsg.value?.let { obj ->
        val showAsPill = usePillToasts && obj.severity == ToastSeverity.INFO
        when (obj) {
            is ResourceToastMsg -> {
                val params = obj.params
                val title = stringRes(obj.titleResId)
                val message = if (params != null) stringRes(obj.resourceId, *params) else stringRes(obj.resourceId)
                if (showAsPill) {
                    FloatingPillToast(obj, title, message, toastManager::clearToasts)
                } else {
                    InformationDialog(title, message, severity = obj.severity) {
                        toastManager.clearToasts()
                    }
                }
            }

            is StringToastMsg -> {
                if (showAsPill) {
                    FloatingPillToast(obj, obj.title, obj.msg, toastManager::clearToasts)
                } else {
                    InformationDialog(obj.title, obj.msg, severity = obj.severity) {
                        toastManager.clearToasts()
                    }
                }
            }

            is ActionableStringToastMsg -> {
                // Closing runs the message's action, so the button says OK rather than Close.
                InformationDialog(
                    obj.title,
                    obj.msg,
                    severity = obj.severity,
                    confirmLabel = stringRes(Res.string.error_dialog_button_ok),
                ) {
                    obj.action()
                    toastManager.clearToasts()
                }
            }

            is ThrowableToastMsg -> {
                InformationDialog(obj) {
                    toastManager.clearToasts()
                }
            }

            is ThrowableToastMsg2 -> {
                InformationDialog(obj) {
                    toastManager.clearToasts()
                }
            }

            is MultiErrorToastMsg -> {
                MultiUserErrorMessageDialog(obj, accountViewModel, nav)
            }

            is NoticeToastMsg -> {
                if (showAsPill) {
                    val text = remember(obj.notice) { obj.notice.text() }
                    FloatingPillToast(obj, stringRes(text.title), text.message.renderText(), toastManager::clearToasts)
                } else {
                    NoticeDialog(obj.notice, severity = obj.severity) {
                        toastManager.clearToasts()
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingPillToast(
    key: Any,
    title: String,
    message: String,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(key) {
        delay(PILL_TOAST_DURATION_MS)
        onDismiss()
    }

    Popup(
        alignment = Alignment.TopCenter,
        properties = PopupProperties(focusable = false),
    ) {
        Row(
            modifier =
                Modifier
                    .statusBarsPadding()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                    .widthIn(max = 420.dp)
                    .heightIn(min = 48.dp)
                    .clip(PillToastShape)
                    .background(PillToastBackground)
                    .border(0.5.dp, PillToastRim, PillToastShape)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                symbol = MaterialSymbols.Info,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
            Column {
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (message.isNotBlank()) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
