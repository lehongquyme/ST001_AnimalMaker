package com.tq.accendlab.lionandfriends.maker.ui.main.webview

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.webkit.WebViewAssetLoader
import com.leking.ads.util.Admob
import com.tq.accendlab.lionandfriends.maker.R
import com.tq.accendlab.lionandfriends.maker.ViewModelActivity
import com.tq.accendlab.lionandfriends.maker.core.base.BaseFragment
import com.tq.accendlab.lionandfriends.maker.core.extention.gone
import com.tq.accendlab.lionandfriends.maker.core.extention.onClick
import com.tq.accendlab.lionandfriends.maker.core.extention.popBack
import com.tq.accendlab.lionandfriends.maker.core.extention.visible
import com.tq.accendlab.lionandfriends.maker.data.datalocal.manager.client.ConnectWebViewClient
import com.tq.accendlab.lionandfriends.maker.data.datalocal.manager.client.OauthWebChromeClient
import com.tq.accendlab.lionandfriends.maker.databinding.FragmentWebViewBinding
import com.tq.accendlab.lionandfriends.maker.ui.main.createPony.ChoosePonyAdapter
import com.tq.accendlab.lionandfriends.maker.utils.BlockableFrameLayout
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.getValue


@AndroidEntryPoint
class WebViewFragment : BaseFragment<FragmentWebViewBinding, WebViewViewModel>(
    FragmentWebViewBinding::inflate,
    WebViewViewModel::class.java
) {
    // ✅ Fix: lazy để tránh gọi requireActivity() trước khi attach
    private val assetLoader by lazy {
        WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(requireContext()))
            .build()
    }
    private fun initNativeCollab() {
        Admob.getInstance().loadNativeCollapNotBanner(
            requireContext(),
            getString(R.string.native_cl_home),
            binding.flNativeCollab
        )
    }
    override fun onFragmentStart() {
        if (!isAdded || isDetached) return
        (binding.flNativeCollab as? BlockableFrameLayout)?.isBlocked = false
        initNativeCollab()
    }

    override fun onFragmentStop() {
        if (!isAdded || isDetached) return
        (binding.flNativeCollab as? BlockableFrameLayout)?.isBlocked = true
        binding.flNativeCollab.removeAllViews()
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupBackPressHandler()
    }

    private fun setupBackPressHandler() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() { popBack() }
            }
        )
    }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): FragmentWebViewBinding = FragmentWebViewBinding.inflate(inflater, container, false)

    override fun initView() {
        initNativeCollab()
        binding.webView.apply {
            settings.apply {
                userAgentString = "Mozilla/5.0 (Linux; Android 10; Mobile) " +
                        "AppleWebKit/537.36 (KHTML, like Gecko) " +
                        "Chrome/120.0.0.0 Mobile Safari/537.36"
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = true
                allowContentAccess = true

                // ✅ THÊM 3 dòng này - quan trọng cho WASM
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = true
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = true
                mediaPlaybackRequiresUserGesture = false

                setSupportMultipleWindows(true)
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                loadWithOverviewMode = true
                useWideViewPort = true
                setInitialScale(1)
            }

            addJavascriptInterface(AndroidBridge(this@WebViewFragment), "AndroidBridge")
            webViewClient = ConnectWebViewClient(assetLoader)
            webChromeClient = OauthWebChromeClient(requireContext())
            loadUrl("https://appassets.androidplatform.net/assets/cat/index.html")
        }
    }

    override fun viewListener() {
        binding.exit.onClick { popBack() }
    }

    fun showPlayButton() {
        if (isAdded) binding.exit.visible()  // ✅ guard tránh crash khi Fragment detach
    }
    fun hidePlayButton() {
        if (isAdded) binding.exit.gone()
    }

    override fun observeData() {}
    override fun bindViewModel() {}
}

class AndroidBridge(private val fragment: WebViewFragment) {

    @JavascriptInterface
    fun onGameReady() {
        fragment.activity?.runOnUiThread {  // ✅ dùng activity? thay vì requireActivity() tránh crash
            fragment.showPlayButton()
        }
    }

    @JavascriptInterface
    fun onScreenChanged(screen: String) {
        fragment.activity?.runOnUiThread {
            when (screen) {
                "game"  -> fragment.showPlayButton()
                "other" -> fragment.hidePlayButton()
            }
        }
    }
}