package com.tqascend.lionandfriends.maker.ui.onboarding.splash

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import androidx.asynclayoutinflater.view.AsyncLayoutInflater
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.leking.ads.callback.InterCallback
import com.leking.ads.util.Admob
import com.tqascend.lionandfriends.maker.R
import com.tqascend.lionandfriends.maker.ViewModelActivity
import com.tqascend.lionandfriends.maker.core.base.BackPressHandler
import com.tqascend.lionandfriends.maker.core.base.BaseFragment
import com.tqascend.lionandfriends.maker.core.extention.OuterStrokeShadownTextView
import com.tqascend.lionandfriends.maker.core.extention.dpToPx
import com.tqascend.lionandfriends.maker.core.extention.toIntro
import com.tqascend.lionandfriends.maker.core.extention.toLanguage
import com.tqascend.lionandfriends.maker.core.helper.SharedPreferencesManager.isLanuageScreen
import com.tqascend.lionandfriends.maker.databinding.FragmentSplashBinding
import com.tencent.mmkv.MMKV
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.compareTo
import kotlin.text.toFloat
import kotlin.times

@AndroidEntryPoint
class SplashFragment : BaseFragment<FragmentSplashBinding, SplashViewModel>(
    FragmentSplashBinding::inflate,
    SplashViewModel::class.java
), BackPressHandler {
    private val mainViewModel: ViewModelActivity by activityViewModels()

    private var progressAnimator: ValueAnimator? = null
    private var currentOverlayFraction = 1f
    private var hasNavigated = false
    private var pendingNavigate = false
    private var navigateJob: Job? = null  // ← thêm

    var interCallBack: InterCallback? = null

    companion object {
        private const val MIN_SPLASH_MS = 5_000L
    }

    override fun onBackPressed(): Boolean = true

    // ── INIT ──────────────────────────────────────────────────────────────────

    override fun initView() {
        ResourcesCompat.getFont(requireContext(), R.font.baloo2_extrabold)
        checkAndClearDataIfNewVersion()

        interCallBack = object : InterCallback() {
            override fun onNextAction() {
                super.onNextAction()
                viewModel.triggerNavigate()
            }
            override fun onAdFailedToLoad(error: com.google.android.gms.ads.LoadAdError?) {
                viewModel.triggerNavigate()
            }
            override fun onAdFailedToShow(adError: com.google.android.gms.ads.AdError?) {
                viewModel.triggerNavigate()
            }
        }

        if (isNetworkAvailable() &&
            !com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds
        ) {
            Admob.getInstance().loadSplashInterAds(
                requireActivity(), getString(R.string.inter_splash), 30000, 2000, interCallBack
            )
        }

        binding.progressWrapper.post { startFakeProgress() }
    }

    private fun checkAndClearDataIfNewVersion() {
        val context = requireContext()
        val currentVersion = context.packageManager
            .getPackageInfo(context.packageName, 0).versionCode
        val savedVersion = sharedPreferences.getVersionCode()

        if (savedVersion != currentVersion) {
            MMKV.defaultMMKV().clearAll()
            sharedPreferences.clearAll()
            context.filesDir.deleteRecursively()
            // Keep Glide's disk cache so remote GitHub images do not need to be
            // downloaded again after every app update.
            sharedPreferences.setVersionCode(currentVersion)
            viewLifecycleOwner.lifecycleScope.launch {
                mainViewModel.forceReloadAll()
            }
        }
    }

    override fun viewListener() {}

    // ── OBSERVE ───────────────────────────────────────────────────────────────

    override fun observeData() {
        lifecycleScope.launch {
            viewModel.dataReadySignal.first { it }

            if (!isNetworkAvailable()) {
                viewModel.triggerNavigate()
                return@launch
            }

            val adShown = withTimeoutOrNull(8_000L) {
                viewModel.navigateSignal.first { it }
            }
            if (adShown == null) viewModel.triggerNavigate()
        }

        lifecycleScope.launch {
            viewModel.navigateSignal.first { it }
            completeProgress { goToHome() }
        }
    }

    // ── RESUME ────────────────────────────────────────────────────────────────

    override fun onResume() {
        super.onResume()
        progressAnimator?.resume()

        if (hasNavigated) return

        if (pendingNavigate) {
            pendingNavigate = false
            doNavigate()
            return
        }

        if (viewModel.navigateSignal.value) {
            goToHome(); return
        }

        viewModel.startSplashTimer(
            hasNetwork = isNetworkAvailable(),
            hasOnlineTemplates = mainViewModel.templates.value.any { it.id.startsWith("online_") },
            templatesFlow = mainViewModel.templates,
            imagesReadyFlow = mainViewModel.imagesReady,
            localDataReadyFlow = mainViewModel.localDataReady
        )

        navigateJob?.cancel()
        navigateJob = lifecycleScope.launch {
            viewModel.navigateSignal.first { it }
            goToHome()
        }
    }

    override fun onPause() {
        super.onPause()
        progressAnimator?.pause()
        navigateJob?.cancel()
        navigateJob = null
    }

    override fun bindViewModel() {}

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): FragmentSplashBinding = FragmentSplashBinding.inflate(inflater, container, false)

    // ── PROGRESS ──────────────────────────────────────────────────────────────

    private fun startFakeProgress() {
        animateOverlayTo(targetFraction = 0.2f, duration = MIN_SPLASH_MS)
    }

    private fun animateOverlayTo(
        targetFraction: Float,
        duration: Long,
        onEnd: (() -> Unit)? = null
    ) {
        progressAnimator?.cancel()

        val overlay = binding.progressOverlay
        val capRight = binding.progressCap
        val container = binding.progressWrapper

        if (container.width <= 0) { onEnd?.invoke(); return }

        progressAnimator = ValueAnimator.ofFloat(currentOverlayFraction, targetFraction).apply {
            this.duration = duration
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val fraction = anim.animatedValue as Float
                currentOverlayFraction = fraction
                val total = container.width.toFloat()
                val overlayLeft = overlay.left.toFloat() - dpToPx(requireContext(), 18)
                val tx = total * (1f - fraction) - overlayLeft
                overlay.translationX = tx
                capRight.translationX = tx
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) { onEnd?.invoke() }
                override fun onAnimationCancel(animation: Animator) {}
            })
            start()
        }
    }

    private fun completeProgress(onDone: () -> Unit) {
        animateOverlayTo(targetFraction = 0f, duration = 500L, onEnd = { onDone() })
    }

    // ── NAVIGATE ──────────────────────────────────────────────────────────────

    private fun goToHome() {
        if (hasNavigated) return
        hasNavigated = true
        if (!isAdded || isDetached || isRemoving || activity == null) {
            pendingNavigate = true
            return
        }
        doNavigate()
    }

    private fun doNavigate() {
        lifecycleScope.launch {
            if (!isLanuageScreen()) toLanguage() else toIntro()
        }
    }

    // ── NETWORK ───────────────────────────────────────────────────────────────

    private fun isNetworkAvailable(): Boolean = try {
        val cm = requireContext().getSystemService(ConnectivityManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } else {
            @Suppress("DEPRECATION")
            cm.activeNetworkInfo?.isConnected == true
        }
    } catch (e: Exception) { false }

    // ── LIFECYCLE ─────────────────────────────────────────────────────────────

    override fun onDestroyView() {
        super.onDestroyView()
        progressAnimator?.cancel()
        progressAnimator = null
    }
}
