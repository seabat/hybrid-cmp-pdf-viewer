package dev.seabat.cmp.pdfviewer.screen.information

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.seabat.cmp.pdfviewer.shareddomain.usecase.GetAppVersionUseCaseContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class InformationViewModel(
    private val getAppVersionUseCase: GetAppVersionUseCaseContract
) : ViewModel() {
    private val _versionName = MutableStateFlow("")
    val versionName: StateFlow<String> = _versionName.asStateFlow()

    private val _isAuthSuccess = MutableStateFlow(false)
    val isAuthSuccess: StateFlow<Boolean> = _isAuthSuccess.asStateFlow()

    fun loadVersionName() {
        viewModelScope.launch {
            _versionName.value = getAppVersionUseCase()
        }
    }

    fun notifyAuthSuccess() {
        _isAuthSuccess.value = true
    }

    fun resetAuthSuccess() {
        _isAuthSuccess.value = false
    }
}
