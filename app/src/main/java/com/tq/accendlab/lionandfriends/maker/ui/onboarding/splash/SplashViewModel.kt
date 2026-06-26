package com.tq.accendlab.lionandfriends.maker.ui.onboarding.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tq.accendlab.lionandfriends.maker.data.model.custom.CustomModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor() : ViewModel() {

    private val _dataReadySignal = MutableStateFlow(false)
    val dataReadySignal: StateFlow<Boolean> = _dataReadySignal.asStateFlow()

    private val _navigateSignal = MutableStateFlow(false)
    val navigateSignal: StateFlow<Boolean> = _navigateSignal.asStateFlow()

    private var timerJob: Job? = null

    fun startSplashTimer(
        hasNetwork: Boolean,
        hasOnlineTemplates: Boolean,
        templatesFlow: StateFlow<List<CustomModel>>,  // ← đúng type
        imagesReadyFlow: StateFlow<Boolean>,
        localDataReadyFlow: StateFlow<Boolean>
    ) {
        if (timerJob?.isActive == true) return  // ← dùng Job thay vì flag

        timerJob = viewModelScope.launch {
            if (!hasNetwork) {
                delay(5_000L)
                _navigateSignal.value = true
                return@launch
            }

            val startTime = System.currentTimeMillis()

            withTimeoutOrNull(5_000L) {
                localDataReadyFlow.first { it }
            }

            val dataJob = launch {
                if (!hasOnlineTemplates) {
                    withTimeoutOrNull(10_000L) {
                        templatesFlow.first { list ->
                            list.any { it.id.startsWith("online_") }
                        }
                    }
                }
            }

            val imagesJob = launch {
                withTimeoutOrNull(10_000L) {
                    imagesReadyFlow.first { it }
                }
            }

            dataJob.join()
            imagesJob.join()

            val elapsed = System.currentTimeMillis() - startTime
            val remaining = 5_000L - elapsed
            if (remaining > 0) delay(remaining)

            _dataReadySignal.value = true
        }
    }

    fun triggerNavigate() {
        _navigateSignal.value = true
    }
}