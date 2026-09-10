package com.tqascend.lionandfriends.maker.core.extention

import android.app.Activity
import android.os.Bundle
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardItem
import com.leking.ads.callback.InterCallback
import com.leking.ads.callback.RewardCallback
import com.leking.ads.event.AdmobEvent
import com.leking.ads.util.Admob
import com.tqascend.lionandfriends.maker.R
import com.tqascend.lionandfriends.maker.core.extention.InternetExtension.isInternetAvailable
import com.tqascend.lionandfriends.maker.core.extention.InternetExtension.isNetworkConnected

private const val GLOBAL_CLOSE_NATIVE_COUNT = "GLOBAL_CLOSE_NATIVE_COUNT"

private fun Fragment.increaseNativeCloseCount(): Int {
    val prefs = requireContext().getSharedPreferences("ads_count", Activity.MODE_PRIVATE)
    val count = prefs.getInt(GLOBAL_CLOSE_NATIVE_COUNT, 0) + 1
    prefs.edit().putInt(GLOBAL_CLOSE_NATIVE_COUNT, count).apply()
    return count
}
fun Fragment.showInter(action: () -> Unit) {
    if (com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds) {
        action()
        return
    }
    if (!isAdded || activity == null) {
        action()
        return
    }

    val hasInternet = runCatching {
        isNetworkConnected(requireContext()) && isInternetAvailable(requireContext())
    }.getOrDefault(false)

    // ✅ Không có mạng thì bỏ qua ads và chuyển màn luôn
    if (!hasInternet) {
        action()
        return
    }

    // ✅ Ẩn dialog loading global trước khi mở ads
    (activity as? com.tqascend.lionandfriends.maker.LoadingController)?.hideGlobalLoading()

    val closeCount = increaseNativeCloseCount()
    var called = false

    fun next() {
        if (called) return
        called = true

        view?.post {
            if (
                isAdded &&
                viewLifecycleOwner.lifecycle.currentState.isAtLeast(
                    androidx.lifecycle.Lifecycle.State.STARTED
                )
            ) {
                (activity as? com.tqascend.lionandfriends.maker.LoadingController)?.hideGlobalLoading()
                action()
            }
        } ?: action()
    }

    Admob.getInstance().showInterAll(
        requireActivity(),
        object : InterCallback() {
            override fun onNextAction() {
                next()
            }

            override fun onAdClosed() {
                next()
            }

            override fun onAdClosedByUser() {
                next()
            }

            override fun onAdFailedToLoad(error: LoadAdError?) {
                next()
            }

            override fun onAdFailedToShow(adError: com.google.android.gms.ads.AdError?) {
                next()
            }
        },
        closeCount
    )
}

//fun Fragment.showInter(action: () -> Unit) {
//    if (!isAdded || activity == null) { action(); return }
//    showNativeAdDialog(action)
//}

