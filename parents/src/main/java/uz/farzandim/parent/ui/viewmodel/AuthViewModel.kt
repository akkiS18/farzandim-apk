package uz.farzandim.parent.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import uz.farzandim.parent.data.local.SessionManager
import uz.farzandim.parent.data.model.GlobalChildDto
import uz.farzandim.parent.data.model.GlobalUserDto
import uz.farzandim.parent.data.model.LinkedSchoolDto
import uz.farzandim.parent.data.model.MergeSuggestionDto
import uz.farzandim.parent.data.model.SavedAccount
import uz.farzandim.parent.data.model.SchoolDto
import uz.farzandim.parent.data.model.SchoolStudentCandidateDto
import uz.farzandim.parent.data.model.VerifyParentAccessCodeResponse
import uz.farzandim.parent.data.model.normalizeAccessCode
import uz.farzandim.parent.data.model.normalizePublicUsername
import uz.farzandim.parent.data.repository.AuthRepository

sealed interface UsernameCheckState {
    object Idle : UsernameCheckState
    data class Checking(val username: String) : UsernameCheckState
    data class Available(val username: String, val message: String) : UsernameCheckState
    data class Unavailable(val username: String, val message: String) : UsernameCheckState
    data class Error(val username: String, val message: String) : UsernameCheckState
}

