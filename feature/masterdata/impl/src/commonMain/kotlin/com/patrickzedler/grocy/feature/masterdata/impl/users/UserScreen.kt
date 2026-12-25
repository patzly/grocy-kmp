package com.patrickzedler.grocy.feature.masterdata.impl.users

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.masterdata.PictureChange
import com.patrickzedler.grocy.core.design.component.FloatingToolbarIconButton
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.forms.FormFrame
import com.patrickzedler.grocy.core.forms.GroupItems
import com.patrickzedler.grocy.core.forms.ObjectField
import com.patrickzedler.grocy.core.forms.ObjectFormLoad
import com.patrickzedler.grocy.core.forms.ObjectFormScreen
import com.patrickzedler.grocy.core.forms.PasswordItem
import com.patrickzedler.grocy.core.forms.PictureDialog
import com.patrickzedler.grocy.core.forms.ProductThumbnail
import com.patrickzedler.grocy.core.forms.TextItem
import com.patrickzedler.grocy.core.forms.connectedFields
import com.patrickzedler.grocy.core.forms.fieldErrorText
import com.patrickzedler.grocy.core.forms.fieldItem
import com.patrickzedler.grocy.core.forms.fieldRow
import com.patrickzedler.grocy.core.forms.rowItem
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_edit_attributes
import com.patrickzedler.grocy.core.resources.ic_rounded_image
import com.patrickzedler.grocy.core.resources.product_picture
import com.patrickzedler.grocy.core.resources.product_picture_none
import com.patrickzedler.grocy.core.resources.product_picture_will_delete
import com.patrickzedler.grocy.core.resources.product_picture_will_upload
import com.patrickzedler.grocy.core.resources.products_configure_userfields
import com.patrickzedler.grocy.core.resources.user_change_password
import com.patrickzedler.grocy.core.resources.user_first_name
import com.patrickzedler.grocy.core.resources.user_form_title
import com.patrickzedler.grocy.core.resources.user_form_title_new
import com.patrickzedler.grocy.core.resources.user_last_name
import com.patrickzedler.grocy.core.resources.user_password
import com.patrickzedler.grocy.core.resources.user_password_confirm
import com.patrickzedler.grocy.core.resources.user_password_required
import com.patrickzedler.grocy.core.resources.user_passwords_mismatch
import com.patrickzedler.grocy.core.resources.user_username
import com.patrickzedler.grocy.core.resources.user_username_required
import com.patrickzedler.grocy.feature.masterdata.impl.product.NavigationItem
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Grocy's user form: username and names, the password (behind "Change password" for a saved
 * user), the userfields of the users and the picture.
 */
