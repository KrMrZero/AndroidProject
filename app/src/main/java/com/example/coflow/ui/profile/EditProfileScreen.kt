package com.example.coflow.ui.profile

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.coflow.R
import com.example.coflow.ui.components.CoFlowPrimaryButton
import com.example.coflow.ui.components.CoFlowScreenHeader
import com.example.coflow.ui.components.NotificationBell
import com.example.coflow.ui.components.ProfileTextField
import com.example.coflow.ui.theme.CoFlowColors
import com.example.coflow.ui.theme.CoFlowSpacing
import com.example.coflow.ui.theme.CoFlowTheme
import com.example.coflow.ui.theme.coFlowTasksBackgroundBrush

/*
 * Экран «Изменение профиля».
 *
 * Уже работает: загрузка текущего профиля, сохранение имени в Firestore,
 * переход назад и на нижнюю навигацию. Почта доступна только для чтения.
 *
 * Доделать:
 * 1) смена почты: нужен AuthRepository.updateEmail(...) с повторной
 *    аутентификацией, поэтому поле пока заблокировано;
 * 2) ограничение длины имени;
 * 3) аватар (если решите делать фото);
 * 4) строки: вынести подписи в strings.xml.
 *
 * Экраны уведомлений лежат в NotificationsScreen.kt / NotificationsViewModel.kt.
 * Общие элементы профиля — в ui/components (CoFlowLayouts.kt, CoFlowInputs.kt).
 */

/** Точка входа экрана «Изменение профиля». */
@Composable
fun EditProfileRoute(
    onNavigateBack: () -> Unit,
    onProfileSaved: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    hasUnreadNotifications: Boolean = false,
    viewModel: EditProfileViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val savedMessage = stringResource(R.string.edit_profile_saved)
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            Toast.makeText(context, savedMessage, Toast.LENGTH_SHORT).show()
            viewModel.consumeSaved()
            onProfileSaved()
        }
    }

    EditProfileScreen(
        state = state,
        onBackClick = onNavigateBack,
        onNameChange = viewModel::onNameChange,
        onSaveClick = viewModel::onSaveClick,
        onNotificationsClick = onNavigateToNotifications,
        hasUnreadNotifications = hasUnreadNotifications,
    )
}

@Composable
fun EditProfileScreen(
    state: EditProfileUiState,
    onBackClick: () -> Unit,
    onNameChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    hasUnreadNotifications: Boolean = false,
) {
    val focusManager = LocalFocusManager.current

    BackHandler(onBack = onBackClick)

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(coFlowTasksBackgroundBrush()),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = CoFlowSpacing.ScreenHorizontal),
        ) {
            CoFlowScreenHeader(
                title = stringResource(R.string.edit_profile_header),
                onBackClick = {
                    focusManager.clearFocus()
                    onBackClick()
                },
                trailingContent = {
                    NotificationBell(
                        hasUnread = hasUnreadNotifications,
                        onClick = onNotificationsClick,
                    )
                },
            )

            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ProfileTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = stringResource(R.string.edit_profile_name_label),
                    placeholder = stringResource(R.string.edit_profile_name_placeholder),
                    leadingIcon = Icons.Outlined.PersonOutline,
                    isError = state.nameError != null || state.nameErrorResId != null,
                    supportingText = state.nameErrorResId?.let { stringResource(it) } ?: state.nameError,
                )

                ProfileTextField(
                    value = state.email,
                    onValueChange = {},
                    label = stringResource(R.string.edit_profile_email_label),
                    placeholder = stringResource(R.string.edit_profile_email_placeholder),
                    leadingIcon = Icons.Outlined.MailOutline,
                    supportingText = stringResource(R.string.edit_profile_email_readonly),
                    enabled = false,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )

                val errorText =
                    state.errorMessageResId?.let { stringResource(it) } ?: state.errorMessage

                if (errorText != null) {
                    Text(
                        text = errorText,
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 12.sp,
                        color = CoFlowColors.Error,
                    )
                }

                Spacer(Modifier.height(4.dp))

                CoFlowPrimaryButton(
                    text = stringResource(R.string.edit_profile_save_button),
                    onClick = {
                        focusManager.clearFocus()
                        onSaveClick()
                    },
                    enabled = state.canSave,
                )

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Preview(name = "Изменение профиля", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun EditProfileScreenPreview() {
    CoFlowTheme {
        EditProfileScreen(
            state =
                EditProfileUiState(
                    name = "Елизавета",
                    email = "liza.simendeeva@mail.ru",
                    isLoading = false,
                    isSaving = false,
                ),
            onBackClick = {},
            onNameChange = {},
            onSaveClick = {},
            onNotificationsClick = {},
            hasUnreadNotifications = true,
        )
    }
}
