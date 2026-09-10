package com.tqascend.lionandfriends.maker.ui.main.successcosplay

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.navigation.fragment.findNavController
import com.leking.ads.util.Admob
import com.tqascend.lionandfriends.maker.R
import com.tqascend.lionandfriends.maker.core.base.BaseFragment
import com.tqascend.lionandfriends.maker.core.extention.gone
import com.tqascend.lionandfriends.maker.core.extention.onClick
import com.tqascend.lionandfriends.maker.core.extention.policy
import com.tqascend.lionandfriends.maker.core.extention.popBack
import com.tqascend.lionandfriends.maker.core.extention.select
import com.tqascend.lionandfriends.maker.core.extention.setImageActionBar
import com.tqascend.lionandfriends.maker.core.extention.setTextActionBar
import com.tqascend.lionandfriends.maker.core.extention.shareApp
import com.tqascend.lionandfriends.maker.core.extention.showInter
import com.tqascend.lionandfriends.maker.core.extention.showReward
import com.tqascend.lionandfriends.maker.core.extention.showReward1
import com.tqascend.lionandfriends.maker.core.extention.toLangFromSetting
import com.tqascend.lionandfriends.maker.core.extention.visible
import com.tqascend.lionandfriends.maker.core.helper.RateHelper
import com.tqascend.lionandfriends.maker.databinding.FragmentSettingBinding
import com.tqascend.lionandfriends.maker.databinding.FragmentSettingBinding.inflate
import com.tqascend.lionandfriends.maker.databinding.FragmentSuccessCosplayBinding
import com.tqascend.lionandfriends.maker.ui.main.cosplay.CosplayViewModel
import com.tqascend.lionandfriends.maker.ui.main.setting.SettingViewModel
import com.tqascend.lionandfriends.maker.ui.main.show.ShowViewModel
import com.tqascend.lionandfriends.maker.utils.BlockableFrameLayout
import com.tqascend.lionandfriends.maker.utils.state.RateState
import kotlin.collections.get
import kotlin.div
import kotlin.text.toFloat
import kotlin.times

class SuccessCosplayFragment : BaseFragment<FragmentSuccessCosplayBinding, SuccessCosplayViewModel>( FragmentSuccessCosplayBinding::inflate, SuccessCosplayViewModel::class.java) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupBackPressHandler()
    }

    private fun setupBackPressHandler() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {

                }
            }
        )
    }
    private fun initNativeCollab() {
        if (com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds) {
            binding.flNativeCollab.removeAllViews()
            return
        }
        Admob.getInstance().loadNativeCollapNotBanner(
            requireContext(),
            getString(R.string.native_cl_cosplay_success),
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
    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): FragmentSuccessCosplayBinding = FragmentSuccessCosplayBinding.inflate(inflater, container, false)

    override fun initView() {
        initNativeCollab()
        binding.apply {
            txtShow.isSelected = true
            setupActionBar()
            val userBitmap = viewModelActivity.userResultBitmap
            if (userBitmap != null && !userBitmap.isRecycled) {
                imvImage2.setImageBitmap(userBitmap)
            }

            // imvImage3 = ảnh cosplay gốc
            val cosplayBitmap = viewModelActivity.cosplayBitmap
            if (cosplayBitmap != null && !cosplayBitmap.isRecycled) {
                imvImage3.setImageBitmap(cosplayBitmap)
            }

            val percent = viewModelActivity.cosplayPercent
            binding.tvMatchPercent.text = "$percent%"
            updateProgressBar(percent)
        }
    }
    private fun updateProgressBar(percent: Int) {
        binding.progressTrack.post {
            val trackW = binding.progressTrack.width.toFloat()
            val fillMarginStartPx = 7 * resources.displayMetrics.density // margin 7dp từ XML
            val fillW = trackW - fillMarginStartPx
            val targetScale = percent / 100f
            val adjustedScale = targetScale * fillW / trackW

            binding.progressFill.pivotX = 0f
            binding.progressFill.pivotY = binding.progressFill.height / 2f
            binding.progressFill.scaleX = adjustedScale
            binding.progressFill.scaleY = 1f

            val starW = binding.imgStar.width.toFloat()
            binding.imgStar.translationX = fillMarginStartPx + fillW * targetScale - starW / 2f
        }
    }
    private fun FragmentSuccessCosplayBinding.setupActionBar() {
        actionBar.apply {
            tvCenter.select()
            setImageActionBar(
                btnActionBarRight,
                R.drawable.ic_home
            )
            setTextActionBar(
                tvCenter,
                getString(R.string.successful)
            )
        }
    }







    override fun viewListener() {
        binding.apply {
            setupActionBarListeners()
            setupNavigationListeners()
        }
    }

    private fun FragmentSuccessCosplayBinding.setupActionBarListeners() {
        actionBar.btnActionBarRight.onClick {
            showInter {
                findNavController().navigate(R.id.action_successCosplay_to_home)

            }
        }
    }

    private fun FragmentSuccessCosplayBinding.setupNavigationListeners() {
        btnTryAgain.onClick {
            showReward1{
                val cosplayEntry = runCatching {
                    findNavController().getBackStackEntry(R.id.cosplay)
                }.getOrNull()

                cosplayEntry?.let {
                    val factory = androidx.hilt.navigation.HiltViewModelFactory(requireContext(), it)
                    val cosplayViewModel = androidx.lifecycle.ViewModelProvider(it, factory)[CosplayViewModel::class.java]
                    cosplayViewModel.randomize()
                }

                viewModelActivity.shouldRestartShow = true  // ← báo ShowFragment reset
                popBack()
            }

        }
    }


    override fun observeData() {}

    override fun bindViewModel() {}
}
