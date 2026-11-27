package com.hosteday.sdk.sample.features.user.viewmodels

import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.sample.core.localization.AppStrings
import com.hosteday.sdk.sample.core.viewmodels.BaseHostedayViewModel

class UserViewModel : BaseHostedayViewModel() {

    fun updateProfileName(newName: String, strings: AppStrings) {
        if (newName.isBlank()) return
        executeSafely(strings, strings.profileUpdatedSuccess) {
            Hosteday.auth.updateProfile(name = newName.trim())
        }
    }

    fun uploadDummyAvatar(strings: AppStrings) {
        executeSafely(strings, strings.avatarUpdatedSuccess) {
            val dummyBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="
            Hosteday.auth.updateAvatar(base64Data = dummyBase64, fileExtension = "png")
        }
    }

    fun sendVerificationEmail(strings: AppStrings) {
        executeSafely(strings, strings.verificationSentSuccess) {
            Hosteday.auth.sendEmailVerification()
        }
    }

    fun sendPasswordResetEmail(strings: AppStrings) {
        executeSafely(strings, strings.passwordResetSent) {
            Hosteday.auth.sendCurrentUserPasswordResetEmail()
        }
    }

    fun deleteAccount(strings: AppStrings) {
        executeSafely(strings, strings.accountDeletedSuccess) {
            Hosteday.auth.deleteUser()
        }
    }
}
