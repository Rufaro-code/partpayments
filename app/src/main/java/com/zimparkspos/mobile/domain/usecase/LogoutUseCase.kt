package com.zimparkspos.mobile.domain.usecase

import com.zimparkspos.mobile.core.session.SessionManager
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val sessionManager: SessionManager
) {
    suspend operator fun invoke() {
        sessionManager.logout()
    }
}