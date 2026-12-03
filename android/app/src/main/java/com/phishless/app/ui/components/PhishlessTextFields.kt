package com.phishless.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillNode
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalAutofill
import androidx.compose.ui.platform.LocalAutofillTree
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.phishless.app.R
import com.phishless.app.ui.theme.PhishlessTheme

enum class PhishlessAutofillKind {
    NONE,
    PERSON_NAME,
    EMAIL,
    PASSWORD,
    NEW_PASSWORD,
}

@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.phishlessAutofill(
    kind: PhishlessAutofillKind,
    onFill: (String) -> Unit,
): Modifier {
    val autofillTypes = when (kind) {
        PhishlessAutofillKind.NONE -> return this
        PhishlessAutofillKind.PERSON_NAME -> listOf(AutofillType.PersonFullName)
        PhishlessAutofillKind.EMAIL -> listOf(AutofillType.EmailAddress)
        PhishlessAutofillKind.PASSWORD -> listOf(AutofillType.Password)
        PhishlessAutofillKind.NEW_PASSWORD -> listOf(AutofillType.NewPassword)
    }
    return composed {
        val currentOnFill by rememberUpdatedState(onFill)
        val autofill = LocalAutofill.current
        val autofillTree = LocalAutofillTree.current
        val node = remember(autofillTypes) {
            AutofillNode(
                autofillTypes = autofillTypes,
                onFill = { value -> currentOnFill(value) },
            )
        }
        DisposableEffect(autofillTree, node) {
            autofillTree += node
            onDispose {
                autofillTree.children.remove(node.id)
            }
        }
        this
            .onGloballyPositioned { coords ->
                node.boundingBox = coords.boundsInWindow()
            }
            .onFocusChanged { focusState ->
                if (autofill != null) {
                    if (focusState.isFocused) {
                        autofill.requestAutofillForNode(node)
                    } else {
                        autofill.cancelAutofillForNode(node)
                    }
                }
            }
    }
}

@Composable
fun PhishlessTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    helperText: String? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    autofillKind: PhishlessAutofillKind = PhishlessAutofillKind.NONE,
) {
    val hasError = !errorText.isNullOrBlank()

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge,
            enabled = enabled,
            singleLine = singleLine,
            isError = hasError,
            visualTransformation = visualTransformation,
            trailingIcon = trailingIcon,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = capitalization,
                imeAction = imeAction,
            ),
            keyboardActions = keyboardActions,
            shape = MaterialTheme.shapes.small,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                errorBorderColor = MaterialTheme.colorScheme.error,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
            supportingText = if (hasError || !helperText.isNullOrBlank()) {
                {
                    if (hasError) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_error_circle),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = errorText!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else if (!helperText.isNullOrBlank()) {
                        Text(
                            text = helperText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            } else {
                null
            },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .phishlessAutofill(kind = autofillKind, onFill = onValueChange),
        )
    }
}

@Composable
fun PhishlessPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    helperText: String? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    isNewPassword: Boolean = false,
    imeAction: ImeAction = ImeAction.Done,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    PhishlessTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        helperText = helperText,
        errorText = errorText,
        enabled = enabled,
        singleLine = true,
        keyboardType = KeyboardType.Password,
        imeAction = imeAction,
        keyboardActions = keyboardActions,
        visualTransformation = if (passwordVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        autofillKind = if (isNewPassword) {
            PhishlessAutofillKind.NEW_PASSWORD
        } else {
            PhishlessAutofillKind.PASSWORD
        },
        trailingIcon = {
            IconButton(
                onClick = { passwordVisible = !passwordVisible },
                modifier = Modifier.defaultMinSize(
                    minWidth = PhishlessTheme.spacing.touchMin,
                    minHeight = PhishlessTheme.spacing.touchMin,
                ),
            ) {
                Icon(
                    painter = painterResource(
                        id = if (passwordVisible) {
                            R.drawable.ic_visibility_off
                        } else {
                            R.drawable.ic_visibility_on
                        },
                    ),
                    contentDescription = stringResource(
                        id = if (passwordVisible) {
                            R.string.cd_hide_password
                        } else {
                            R.string.cd_show_password
                        },
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}
