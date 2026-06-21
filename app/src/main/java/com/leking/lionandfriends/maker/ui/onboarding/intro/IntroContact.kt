package com.leking.lionandfriends.maker.ui.onboarding.intro

import androidx.annotation.StringRes
import com.leking.lionandfriends.maker.R
import com.leking.lionandfriends.maker.data.model.intro.IntroModel

class IntroContact {
}
data class IntroUiState(
    val pagesSplash: List<IntroModel>? = emptyList(),
    val page: Int = 0,
    @StringRes val textButtonRes: Int = R.string.next
)

sealed class IntroSingleEvent {
    data object NavigateToNextScreen : IntroSingleEvent()
}