@Composable
internal fun UserScreen(
    viewModel: UserViewModel,
    frame: FormFrame,
    onConfigureUserfieldsClick: (entity: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPictureDialog by rememberSaveable { mutableStateOf(false) }

    ObjectFormScreen(
        title = stringResource(
            if (viewModel.isNew) Res.string.user_form_title_new else Res.string.user_form_title,
        ),
        viewModel = viewModel,
        frame = frame,
        modifier = modifier,
        objectActionsEnabled = !viewModel.isOwnAccount,
        toolbarActions = {
            FloatingToolbarIconButton(
                painter = painterResource(Res.drawable.ic_rounded_edit_attributes),
                contentDescription = stringResource(Res.string.products_configure_userfields),
                onClick = { onConfigureUserfieldsClick(MasterDataRepository.USERS) },
            )
        },
        trailingContent = { form ->
            segmentedGroup(key = "picture", title = Res.string.product_picture) {
                PictureItem(
                    viewModel = viewModel,
                    change = form.picture,
                    onClick = { showPictureDialog = true },
                )
            }
        },
    ) { form ->
        val errors = viewModel.errors
        val showsPassword = viewModel.isNew || form.changePassword
        segmentedGroup(key = "general") {
            GroupItems(
                // The user's login name and full name belong together
                connectedFields(
                    fieldItem {
                        TextItem(
                            state = form.username,
                            autoFocus = viewModel.isNew,
                            label = stringResource(Res.string.user_username),
                            required = true,
                            error = fieldErrorText(
                                errors[ObjectField.USERNAME],
                                Res.string.user_username_required,
                            ),
                            autoCorrect = false,
                        )
                    },
                    fieldRow(
                        fieldItem {
                            TextItem(
                                state = form.firstName,
                                label = stringResource(Res.string.user_first_name),
                            )
                        },
                        fieldItem {
                            TextItem(
                                state = form.lastName,
                                label = stringResource(Res.string.user_last_name),
                                isLastField = !showsPassword && !viewModel.hasUserfields,
                            )
                        },
                    ),
                ),
            )
        }
        segmentedGroup(key = "password") {
            GroupItems(
                // A new user always needs a password
                if (viewModel.isNew) {
                    null
                } else {
                    rowItem { index, count ->
                        SegmentedSwitchItem(
                            headline = stringResource(Res.string.user_change_password),
                            checked = form.changePassword,
                            onCheckedChange = { viewModel.setChangePassword(form, it) },
                            index = index,
                            count = count,
                        )
                    }
                },
                // The password and its confirmation belong together
                connectedFields(
                    if (showsPassword) {
                        fieldItem {
                            PasswordItem(
                                state = form.password,
                                label = stringResource(Res.string.user_password),
                                required = true,
                                error = fieldErrorText(
                                    errors[ObjectField.PASSWORD],
                                    Res.string.user_password_required,
                                ),
                                requestFocus = viewModel.focusPassword,
                                onFocused = viewModel::onPasswordFocused,
                            )
                        }
                    } else {
                        null
                    },
                    if (showsPassword) {
                        fieldItem {
                            PasswordItem(
                                state = form.passwordConfirm,
                                label = stringResource(Res.string.user_password_confirm),
                                required = true,
                                error = fieldErrorText(
                                    errors[ObjectField.PASSWORD_CONFIRM],
                                    Res.string.user_passwords_mismatch,
                                ),
                                isLastField = !viewModel.hasUserfields,
                            )
                        }
                    } else {
                        null
                    },
                ),
            )
        }
    }

    if (showPictureDialog) {
        val ready = viewModel.load as? ObjectFormLoad.Ready
        val form = ready?.form
        if (form != null) {
            PictureDialog(
                savedFileName = viewModel.original?.pictureFileName,
                change = form.picture,
                loadSavedPicture = { viewModel.loadPicture(maxWidth = PICTURE_WIDTH) },
                onChange = { form.picture = it },
                onDismissRequest = { showPictureDialog = false },
            )
        }
    }
}

/** The picture the user will have, so it shows without opening the dialog. */
@Composable
private fun PictureItem(viewModel: UserViewModel, change: PictureChange, onClick: () -> Unit) {
    val savedFileName = viewModel.original?.pictureFileName
    NavigationItem(
        text = stringResource(Res.string.product_picture),
        supporting = when (change) {
            PictureChange.Delete -> stringResource(Res.string.product_picture_will_delete)
            is PictureChange.Replace -> stringResource(Res.string.product_picture_will_upload)
            // A saved picture needs no note, the item shows it
            PictureChange.Keep -> if (savedFileName == null) {
                stringResource(Res.string.product_picture_none)
            } else {
                null
            }
        },
        iconPainter = painterResource(Res.drawable.ic_rounded_image),
        index = 0,
        count = 1,
        onClick = onClick,
        image = when (change) {
            is PictureChange.Replace -> {
                { ProductThumbnail(key = change, load = { change.bytes }) }
            }
            PictureChange.Keep -> savedFileName?.let { fileName ->
                { ProductThumbnail(key = fileName, load = viewModel::thumbnail) }
            }
            PictureChange.Delete -> null
        },
    )
}

// Grocy's form shows the picture 400 pixels wide, the dialog has room for more
private const val PICTURE_WIDTH = 800
