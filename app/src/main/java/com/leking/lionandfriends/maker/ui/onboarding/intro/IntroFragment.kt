package com.leking.lionandfriends.maker.ui.onboarding.intro

import android.content.Intent
import androidx.fragment.app.viewModels
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.viewpager2.widget.ViewPager2
import androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.leking.ads.util.Admob
import com.leking.lionandfriends.maker.R
import com.leking.lionandfriends.maker.core.base.BackPressHandler
import com.leking.lionandfriends.maker.core.base.BaseFragment
import com.leking.lionandfriends.maker.core.extention.gone
import com.leking.lionandfriends.maker.core.extention.onClick
import com.leking.lionandfriends.maker.core.extention.toHome
import com.leking.lionandfriends.maker.core.extention.toIntro
import com.leking.lionandfriends.maker.core.extention.toPermission
import com.leking.lionandfriends.maker.core.extention.visible
import com.leking.lionandfriends.maker.core.helper.SharedPreferencesManager.isPermissionScreen
import com.leking.lionandfriends.maker.databinding.FragmentIntroBinding
import com.leking.lionandfriends.maker.databinding.FragmentPermissionBinding
import com.leking.lionandfriends.maker.ui.onboarding.permission.PermissionViewModel
import com.leking.lionandfriends.maker.utils.DataLocal
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.system.exitProcess
import kotlin.text.compareTo

@AndroidEntryPoint
class IntroFragment : BaseFragment<FragmentIntroBinding, IntroViewModel>(
    FragmentIntroBinding::inflate,
    IntroViewModel::class.java
), BackPressHandler  {
    @Inject
    lateinit var introAdapter: IntroAdapter
    private var nativeLoaded = false
    private var introNativeAd: NativeAd? = null
    private var nativeLoading = false
    private fun loadIntroNativeAd() {
        if (nativeLoaded) {
            binding.nativeAds.visible()
            return
        }

        nativeLoaded = true
        binding.nativeAds.visible()

        binding.nativeAds.post {
            Admob.getInstance().loadNativeAd(
                requireContext(),
                getString(R.string.native_intro),
                binding.nativeAds,
                R.layout.ads_native_avg2
            )
        }
    }
    override fun viewListener() {
        binding.btnNextPager.root.onClick(200) {
            android.util.Log.d("PERF", "1. Button clicked: ${System.currentTimeMillis()}")
            viewModel.nextPage(binding.viewPager2.currentItem, introAdapter.itemCount)
        }
        binding.viewPager2.registerOnPageChangeCallback(object :
            ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                if (position == 0) {
                    binding.btnNextPager.btnIntro.visible()
                    binding.btnNextPager.tvButton.gone()
                    binding.nativeAds.gone()
                } else {
                    binding.btnNextPager.btnIntro.gone()
                    binding.btnNextPager.tvButton.visible()
                    loadIntroNativeAd()
                }
            }
        })
//        binding.viewPager2.registerOnPageChangeCallback(object :
//            ViewPager2.OnPageChangeCallback() {
//            override fun onPageSelected(position: Int) {
//                super.onPageSelected(position)
//                if (position == 1) {
//                    binding.nativeAds.gone()
//                } else {
//                    binding.nativeAds.visible()
//                }
//            }
//        })
    }


    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): FragmentIntroBinding = FragmentIntroBinding.inflate(inflater, container, false)

    override fun initView() {

        binding.viewPager2.adapter = introAdapter
        binding.dotsIndicator.attachTo(binding.viewPager2)
        setOnChangeViewPager2()
//        binding.textView.text = "Home Fragment"
//        binding.btnTest.setOnClickListener {
//            showSnackbar("Xin chào từ Home!")
//        }
    }

    override fun observeData() {
//        viewModel.data.observe(viewLifecycleOwner) { text ->
//            binding.textView.text = text
//        }
    }

    override fun bindViewModel() {
        lifecycleScope.launch {
            viewModel.uiState.collect { state ->
                introAdapter.submitList(state.pagesSplash)
                binding.apply {
                    viewPager2.currentItem = state.page
                    btnNextPager.tvButton.text = getString(state.textButtonRes)
                    btnNextPager.tvBtnIntroText.text = getString(state.textButtonRes)                }
            }
        }

        lifecycleScope.launch {
            viewModel.singleEvent.collect { event ->
                when (event) {
                    is IntroSingleEvent.NavigateToNextScreen ->
                        if (sharedPreferences.isPermissionScreen())
                            toHome()
                        else
                            toPermission()
                }
            }
        }
    }


    private fun setOnChangeViewPager2() {
        binding.viewPager2.registerOnPageChangeCallback(object : OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)

                viewModel.getPage(binding.viewPager2.currentItem, introAdapter.itemCount)
            }
        })
    }

    override fun onBackPressed(): Boolean {
        requireActivity().finish()
        exitProcess(0)
        return  true
    }
}