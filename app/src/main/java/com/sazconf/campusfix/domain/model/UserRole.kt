package com.sazconf.campusfix.domain.model

enum class UserRole(val displayName: String) {
    REPORTER("Reporter"),
    ADMIN("Administrator"),
    TECHNICIAN("Technician");

    companion object {
        fun fromApiValue(value: String?): UserRole? {
            val normalized = value?.trim()?.uppercase() ?: return null
            return entries.firstOrNull { it.name == normalized }
        }
    }
}
