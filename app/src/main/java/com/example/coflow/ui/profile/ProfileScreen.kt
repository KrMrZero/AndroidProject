package com.example.coflow.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.coflow.R
import com.example.coflow.ui.components.AccountDeletionBlockedDialog
import com.example.coflow.ui.components.CoFlowGlassCard
import com.example.coflow.ui.components.CoFlowScreenHeader
import com.example.coflow.ui.components.NotificationBell
import com.example.coflow.ui.components.ProfileIconBadge
import com.example.coflow.ui.components.ProfileMenuRow
import com.example.coflow.ui.components.ProfileTextField
import com.example.coflow.ui.theme.CoFlowColors
import com.example.coflow.ui.theme.CoFlowSpacing
import com.example.coflow.ui.theme.CoFlowTheme
import com.example.coflow.ui.theme.coFlowTasksBackgroundBrush

/*
 * Экран «Мой профиль».
 *
 * Уже работает: загрузка имени/почты, выход и удаление аккаунта с подтверждением,
 * переходы в редактирование и уведомления.
 *
 * Доделать:
 * 1) аватар: в карточке иконка, при необходимости — фото из Storage;
 * 2) строки: вынести подписи в strings.xml.
 *
 * Экраны уведомлений лежат в NotificationsScreen.kt / NotificationsViewModel.kt.
 * Общие элементы профиля — в ui/components (CoFlowLayouts.kt, CoFlowInputs.kt).
 */

/**
 * Точка входа экрана «Мой профиль».
 *
 * Навигацию держим снаружи: экран получает колбэки и ничего не знает о NavController.
 * Выход обрабатывается через [ProfileUiState.isLoggedOut] → [onLoggedOut].
 */