fun Fragment.showReward(action: () -> Unit) {
    if (com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds) {
        action()
        return
    }
    if (!isAdded || activity == null) {
        action()
        return
    }

    val hasInternet = runCatching {
        isNetworkConnected(requireContext()) && isInternetAvailable(requireContext())
    }.getOrDefault(false)

    // ✅ Không có mạng thì bỏ qua reward ads và chuyển màn luôn
    if (!hasInternet) {
        action()
        return
    }

    val ad = Admob.getInstance().rewardedAd

    // ✅ Có mạng nhưng chưa load được reward thì cũng cho đi tiếp
    if (ad == null) {
        runCatching {
            Admob.getInstance().initRewardAds(requireContext(), getString(R.string.rewarded))
        }
        action()
        return
    }

    var earned = false
    var called = false

    fun safeAction(showWatchAllToast: Boolean = false) {
        if (called) return
        called = true

        view?.post {
            if (
                isAdded &&
                viewLifecycleOwner.lifecycle.currentState.isAtLeast(
                    androidx.lifecycle.Lifecycle.State.STARTED
                )
            ) {
                if (showWatchAllToast) showToast(R.string.please_watch_full_ad)
                else action()
            }
        } ?: action()
    }

    Admob.getInstance().showRewardAds(
        requireActivity(),
        object : RewardCallback() {
            override fun onEarnedReward(rewardItem: RewardItem) {
                earned = true
            }

            override fun onAdClosed() {
                Admob.getInstance().initRewardAds(requireContext(), getString(R.string.rewarded))
                if (earned) safeAction() else safeAction(showWatchAllToast = true)
            }

            override fun onAdFailedToShow(codeError: Int) {
                Admob.getInstance().initRewardAds(requireContext(), getString(R.string.rewarded))
                safeAction()
            }
        },
        ad
    )
}
fun Fragment.showReward1(action: () -> Unit) {
    if (com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds) {
        action()
        return
    }
    if (!isAdded || activity == null) {
        action()
        return
    }

    val hasInternet = runCatching {
        isNetworkConnected(requireContext()) && isInternetAvailable(requireContext())
    }.getOrDefault(false)

    // ✅ Không có mạng thì bỏ qua reward ads và chuyển màn luôn
    if (!hasInternet) {
        action()
        return
    }

    val ad = Admob.getInstance().rewardedAd

    // ✅ Có mạng nhưng chưa load được reward thì cũng cho đi tiếp
    if (ad == null) {
        runCatching {
            Admob.getInstance().initRewardAds(requireContext(), getString(R.string.rewarded))
        }
        action()
        return
    }

    var earned = false
    var adWasShown = false
    var called = false

    fun reloadRewardAd() {
        runCatching {
            if (isAdded) {
                Admob.getInstance().initRewardAds(requireContext(), getString(R.string.rewarded))
            }
        }
    }

    fun safeAction(showWatchAllToast: Boolean = false) {
        if (called) return
        called = true

        view?.post {
            if (
                isAdded &&
                viewLifecycleOwner.lifecycle.currentState.isAtLeast(
                    androidx.lifecycle.Lifecycle.State.STARTED
                )
            ) {
                if (showWatchAllToast) showToast(R.string.please_watch_full_ad)
                else action()
            }
        } ?: action()
    }

    runCatching {
        Admob.getInstance().showRewardAds(
            requireActivity(),
            object : RewardCallback() {
                override fun onEarnedReward(rewardItem: RewardItem) {
                    earned = true
                }

                override fun onAdImpression() {
                    // The AdsLibrary calls onAdClosed even when it cannot show
                    // an ad (for example, when its internal network check fails).
                    // Only a real impression may require the user to watch fully.
                    adWasShown = true
                }

                override fun onAdClosed() {
                    reloadRewardAd()
                    when {
                        earned -> safeAction()
                        adWasShown -> safeAction(showWatchAllToast = true)
                        else -> safeAction()
                    }
                }

                override fun onAdFailedToShow(codeError: Int) {
                    reloadRewardAd()
                    safeAction()
                }

                override fun onAdFailedToLoad() {
                    reloadRewardAd()
                    safeAction()
                }
            },
            ad
        )
    }.onFailure {
        // Some SDK failures are thrown directly instead of reaching the
        // callback. Let the user continue in that case as well.
        reloadRewardAd()
        safeAction()
    }
}

fun Fragment.loadNativeCollabAds(id: String, layout: FrameLayout) {
    if (com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds) return
    Admob.getInstance().loadNativeCollap(requireActivity(), id, layout)
}

fun Fragment.showInterAll() {
    if (com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds) return
    val closeCount = increaseNativeCloseCount()

    Admob.getInstance().showInterAll(
        requireActivity(),
        object : InterCallback() {
            override fun onNextAction() {
                super.onNextAction()
            }
        },
        closeCount
    )
}

fun Fragment.logEvent(nameEvent: String, value: String) {
    val bundle = Bundle()
    bundle.putString("link", value)
  AdmobEvent.logEvent(requireActivity(), nameEvent, bundle)
}