sealed interface PublicAuthState {
    object Idle : PublicAuthState
    object Loading : PublicAuthState
    object Success : PublicAuthState
    data class Error(val message: String) : PublicAuthState
}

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

    private val _usernameCheckState = MutableStateFlow<UsernameCheckState>(UsernameCheckState.Idle)
    val usernameCheckState: StateFlow<UsernameCheckState> = _usernameCheckState.asStateFlow()

    private val _publicAuthState = MutableStateFlow<PublicAuthState>(PublicAuthState.Idle)
    val publicAuthState: StateFlow<PublicAuthState> = _publicAuthState.asStateFlow()

    private var usernameCheckJob: Job? = null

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

    val userRole: StateFlow<String?> = sessionManager.userRoleFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val autoLockMinutes: StateFlow<Int> = sessionManager.autoLockMinutesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 5)

    val passwordResetRequired: StateFlow<Boolean> = sessionManager.passwordResetRequiredFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _lastLoginPassword = MutableStateFlow<String?>(null)
    val lastLoginPassword: StateFlow<String?> = _lastLoginPassword.asStateFlow()

    private val _showPasswordChangePopup = MutableStateFlow(false)
    val showPasswordChangePopup: StateFlow<Boolean> = _showPasswordChangePopup.asStateFlow()

    val language: StateFlow<String> = sessionManager.languageFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "uz")

    val isAuthenticated: StateFlow<Boolean?> = sessionManager.tokenFlow
        .map<String?, Boolean?> { !it.isNullOrBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val savedAccounts: StateFlow<List<SavedAccount>> = sessionManager.savedAccountsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeAccountKey: StateFlow<String?> = sessionManager.activeAccountKeyFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // --- Global Google Parent Account State ---
    val isGlobalAuthenticated: StateFlow<Boolean?> = sessionManager.globalTokenFlow
        .map<String?, Boolean?> { !it.isNullOrBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val globalUser: StateFlow<GlobalUserDto?> = sessionManager.globalUserFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val activeGlobalChildId: StateFlow<String?> = sessionManager.activeGlobalChildIdFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _globalChildren = MutableStateFlow<List<GlobalChildDto>>(emptyList())
    val globalChildren: StateFlow<List<GlobalChildDto>> = _globalChildren.asStateFlow()

    private val _linkedSchools = MutableStateFlow<List<LinkedSchoolDto>>(emptyList())
    val linkedSchools: StateFlow<List<LinkedSchoolDto>> = _linkedSchools.asStateFlow()

    private val _unattachedSchoolStudents = MutableStateFlow<List<SchoolStudentCandidateDto>>(emptyList())
    val unattachedSchoolStudents: StateFlow<List<SchoolStudentCandidateDto>> = _unattachedSchoolStudents.asStateFlow()

    private val _pendingMergeSuggestions = MutableStateFlow<List<MergeSuggestionDto>>(emptyList())
    val pendingMergeSuggestions: StateFlow<List<MergeSuggestionDto>> = _pendingMergeSuggestions.asStateFlow()

    private val _globalActionLoading = MutableStateFlow(false)
    val globalActionLoading: StateFlow<Boolean> = _globalActionLoading.asStateFlow()

    private val _globalActionError = MutableStateFlow<String?>(null)
    val globalActionError: StateFlow<String?> = _globalActionError.asStateFlow()

    private val _globalAuthLoading = MutableStateFlow(false)
    val globalAuthLoading: StateFlow<Boolean> = _globalAuthLoading.asStateFlow()

    private val _globalAuthError = MutableStateFlow<String?>(null)
    val globalAuthError: StateFlow<String?> = _globalAuthError.asStateFlow()

    private val _activeGlobalGamesAccount = MutableStateFlow<SavedAccount?>(null)
    val activeGlobalGamesAccount: StateFlow<SavedAccount?> = _activeGlobalGamesAccount.asStateFlow()

    private val _isSwitchingChild = MutableStateFlow(false)
    val isSwitchingChild: StateFlow<Boolean> = _isSwitchingChild.asStateFlow()

    fun loginWithGoogle(idToken: String) {
        viewModelScope.launch {
            _globalAuthLoading.value = true
            _globalAuthError.value = null
            repository.loginWithGoogle(idToken)
                .onSuccess { res ->
                    _globalChildren.value = res.children
                    _linkedSchools.value = res.linkedSchools
                    _unattachedSchoolStudents.value = res.unattachedSchoolStudents
                    _pendingMergeSuggestions.value = res.pendingMergeSuggestions
                    val preferredChildId = activeGlobalChildId.value
                        ?.takeIf { id -> res.children.any { it.id == id } }
                        ?: res.children.firstOrNull()?.id
                    if (preferredChildId != null) {
                        selectGlobalChild(preferredChildId)
                    }
                }
                .onFailure { err ->
                    val msg = err.message ?: "Google bilan kirishda xatolik yuz berdi"
                    _globalAuthError.value = msg
                }
            _globalAuthLoading.value = false
        }
    }

    fun refreshGlobalMe(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _globalActionLoading.value = true
            repository.fetchGlobalMe()
                .onSuccess { res ->
                    _globalChildren.value = res.children
                    _linkedSchools.value = res.linkedSchools
                    _unattachedSchoolStudents.value = res.unattachedSchoolStudents
                    _pendingMergeSuggestions.value = res.pendingMergeSuggestions
                    val currentId = activeGlobalChildId.value
                    val resolved = currentId?.takeIf { id -> res.children.any { it.id == id } }
                        ?: res.children.firstOrNull()?.id
                    if (resolved != null) {
                        val targetChild = res.children.firstOrNull { it.id == resolved }
                        if (resolved != currentId) {
                            repository.setActiveGlobalChildId(resolved)
                        }
                        if (targetChild != null) {
                            activateSessionForChild(targetChild)
                        }
                    } else {
                        _activeGlobalGamesAccount.value = null
                    }
                }
                .onFailure { err ->
                    _globalActionError.value = err.message
                }
            _globalActionLoading.value = false
            onComplete()
        }
    }

    private suspend fun activateSessionForChild(child: GlobalChildDto) {
        if (child.isSchoolLinked && !child.schoolId.isNullOrBlank()) {
            repository.activateSchoolSession(child.schoolId)
                .onFailure { err ->
                    _globalActionError.value = err.message ?: "Maktab sessiyasini ochishda xatolik"
                }
            _activeGlobalGamesAccount.value = null
        } else {
            repository.createGlobalGamesSession(child.id)
                .onSuccess { resp ->
                    val childObj = resp.child ?: child
                    val sid = resp.schoolId.ifBlank { SavedAccount.PUBLIC_SCHOOL_ID }
                    val playerId = resp.studentId.toInt().takeIf { it > 0 }
                        ?: child.publicGamesStudentId.toInt()
                    _activeGlobalGamesAccount.value = SavedAccount(
                        accountKey = SavedAccount.buildKey(sid, playerId),
                        userId = playerId,
                        firstName = childObj.firstName,
                        lastName = childObj.lastName,
                        role = resp.role.ifBlank { SavedAccount.PUBLIC_GAME_ROLE },
                        passport = null,
                        username = null,
                        schoolId = sid,
                        schoolName = childObj.schoolName.ifBlank { "Farzandim Games" },
                        subdomain = childObj.schoolSubdomain.ifBlank { sid },
                        token = resp.token,
                        refreshToken = null
                    )
                }
                .onFailure { err ->
                    _globalActionError.value = err.message ?: "O'yin sessiyasini ochishda xatolik"
                }
        }
    }

    fun selectGlobalChild(childId: String) {
        val child = _globalChildren.value.firstOrNull { it.id == childId } ?: return
        viewModelScope.launch {
            _isSwitchingChild.value = true
            _globalActionError.value = null
            repository.setActiveGlobalChildId(child.id)
            activateSessionForChild(child)
            _isSwitchingChild.value = false
        }
    }

    fun createGlobalChild(
        firstName: String,
        lastName: String,
        gradeLevel: Int,
        onResult: (Result<GlobalChildDto>) -> Unit = {}
    ) {
        if (firstName.isBlank()) {
            val err = Exception("Farzand ismini kiriting")
            _globalActionError.value = err.message
            onResult(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _globalActionLoading.value = true
            _globalActionError.value = null
            val result = repository.createGlobalChild(firstName, lastName, gradeLevel)
            result.onSuccess { res ->
                _globalChildren.value = res.children.ifEmpty { _globalChildren.value + res.child }
                repository.setActiveGlobalChildId(res.child.id)
                activateSessionForChild(res.child)
                onResult(Result.success(res.child))
            }.onFailure { err ->
                _globalActionError.value = err.message ?: "Farzand profilini yaratishda xatolik"
                onResult(Result.failure(err))
            }
            _globalActionLoading.value = false
        }
    }

    fun rotateChildShareKey(childId: String, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            _globalActionLoading.value = true
            _globalActionError.value = null
            repository.rotateGlobalChildShareKey(childId)
                .onSuccess { res ->
                    _globalChildren.value = _globalChildren.value.map { ch ->
                        if (ch.id == childId) ch.copy(shareKey = res.keyCode) else ch
                    }
                    onResult(Result.success(res.keyCode))
                }
                .onFailure { err ->
                    _globalActionError.value = err.message ?: "Kalitni yangilashda xatolik"
                    onResult(Result.failure(err))
                }
            _globalActionLoading.value = false
        }
    }

    fun linkByKey(rawKey: String, onSuccess: (type: String, hasSuggestionsOrStudents: Boolean) -> Unit = { _, _ -> }) {
        if (rawKey.trim().length < 6) {
            _globalActionError.value = "Kalit kodini to'liq kiriting"
            return
        }
        viewModelScope.launch {
            _globalActionLoading.value = true
            _globalActionError.value = null
            repository.linkByKey(rawKey)
                .onSuccess { res ->
                    if (res.children.isNotEmpty()) {
                        _globalChildren.value = res.children
                    }
                    res.school?.let { sch ->
                        _linkedSchools.value = (_linkedSchools.value.filterNot { it.schoolId == sch.schoolId }) + sch
                    }
                    if (res.mergeSuggestions.isNotEmpty() || res.schoolStudents.isNotEmpty()) {
                        _pendingMergeSuggestions.value = res.mergeSuggestions
                        _unattachedSchoolStudents.value = res.schoolStudents
                    } else if (res.child != null) {
                        repository.setActiveGlobalChildId(res.child.id)
                        activateSessionForChild(res.child)
                    }
                    refreshGlobalMe()
                    onSuccess(
                        res.type,
                        res.mergeSuggestions.isNotEmpty() || res.schoolStudents.isNotEmpty()
                    )
                }
                .onFailure { err ->
                    _globalActionError.value = err.message ?: "Kalit topilmadi yoki muddati tugagan"
                }
            _globalActionLoading.value = false
        }
    }

    fun linkSchoolByPassport(
        schoolId: String,
        documentNo: String,
        phone: String,
        password: String,
        onSuccess: (hasSuggestionsOrStudents: Boolean) -> Unit = {}
    ) {
        if (documentNo.isBlank() && phone.isBlank()) {
            _globalActionError.value = "Pasport seriyasi yoki telefon raqamini kiriting"
            return
        }
        if (password.isBlank()) {
            _globalActionError.value = "Parolni kiriting"
            return
        }
        viewModelScope.launch {
            _globalActionLoading.value = true
            _globalActionError.value = null
            repository.linkSchoolByPassport(schoolId, documentNo, phone, password)
                .onSuccess { res ->
                    res.school?.let { sch ->
                        _linkedSchools.value = (_linkedSchools.value.filterNot { it.schoolId == sch.schoolId }) + sch
                    }
                    if (res.children.isNotEmpty()) {
                        _globalChildren.value = res.children
                    }
                    _pendingMergeSuggestions.value = res.mergeSuggestions
                    _unattachedSchoolStudents.value = res.schoolStudents
                    onSuccess(res.mergeSuggestions.isNotEmpty() || res.schoolStudents.isNotEmpty())
                }
                .onFailure { err ->
                    _globalActionError.value = err.message ?: "Maktab hisobini ulab bo'lmadi"
                }
            _globalActionLoading.value = false
        }
    }

    fun mergeGlobalChild(
        globalChildId: String,
        schoolId: String,
        schoolStudentId: Int,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _globalActionLoading.value = true
            _globalActionError.value = null
            repository.mergeGlobalChild(globalChildId, schoolId, schoolStudentId)
                .onSuccess { res ->
                    _globalChildren.value = res.children
                    _pendingMergeSuggestions.value = _pendingMergeSuggestions.value.filterNot {
                        it.globalChildId == globalChildId ||
                            (it.schoolId == schoolId && it.schoolStudentId == schoolStudentId)
                    }
                    _unattachedSchoolStudents.value = _unattachedSchoolStudents.value.filterNot {
                        it.schoolId == schoolId && it.schoolStudentId == schoolStudentId
                    }
                    val mergedChild = res.children.firstOrNull { it.id == globalChildId }
                    if (mergedChild != null) {
                        repository.setActiveGlobalChildId(mergedChild.id)
                        activateSessionForChild(mergedChild)
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _globalActionError.value = err.message ?: "Birlashtirishda xatolik yuz berdi"
                }
            _globalActionLoading.value = false
        }
    }

    fun attachSchoolStudentSeparate(
        schoolId: String,
        schoolStudentId: Int,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _globalActionLoading.value = true
            _globalActionError.value = null
            repository.attachSchoolStudentSeparate(schoolId, schoolStudentId)
                .onSuccess { res ->
                    _globalChildren.value = res.children
                    _pendingMergeSuggestions.value = _pendingMergeSuggestions.value.filterNot {
                        it.schoolId == schoolId && it.schoolStudentId == schoolStudentId
                    }
                    _unattachedSchoolStudents.value = _unattachedSchoolStudents.value.filterNot {
                        it.schoolId == schoolId && it.schoolStudentId == schoolStudentId
                    }
                    val target = res.children.firstOrNull { it.id == res.childId }
                    if (target != null && activeGlobalChildId.value == null) {
                        repository.setActiveGlobalChildId(target.id)
                        activateSessionForChild(target)
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _globalActionError.value = err.message ?: "O'quvchini qo'shishda xatolik yuz berdi"
                }
            _globalActionLoading.value = false
        }
    }

    fun clearGlobalError() {
        _globalActionError.value = null
        _globalAuthError.value = null
    }

    fun logoutGlobal(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.logoutGlobal()
            } catch (e: Exception) {
                android.util.Log.e("AuthViewModel", "Global logout error", e)
            } finally {
                _globalChildren.value = emptyList()
                _linkedSchools.value = emptyList()
                _unattachedSchoolStudents.value = emptyList()
                _pendingMergeSuggestions.value = emptyList()
                _activeGlobalGamesAccount.value = null
                _globalActionError.value = null
                _globalAuthError.value = null
                _lastLoginPassword.value = null
                _showPasswordChangePopup.value = false
                _uiState.value = AuthUiState.Idle
                onComplete()
            }
        }
    }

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
                    _showPasswordChangePopup.value = resp.user.passwordResetRequired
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
                _showPasswordChangePopup.value = false
            }
            onResult(result)
        }
    }

    fun dismissPasswordChangePopup() {
        _showPasswordChangePopup.value = false
    }

    fun switchAccount(accountKey: String, onSwitched: () -> Unit = {}) {
        viewModelScope.launch {
            repository.switchAccount(accountKey)
                .onSuccess {
                    _lastLoginPassword.value = null
                    _showPasswordChangePopup.value = false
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
                _showPasswordChangePopup.value = false
                usernameCheckJob?.cancel()
                _usernameCheckState.value = UsernameCheckState.Idle
                _publicAuthState.value = PublicAuthState.Idle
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
                    _showPasswordChangePopup.value = false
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

    fun checkPublicUsername(rawUsername: String) {
        usernameCheckJob?.cancel()
        val clean = normalizePublicUsername(rawUsername)
        if (clean.isEmpty()) {
            _usernameCheckState.value = UsernameCheckState.Idle
            return
        }
        if (clean.length < 3) {
            _usernameCheckState.value = UsernameCheckState.Unavailable(
                username = clean,
                message = "Login kamida 3 ta belgidan iborat bo'lishi kerak"
            )
            return
        }
        if (!clean.first().isLetterOrDigit()) {
            _usernameCheckState.value = UsernameCheckState.Unavailable(
                username = clean,
                message = "Login harf yoki raqam bilan boshlanishi kerak"
            )
            return
        }
        usernameCheckJob = viewModelScope.launch {
            _usernameCheckState.value = UsernameCheckState.Checking(clean)
            repository.checkPublicUsername(clean).fold(
                onSuccess = { res ->
                    if (res.valid && res.available) {
                        _usernameCheckState.value = UsernameCheckState.Available(
                            username = clean,
                            message = res.message.ifBlank { "Login bo'sh!" }
                        )
                    } else {
                        _usernameCheckState.value = UsernameCheckState.Unavailable(
                            username = clean,
                            message = res.message.ifBlank { "Bu login allaqachon band" }
                        )
                    }
                },
                onFailure = { err ->
                    _usernameCheckState.value = UsernameCheckState.Error(
                        username = clean,
                        message = err.message ?: "Internet aloqasini tekshiring"
                    )
                }
            )
        }
    }

    fun registerPublicGameUser(
        firstName: String,
        lastName: String,
        username: String,
        pin: String
    ) {
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val cleanUser = normalizePublicUsername(username)
        val cleanPin = pin.trim()
        if (cleanFirst.isEmpty() || cleanLast.isEmpty()) {
            _publicAuthState.value = PublicAuthState.Error("Ism va familiyangizni kiriting")
            return
        }
        if (cleanUser.length < 3) {
            _publicAuthState.value = PublicAuthState.Error("Login kamida 3 ta belgidan iborat bo'lishi kerak")
            return
        }
        if (cleanPin.length < 4) {
            _publicAuthState.value = PublicAuthState.Error("PIN parol kamida 4 ta belgidan iborat bo'lishi kerak")
            return
        }
        viewModelScope.launch {
            _publicAuthState.value = PublicAuthState.Loading
            repository.registerPublicGameUser(cleanFirst, cleanLast, cleanUser, cleanPin).fold(
                onSuccess = {
                    _lastLoginPassword.value = null
                    _showPasswordChangePopup.value = false
                    _publicAuthState.value = PublicAuthState.Success
                },
                onFailure = { err ->
                    _publicAuthState.value = PublicAuthState.Error(err.message ?: "Ro'yxatdan o'tishda xatolik yuz berdi")
                }
            )
        }
    }

    fun loginPublicGameUser(username: String, pin: String) {
        val cleanUser = normalizePublicUsername(username)
        val cleanPin = pin.trim()
        if (cleanUser.length < 3) {
            _publicAuthState.value = PublicAuthState.Error("Loginni kiriting")
            return
        }
        if (cleanPin.length < 4) {
            _publicAuthState.value = PublicAuthState.Error("PIN parolni kiriting")
            return
        }
        viewModelScope.launch {
            _publicAuthState.value = PublicAuthState.Loading
            repository.loginPublicGameUser(cleanUser, cleanPin).fold(
                onSuccess = {
                    _lastLoginPassword.value = null
                    _showPasswordChangePopup.value = false
                    _publicAuthState.value = PublicAuthState.Success
                },
                onFailure = { err ->
                    _publicAuthState.value = PublicAuthState.Error(err.message ?: "Login yoki PIN parol noto'g'ri")
                }
            )
        }
    }

    fun resetPublicAuthState() {
        usernameCheckJob?.cancel()
        _usernameCheckState.value = UsernameCheckState.Idle
        _publicAuthState.value = PublicAuthState.Idle
    }

    fun resetState() {
        _uiState.value = AuthUiState.Idle
    }
}
