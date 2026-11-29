package com.homesphere.tv.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "family_profiles")
data class FamilyProfile(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val type: ProfileType,
    val age: Int? = null,
    val avatarId: Int,
    val isActive: Boolean = false,
    val pinCode: String? = null
)

enum class ProfileType {
    PARENT,
    CHILD
}
