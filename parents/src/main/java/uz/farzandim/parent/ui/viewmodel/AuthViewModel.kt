package uz.farzandim.parent.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import uz.farzandim.parent.data.local.SessionManager
import uz.farzandim.parent.data.model.SavedAccount
import uz.farzandim.parent.data.model.SchoolDto
import uz.farzandim.parent.data.model.VerifyParentAccessCodeResponse
import uz.farzandim.parent.data.model.normalizeAccessCode
import uz.farzandim.parent.data.repository.AuthRepository

sealed interface AuthUiState {
    object Idle : AuthUiState
    object Loading : AuthUiState
    object Authenticated : AuthUiState
    data class Error(val message: String) : AuthUiState
}

sealed interface AccessCodeState {
    object Idle : AccessCodeState
    object Verifying : AccessCodeState
    data class Verified(val code: String, val preview: VerifyParentAccessCodeResponse) : AccessCodeState
    object Redeeming : AccessCodeState
    data class Error(
        val message: String,
        val preview: VerifyParentAccessCodeResponse? = null,
        val code: String = ""
    ) : AccessCodeState
}

class AuthViewModel(
    private val repository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _accessCodeState = MutableStateFlow<AccessCodeState>(AccessCodeState.Idle)
    val accessCodeState: StateFlow<AccessCodeState> = _accessCodeState.asStateFlow()

    private val _availableSchools = MutableStateFlow<List<SchoolDto>>(emptyList())
    val availableSchools: StateFlow<List<SchoolDto>> = _availableSchools.asStateFlow()

    private val _isLoadingSchools = MutableStateFlow(false)
    val isLoadingSchools: StateFlow<Boolean> = _isLoadingSchools.asStateFlow()

    init {
        loadSchools()
    }

    fun loadSchools() {
        viewModelScope.launch {
            _isLoadingSchools.value = true
            val result = repository.getSchools()
            result.onSuccess { list ->
                _availableSchools.value = list
            }
            _isLoadingSchools.value = false
        }
    }

    fun selectSchool(school: SchoolDto) {
        viewModelScope.launch {
            repository.selectSchool(school)
        }
    }

    val subdomain: StateFlow<String> = sessionManager.subdomainFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionManager.DEFAULT_SUBDOMAIN)

    val schoolName: StateFlow<String?> = sessionManager.schoolNameFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val isPinSet: StateFlow<Boolean?> = sessionManager.isPinSetFlow
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val biometricEnabled: StateFlow<Boolean> = sessionManager.biometricEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val userFullName: StateFlow<String> = sessionManager.userFullNameFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val userFirstName: StateFlow<String> = sessionManager.userFirstNameFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "Ota-ona")

    val userPassport: StateFlow<String?> = sessionManager.userPassportFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val autoLockMinutes: StateFlow<Int> = sessionManager.autoLockMinutesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 5)

    val passwordResetRequired: StateFlow<Boolean> = sessionManager.passwordResetRequiredFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _lastLoginPassword = MutableStateFlow<String?>(null)
    val lastLoginPassword: StateFlow<String?> = _lastLoginPassword.asStateFlow()

    val language: StateFlow<String> = sessionManager.languageFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "uz")

    val isAuthenticated: StateFlow<Boolean?> = sessionManager.tokenFlow
        .map<String?, Boolean?> { !it.isNullOrBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val savedAccounts: StateFlow<List<SavedAccount>> = sessionManager.savedAccountsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeAccountKey: StateFlow<String?> = sessionManager.activeAccountKeyFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun loginWithPassport(passport: String, password: String) {
        if (passport.isBlank()) {
            _uiState.value = AuthUiState.Error("Pasport seriyasi va raqamini kiriting")
            return
        }
        if (password.isBlank()) {
            _uiState.value = AuthUiState.Error("Parolni kiriting")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            repository.loginWithPassport(passport, password)
                .onSuccess { resp ->
                    _lastLoginPassword.value = if (resp.user.passwordResetRequired) password else null
                    _uiState.value = AuthUiState.Authenticated
                }
                .onFailure {
                    _uiState.value = AuthUiState.Error(it.message ?: "Kirishda xatolik yuz berdi")
                }
        }
    }

    fun saveSubdomain(subdomain: String) {
        viewModelScope.launch {
            repository.saveSubdomain(subdomain)
        }
    }

    fun saveBaseUrl(url: String) {
        viewModelScope.launch {
            repository.saveBaseUrl(url)
        }
    }

    fun setPin(pin: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.setPin(pin)
            onComplete()
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        return repository.verifyPin(pin)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricEnabled(enabled)
        }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            repository.setLanguage(lang)
        }
    }

    fun setAutoLockMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setAutoLockMinutes(minutes)
        }
    }

    fun changePassword(
        oldPassword: String,
        newPassword: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.changePassword(oldPassword, newPassword)
            if (result.isSuccess) {
                _lastLoginPassword.value = null
            }
            onResult(result)
        }
    }

    fun skipFirstLoginPasswordChange() {
        _lastLoginPassword.value = null
    }

    fun switchAccount(accountKey: String, onSwitched: () -> Unit = {}) {
        viewModelScope.launch {
            repository.switchAccount(accountKey)
                .onSuccess {
                    _uiState.value = AuthUiState.Idle
                    onSwitched()
                }
        }
    }

    fun removeAccount(accountKey: String, onResult: (hasRemainingAccount: Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val remaining = repository.removeAccount(accountKey)
            if (remaining == null) {
                _uiState.value = AuthUiState.Idle
            }
            onResult(remaining != null)
        }
    }

    fun cancelAddAccount(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.restoreActiveAccountTenant()
            _uiState.value = AuthUiState.Idle
            onComplete()
        }
    }

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.logout()
            } catch (e: Exception) {
                android.util.Log.e("AuthViewModel", "Logout error in repository", e)
            } finally {
                _lastLoginPassword.value = null
                _uiState.value = AuthUiState.Idle
                onComplete()
            }
        }
    }

    fun verifyAccessCode(rawCode: String) {
        val clean = normalizeAccessCode(rawCode)
        if (clean.length != 6) {
            _accessCodeState.value = AccessCodeState.Error("6 xonali kirish kodini to'liq kiriting")
            return
        }
        viewModelScope.launch {
            _accessCodeState.value = AccessCodeState.Verifying
            repository.verifyParentAccessCode(clean).fold(
                onSuccess = { res ->
                    _accessCodeState.value = AccessCodeState.Verified(clean, res)
                },
                onFailure = { err ->
                    _accessCodeState.value = AccessCodeState.Error(err.message ?: "Kod topilmadi yoki muddati tugagan")
                }
            )
        }
    }

    fun redeemAccessCode(
        code: String,
        password: String,
        confirmPassword: String,
        phone: String,
        preview: VerifyParentAccessCodeResponse?
    ) {
        if (password.length < 4) {
            _accessCodeState.value = AccessCodeState.Error(
                message = "Parol kamida 4 ta belgidan iborat bo'lishi kerak",
                preview = preview,
                code = code
            )
            return
        }
        if (password != confirmPassword) {
            _accessCodeState.value = AccessCodeState.Error(
                message = "Parollar bir-biriga mos kelmadi",
                preview = preview,
                code = code
            )
            return
        }
        viewModelScope.launch {
            _accessCodeState.value = AccessCodeState.Redeeming
            repository.redeemParentAccessCode(code, password, phone).fold(
                onSuccess = {
                    _accessCodeState.value = AccessCodeState.Idle
                    _lastLoginPassword.value = null
                    _uiState.value = AuthUiState.Authenticated
                },
                onFailure = { err ->
                    _accessCodeState.value = AccessCodeState.Error(
                        message = err.message ?: "Kirishda xatolik yuz berdi",
                        preview = preview,
                        code = code
                    )
                }
            )
        }
    }

    fun resetAccessCodeState() {
        _accessCodeState.value = AccessCodeState.Idle
    }

    fun resetState() {
        _uiState.value = AuthUiState.Idle
    }
}
