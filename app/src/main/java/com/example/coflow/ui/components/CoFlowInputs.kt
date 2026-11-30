package com.example.coflow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.coflow.ui.theme.CoFlowColors
import com.example.coflow.ui.theme.CoFlowGlassStyles
import com.example.coflow.ui.theme.CoFlowShapes
import com.example.coflow.ui.theme.coFlowAuthFieldColors

@Composable
fun CoFlowGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    leadingIcon: String? = null,
    trailingIcon: String? = null,
    singleLine: Boolean = true,
    maxLength: Int? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onClick: (() -> Unit)? = null, // Если передан, поле работает как селектор (клик по всей области)
    enabled: Boolean = true,
) {
    val isSelector = onClick != null

    Column(modifier = modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                text = label,
                modifier = Modifier.padding(start = 12.dp, bottom = 4.dp),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) CoFlowColors.TextPrimary else CoFlowColors.TextSecondary,
            )
        }

        val containerModifier =
            Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 3.dp,
                    shape = CoFlowShapes.Input,
                    ambientColor = CoFlowGlassStyles.Shadow,
                    spotColor = CoFlowGlassStyles.Shadow,
                ).clip(CoFlowShapes.Input)
                .background(
                    brush =
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    Color.White.copy(alpha = if (enabled) 0.72f else 0.48f),
                                    Color(0xFFF5F8FF).copy(alpha = if (enabled) 0.58f else 0.38f),
                                ),
                        ),
                ).border(
                    width = 1.dp,
                    color = if (enabled) CoFlowGlassStyles.BlueBorder else CoFlowGlassStyles.BlueBorder.copy(alpha = 0.35f),
                    shape = CoFlowShapes.Input,
                )

        if (isSelector) {
            // 100% надежный вариант для селекторов: обычный Box с clickable.
            // Никаких капризов BasicTextField с перехватом фокуса.
            Box(
                modifier = containerModifier.clickable(enabled = enabled) { onClick() },
            ) {
                TextFieldContent(
                    value = value,
                    placeholder = placeholder,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon,
                    singleLine = singleLine,
                    isSelector = true,
                    enabled = enabled,
                )
            }
        } else {
            // Стандартный вариант для редактируемых полей
            BasicTextField(
                value = value,
                onValueChange = { onValueChange(if (maxLength != null) it.take(maxLength) else it) },
                modifier = containerModifier,
                enabled = enabled,
                textStyle =
                    TextStyle(
                        color = if (enabled) CoFlowColors.TextPrimary else CoFlowColors.TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    ),
                cursorBrush = if (enabled) SolidColor(CoFlowColors.Blue) else SolidColor(Color.Transparent),
                singleLine = singleLine,
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                decorationBox = { innerTextField ->
                    TextFieldContent(
                        value = value,
                        placeholder = placeholder,
                        leadingIcon = leadingIcon,
                        trailingIcon = trailingIcon,
                        singleLine = singleLine,
                        isSelector = false,
                        innerTextField = innerTextField,
                        maxLength = maxLength,
                        enabled = enabled,
                    )
                },
            )
        }
    }
}

// Вспомогательный компонент для отрисовки содержимого (иконки + текст)
@Composable
private fun TextFieldContent(
    value: String,
    placeholder: String,
    leadingIcon: String?,
    trailingIcon: String?,
    singleLine: Boolean,
    isSelector: Boolean,
    innerTextField: (@Composable () -> Unit)? = null,
    maxLength: Int? = null,
    enabled: Boolean = true,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (singleLine) 52.dp else 88.dp)
                    .padding(horizontal = 14.dp, vertical = if (singleLine) 10.dp else 12.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        ) {
            if (leadingIcon != null) {
                CoFlowIcon(
                    name = leadingIcon,
                    modifier = Modifier.size(21.dp),
                    color = if (enabled) CoFlowColors.TextPrimary else CoFlowColors.TextSecondary.copy(alpha = 0.6f),
                )
                Spacer(Modifier.width(10.dp))
            }

            Box(modifier = Modifier.weight(1f), contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = if (enabled) CoFlowColors.TextSecondary else CoFlowColors.TextSecondary.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                    )
                }
                if (innerTextField != null) {
                    innerTextField()
                } else {
                    // Для селекторов просто выводим текст как есть
                    Text(
                        text = value,
                        color = if (enabled) CoFlowColors.TextPrimary else CoFlowColors.TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }
            }

            if (trailingIcon != null) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier =
                        Modifier
                            .size(26.dp)
                            .background(Color.White.copy(alpha = 0.65f), CircleShape)
                            .border(1.dp, CoFlowGlassStyles.BlueBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    CoFlowIcon(
                        name = trailingIcon,
                        modifier = Modifier.size(14.dp),
                        color = if (enabled) CoFlowColors.Blue else CoFlowColors.Blue.copy(alpha = 0.4f),
                    )
                }
            }
        }

        if (!isSelector && !singleLine && maxLength != null) {
            Text(
                text = "${value.length}/$maxLength",
                modifier = Modifier.align(Alignment.End).padding(top = 6.dp, end = 14.dp),
                fontSize = 11.sp,
                color = CoFlowColors.TextSecondary,
            )
        }
    }
}

@Composable
fun CoFlowAuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        isError = isError,
        supportingText = supportingText,
        shape = CoFlowShapes.Input,
        colors = coFlowAuthFieldColors(),
    )
}

/**
 * То же стеклянное поле, что [CoFlowGlassTextField], но с любой иконкой
 * Material слева и поддержкой ошибки под полем.
 *
 * Нужен там, где иконка задаётся вектором (`Icons.Outlined.*`), а не именем
 * из [CoFlowIcons]: например, профиль, редактирование профиля,
 * подтверждение пароля при удалении аккаунта.
 */
@Composable
fun ProfileTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            modifier = Modifier.padding(start = 12.dp, bottom = 4.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) CoFlowColors.TextPrimary else CoFlowColors.TextSecondary,
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 3.dp,
                        shape = CoFlowShapes.Input,
                        ambientColor = CoFlowGlassStyles.Shadow,
                        spotColor = CoFlowGlassStyles.Shadow,
                    ).clip(CoFlowShapes.Input)
                    .background(
                        brush =
                            Brush.verticalGradient(
                                colors =
                                    listOf(
                                        Color.White.copy(alpha = 0.72f),
                                        Color(0xFFF5F8FF).copy(alpha = 0.58f),
                                    ),
                            ),
                    ).border(
                        width = 1.dp,
                        color = if (isError) CoFlowColors.Error else CoFlowGlassStyles.BlueBorder,
                        shape = CoFlowShapes.Input,
                    ),
            textStyle =
                TextStyle(
                    color = if (enabled) CoFlowColors.TextPrimary else CoFlowColors.TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                ),
            cursorBrush = if (enabled) SolidColor(CoFlowColors.Blue) else SolidColor(Color.Transparent),
            singleLine = true,
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            decorationBox = { innerTextField ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(21.dp),
                        tint = if (enabled) CoFlowColors.TextSecondary else CoFlowColors.TextSecondary.copy(alpha = 0.5f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(text = placeholder, color = CoFlowColors.TextSecondary, fontSize = 14.sp)
                        }
                        innerTextField()
                    }
                }
            },
        )

        if (supportingText != null) {
            Text(
                text = supportingText,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp),
                fontSize = 11.sp,
                color = if (enabled) CoFlowColors.Error else CoFlowColors.TextSecondary,
            )
        }
    }
}
