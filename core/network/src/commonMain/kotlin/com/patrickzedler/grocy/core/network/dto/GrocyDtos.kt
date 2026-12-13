package com.patrickzedler.grocy.core.network.dto

import com.patrickzedler.grocy.core.model.SystemInfo
import com.patrickzedler.grocy.core.model.GrocyPermission
import com.patrickzedler.grocy.core.model.User
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class SystemInfoDto(
    @SerialName("grocy_version") val grocyVersion: GrocyVersionDto,
) {
    fun toModel() = SystemInfo(
        grocyVersion = grocyVersion.version,
        grocyReleaseDate = grocyVersion.releaseDate,
    )
}

@Serializable
internal data class DbChangedTimeDto(
    @SerialName("changed_time") val changedTime: String,
)

@Serializable
internal data class GrocyVersionDto(
    @SerialName("Version") val version: String,
    @SerialName("ReleaseDate") val releaseDate: String,
)

@Serializable
internal data class UserDto(
    val id: Int,
    val username: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("first_name") val firstName: FlexString = null,
    @SerialName("last_name") val lastName: FlexString = null,
    @SerialName("picture_file_name") val pictureFileName: FlexString = null,
) {
    fun toModel() = User(
        id = id,
        username = username,
        displayName = displayName,
        firstName = firstName?.ifEmpty { null },
        lastName = lastName?.ifEmpty { null },
        pictureFileName = pictureFileName?.ifEmpty { null },
    )
}

/** A row of Grocy's `user_permissions`: one permission granted to a user. */
@Serializable
internal data class UserPermissionDto(
    @SerialName("permission_id") val permissionId: FlexInt = null,
)

/** A row of Grocy's `permission_hierarchy`. */
@Serializable
internal data class PermissionDto(
    val id: FlexInt = null,
    val name: String,
    val parent: FlexInt = null,
) {
    fun toModel() = id?.let { GrocyPermission(id = it, name = name, parentId = parent) }
}