@Composable
fun ProfileRoute(
    onNavigateToNotifications: () -> Unit,
    onNavigateToEditProfile: () -> Unit,
    onAccountDeleted: () -> Unit,
    onLoggedOut: () -> Unit,
    hasUnreadNotifications: Boolean = false,
    viewModel: ProfileViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoggedOut) {
        if (state.isLoggedOut) {
            viewModel.consumeLogout()
            onLoggedOut()
        }
    }

    LaunchedEffect(state.isAccountDeleted) {
        if (state.isAccountDeleted) {
            viewModel.consumeAccountDeleted()
            onAccountDeleted()
        }
    }

    // Удаление заблокировано: закрываем окно с паролем и показываем предупреждение.
    LaunchedEffect(state.deletionBlockedProjectTitles) {
        if (state.deletionBlockedProjectTitles.isNotEmpty()) {
            showDeleteDialog = false
            deletePassword = ""
        }
    }

    // Профиль мог измениться на экране редактирования, поэтому перечитываем
    // данные каждый раз, когда экран снова становится активным.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.refresh()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    ProfileScreen(
        state = state,
        hasUnreadNotifications = hasUnreadNotifications,
        onEditProfileClick = onNavigateToEditProfile,
        onNotificationsClick = onNavigateToNotifications,
        onLogoutClick = { showLogoutDialog = true },
        onDeleteAccountClick = { showDeleteDialog = true },
    )

    // Подтверждение выхода из аккаунта
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(text = stringResource(R.string.profile_logout_dialog_title), color = CoFlowColors.TextPrimary) },
            text = {
                Text(
                    text = stringResource(R.string.profile_logout_dialog_message),
                    fontSize = 13.sp,
                    color = CoFlowColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout()
                    },
                ) {
                    Text(text = stringResource(R.string.profile_logout_confirm), color = CoFlowColors.Blue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(text = stringResource(R.string.common_cancel), color = CoFlowColors.TextSecondary)
                }
            },
            containerColor = Color(0xFFF4F7FF),
        )
    }

    // Подтверждение удаления аккаунта
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!state.isDeletingAccount) {
                    showDeleteDialog = false
                    deletePassword = ""
                    viewModel.consumeDeleteAccountError()
                }
            },
            title = { Text(text = stringResource(R.string.profile_delete_dialog_title), color = CoFlowColors.TextPrimary) },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.profile_delete_dialog_message),
                        fontSize = 13.sp,
                        color = CoFlowColors.TextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    ProfileTextField(
                        value = deletePassword,
                        onValueChange = {
                            deletePassword = it
                            viewModel.consumeDeleteAccountError()
                        },
                        label = stringResource(R.string.profile_delete_password_label),
                        placeholder = stringResource(R.string.profile_delete_password_placeholder),
                        leadingIcon = Icons.Outlined.Lock,
                        isError = state.deleteAccountError != null,
                        supportingText = state.deleteAccountError,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteAccount(deletePassword) },
                    enabled = !state.isDeletingAccount && deletePassword.isNotBlank(),
                ) {
                    Text(
                        text =
                            stringResource(
                                if (state.isDeletingAccount) R.string.profile_delete_in_progress else R.string.profile_delete_confirm,
                            ),
                        color = CoFlowColors.Error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        deletePassword = ""
                        viewModel.consumeDeleteAccountError()
                    },
                    enabled = !state.isDeletingAccount,
                ) {
                    Text(text = stringResource(R.string.common_cancel), color = CoFlowColors.Blue)
                }
            },
            containerColor = Color(0xFFF4F7FF),
        )
    }

    // Удаление заблокировано: пользователь — последний админ в проектах
    if (state.isDeletionBlocked) {
        AccountDeletionBlockedDialog(
            projectTitles = state.deletionBlockedProjectTitles,
            onDismiss = { viewModel.consumeDeletionBlocked() },
        )
    }
}

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onEditProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    hasUnreadNotifications: Boolean = false,
) {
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
                    .padding(horizontal = CoFlowSpacing.ScreenHorizontal),
        ) {
            CoFlowScreenHeader(
                title = stringResource(R.string.profile_header),
                subtitle = stringResource(R.string.profile_subtitle),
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
                // Карточка пользователя с переходом в редактирование
                ProfileUserCard(
                    name = state.name,
                    email = state.email,
                    isLoading = state.isLoading,
                    onClick = onEditProfileClick,
                )

                // Действия с аккаунтом
                CoFlowGlassCard(modifier = Modifier.fillMaxWidth()) {
                    ProfileMenuRow(
                        title = stringResource(R.string.profile_action_logout),
                        onClick = onLogoutClick,
                        trailing = { ProfileIconBadge(icon = Icons.AutoMirrored.Outlined.Logout) },
                    )
                }

                // Удаление аккаунта
                CoFlowGlassCard(modifier = Modifier.fillMaxWidth()) {
                    ProfileMenuRow(
                        title = stringResource(R.string.profile_action_delete),
                        leadingIcon = Icons.Outlined.DeleteOutline,
                        iconTint = CoFlowColors.Error,
                        titleColor = CoFlowColors.Error,
                        onClick = onDeleteAccountClick,
                    )
                }

                if (state.errorMessage != null) {
                    Text(
                        text = state.errorMessage,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        fontSize = 12.sp,
                        color = CoFlowColors.Error,
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** Карточка пользователя: аватар, имя, почта и кнопка редактирования. */
@Composable
private fun ProfileUserCard(
    name: String,
    email: String,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    CoFlowGlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(CoFlowColors.Blue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                // TODO(профиль): сейчас заглушка-иконка.
                //  Если нужны фото — поле avatarUrl в UserModel + загрузка в Firebase Storage.
                Icon(
                    imageVector = Icons.Outlined.PersonOutline,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = CoFlowColors.Blue,
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = CoFlowColors.Blue,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = name.ifBlank { stringResource(R.string.profile_fallback_name) },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = CoFlowColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = email.ifBlank { stringResource(R.string.profile_no_email) },
                        fontSize = 12.sp,
                        color = CoFlowColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            ProfileIconBadge(icon = Icons.Outlined.Edit)
        }
    }
}

@Preview(name = "Мой профиль", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ProfileScreenPreview() {
    CoFlowTheme {
        ProfileScreen(
            state =
                ProfileUiState(
                    name = "Елизавета",
                    email = "liza.simendeeva@mail.ru",
                    isLoading = false,
                ),
            onEditProfileClick = {},
            onNotificationsClick = {},
            onLogoutClick = {},
            onDeleteAccountClick = {},
        )
    }
}
