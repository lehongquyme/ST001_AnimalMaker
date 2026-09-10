package com.tqascend.lionandfriends.maker.ui.language

import android.content.res.Configuration
import androidx.fragment.app.viewModels
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.tqascend.lionandfriends.maker.R
import com.tqascend.lionandfriends.maker.core.base.BackPressHandler
import com.tqascend.lionandfriends.maker.core.base.BaseFragment
import com.tqascend.lionandfriends.maker.core.extention.dp
import com.tqascend.lionandfriends.maker.core.extention.gone
import com.tqascend.lionandfriends.maker.core.extention.invisible
import com.tqascend.lionandfriends.maker.core.extention.onClick
import com.tqascend.lionandfriends.maker.core.extention.popBack
import com.tqascend.lionandfriends.maker.core.extention.toHomeFromLanguage
import com.tqascend.lionandfriends.maker.core.extention.toIntroFromLanguage
import com.tqascend.lionandfriends.maker.core.extention.toSettingFromLang
import com.tqascend.lionandfriends.maker.core.extention.visible
import com.tqascend.lionandfriends.maker.core.helper.LanguageHelper.setLocale
import com.tqascend.lionandfriends.maker.core.helper.SharedPreferencesManager
import com.tqascend.lionandfriends.maker.core.helper.SharedPreferencesManager.isLanguageKey
import com.tqascend.lionandfriends.maker.core.helper.SharedPreferencesManager.isLanuageScreen
import com.tqascend.lionandfriends.maker.core.helper.SharedPreferencesManager.sharedPreferences
import com.tqascend.lionandfriends.maker.databinding.FragmentLanguageBinding
import com.tqascend.lionandfriends.maker.utils.DataLocal
import com.tqascend.lionandfriends.maker.utils.LanguageManager.updateLanguage
import com.tqascend.lionandfriends.maker.utils.key.IntentKey
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.ShapeAppearanceModel
import com.leking.ads.util.Admob
import com.tqascend.lionandfriends.maker.core.extention.showInter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.system.exitProcess

@AndroidEntryPoint
class LanguageFragment : BaseFragment<FragmentLanguageBinding, LanguageViewModel>(
    FragmentLanguageBinding::inflate, LanguageViewModel::class.java
), BackPressHandler {
    private val languageAdapter by lazy { LanguageAdapter(requireContext()) }
    private var isFromSetting = false
    override fun onBackPressed(): Boolean {

        when {
            isFromSetting -> {
                toSettingFromLang()
            }
            isLanuageScreen() -> {
                popBack()
            }
            else -> {
                requireActivity().finish()
                exitProcess(0)
            }
        }
        return true
    }
    override fun setupPreViews() {
        // ❌ Xóa Glide load background — đã set android:src trong XML rồi
        // Chỉ update nếu cần đổi bg runtime
        val isFirst = !SharedPreferencesManager.isLanuageScreen()
        if (!isFirst) {
            // Chỉ đổi khi không phải lần đầu
            binding.imageBgLang.setImageResource(R.drawable.img_bg_home)
        }

        binding.recycleLanguage.apply {
            adapter = languageAdapter
            itemAnimator = null
        }

        val currentLang = SharedPreferencesManager.isLanguageKey()
        viewModel.setFirstLanguage(isFirst = isFirst)
        viewModel.loadLanguages(currentLang)

        val list = viewModel.languageList.value
        if (list.isNotEmpty()) {
            languageAdapter.submitLanguages(list)
        }
    }
    private fun updateActionBar(isFirst: Boolean) {
        binding.apply {
            if (isFirst) {
                actionBar.btnActionBarRight.invisible()
                actionBar.btnActionBarRight.setImageResource(R.drawable.select_language)
            } else {
                actionBar.btnActionBarLeft.visible()
                actionBar.btnActionBarRight.setImageResource(R.drawable.select_language)
                imageBgLang.setImageResource(R.drawable.img_bg_home)
            }
        }
    }
    override fun viewListener() {
        binding.apply {
            actionBar.btnActionBarRight.onClick {
                showInter {
                    handleDone()
                }
            }
            actionBar.btnActionBarLeft.onClick( 500) {
                // Dùng chung logic với onBackPressed
                onBackPressed()
            }
        }
        handleRcv()
    }
    override fun inflateBinding(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): FragmentLanguageBinding = FragmentLanguageBinding.inflate(inflater, container, false)

    override fun initView() {
        if (com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds) {
            binding.nativeAds.gone()
        } else {
            Admob.getInstance().loadNativeAd(
                requireContext(),
                getString(R.string.native_language),
                binding.nativeAds,
                R.layout.ads_native_collap_avg
            )
        }
        isFromSetting = findNavController().previousBackStackEntry?.destination?.id == R.id.setting


        binding.actionBar.apply {
            btnActionBarRight.gone()
            btnActionBarLeft.setImageResource(R.drawable.back_app)
        }
        binding.layoutTitle.txtLang.isSelected = true

        // ✅ Bỏ initRcv() — đã làm trong setupPreViews
        updateActionBar(viewModel.isFirstLanguage.value)
    }


    override fun observeData() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.isFirstLanguage.collect { isFirst ->
                        updateActionBar(isFirst)
                    }
                }
                launch {
                    viewModel.languageList.collect { list ->
                        if (list.isNotEmpty()) {
                            languageAdapter.submitLanguages(list)
                        }
                    }
                }
                launch {
                    viewModel.codeLang.collect { code ->
                        if (code.isNotEmpty()) {
                            binding.actionBar.btnActionBarRight.visible()
                        }
                    }
                }
            }
        }
    }



    override fun bindViewModel() {
    }

    private fun initRcv() {
        binding.recycleLanguage.apply {
            adapter = languageAdapter
            itemAnimator = null
            post {
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_recycle_lang)
            }
        }
    }
    private fun handleRcv() {
        binding.apply {
            languageAdapter.onItemClick = { code ->
                binding.actionBar.btnActionBarRight.visible()
                viewModel.selectLanguage(code)
            }
        }
    }

    private fun handleDone() {
        val code = viewModel.codeLang.value
        if (code.isEmpty()) {
            showToast(R.string.not_select_lang)
            return
        }

        sharedPreferences.setLanguageKey(code)
        setLocale(requireContext(), code)
       updateLanguage(code)

        if (viewModel.isFirstLanguage.value) {
            sharedPreferences.setLanuageScreen(true)
            Log.d("LANG", "Navigating to Intro")
            toIntroFromLanguage()
        }  else {
        // Update locale cho Activity context ngay lập tức
        val locale = Locale(code)
        val config = Configuration(requireActivity().resources.configuration)
        config.setLocale(locale)
        requireActivity().resources.updateConfiguration(config, requireActivity().resources.displayMetrics)

        // Rồi mới navigate
        toHomeFromLanguage()
    }
    }
}
