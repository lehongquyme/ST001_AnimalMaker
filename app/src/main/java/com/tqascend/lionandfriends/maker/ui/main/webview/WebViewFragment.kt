package com.tqascend.lionandfriends.maker.ui.main.webview

import android.annotation.SuppressLint
import android.content.pm.ApplicationInfo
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
import com.tqascend.lionandfriends.maker.R
import com.tqascend.lionandfriends.maker.ViewModelActivity
import com.tqascend.lionandfriends.maker.core.base.BaseFragment
import com.tqascend.lionandfriends.maker.core.extention.gone
import com.tqascend.lionandfriends.maker.core.extention.onClick
import com.tqascend.lionandfriends.maker.core.extention.popBack
import com.tqascend.lionandfriends.maker.core.extention.visible
import com.tqascend.lionandfriends.maker.data.datalocal.manager.client.ConnectWebViewClient
import com.tqascend.lionandfriends.maker.data.datalocal.manager.client.OauthWebChromeClient
import com.tqascend.lionandfriends.maker.databinding.FragmentWebViewBinding
import com.tqascend.lionandfriends.maker.ui.main.createPony.ChoosePonyAdapter
import com.tqascend.lionandfriends.maker.utils.BlockableFrameLayout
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
        if (com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds) {
            binding.flNativeCollab.removeAllViews()
            return
        }
        Admob.getInstance().loadNativeCollapNotBanner(
            requireContext(),
            getString(R.string.native_cl_webview),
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
        val isDebuggable = requireContext().applicationInfo.flags and
                ApplicationInfo.FLAG_DEBUGGABLE != 0
        WebView.setWebContentsDebuggingEnabled(isDebuggable)
        binding.webView.apply {
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            settings.apply {
                userAgentString = "Mozilla/5.0 (Linux; Android 10; Mobile) " +
                        "AppleWebKit/537.36 (KHTML, like Gecko) " +
                        "Chrome/120.0.0.0 Mobile Safari/537.36"
                javaScriptEnabled = true
                domStorageEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                // Assets are served through WebViewAssetLoader over HTTPS.
                // Direct file/content access and mixed content are unnecessary.
                allowFileAccess = false
                allowContentAccess = false
                mediaPlaybackRequiresUserGesture = false

                setSupportMultipleWindows(false)
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                setSupportZoom(false)
                builtInZoomControls = false
                displayZoomControls = false
                loadWithOverviewMode = false
                useWideViewPort = false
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

    override fun onPause() {
        binding.webView.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        binding.webView.onResume()
    }

    override fun onDestroyView() {
        binding.webView.apply {
            stopLoading()
            removeJavascriptInterface("AndroidBridge")
            webChromeClient = null
            webViewClient = WebViewClient()
            loadUrl("about:blank")
            clearHistory()
            removeAllViews()
            destroy()
        }
        super.onDestroyView()
    }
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
