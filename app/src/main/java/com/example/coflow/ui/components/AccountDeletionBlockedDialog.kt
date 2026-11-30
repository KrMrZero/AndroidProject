package com.example.coflow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.coflow.R
import com.example.coflow.ui.theme.CoFlowColors
import com.example.coflow.ui.theme.CoFlowTheme

/**
 * Окно, которое показывается, когда удаление аккаунта заблокировано.
 *
 * Пользователь — единственный админ в перечисленных проектах, поэтому сначала
 * нужно назначить нового админа (передать владение), иначе проекты останутся
 * без управления. Пока это не сделано, аккаунт удалить нельзя.
 *
 * @param projectTitles названия проектов, где пользователь — последний админ.
 * @param onDismiss закрытие окна.
 */
@Composable
fun AccountDeletionBlockedDialog(
    projectTitles: List<String>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.profile_delete_blocked_title),
                color = CoFlowColors.Error,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.profile_delete_blocked_message),
                    fontSize = 13.sp,
                    color = CoFlowColors.TextSecondary,
                )

                Spacer(Modifier.height(12.dp))

                projectTitles.forEach { title ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(CoFlowColors.Error),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = CoFlowColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.dialog_ok), color = CoFlowColors.Blue)
            }
        },
        containerColor = Color(0xFFF4F7FF),
    )
}

@Preview(showBackground = true)
@Composable
private fun AccountDeletionBlockedDialogPreview() {
    CoFlowTheme {
        AccountDeletionBlockedDialog(
            projectTitles = listOf("Мобильное приложение CoFlow", "Дипломный проект"),
            onDismiss = {},
        )
    }
}
