package com.tqascend.lionandfriends.maker.ui.main.home


import android.Manifest
import android.content.pm.PackageManager
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.facebook.ads.InterstitialAd
import com.google.android.gms.ads.rewarded.RewardItem
import com.leking.ads.callback.RewardCallback
import com.leking.ads.util.Admob
import com.tqascend.lionandfriends.maker.R
import com.tqascend.lionandfriends.maker.MainActivity
import com.tqascend.lionandfriends.maker.ViewModelActivity
import com.tqascend.lionandfriends.maker.core.base.BackPressHandler
import com.tqascend.lionandfriends.maker.core.base.BaseFragment
import com.tqascend.lionandfriends.maker.core.extention.InternetExtension.isInternetAvailable
import com.tqascend.lionandfriends.maker.core.extention.InternetExtension.isNetworkConnected
import com.tqascend.lionandfriends.maker.core.extention.checkPermissions
import com.tqascend.lionandfriends.maker.core.extention.goToSettings
import com.tqascend.lionandfriends.maker.core.extention.onClick
import com.tqascend.lionandfriends.maker.core.extention.requestPermission
import com.tqascend.lionandfriends.maker.core.extention.setImageActionBar
import com.tqascend.lionandfriends.maker.core.extention.showInter
import com.tqascend.lionandfriends.maker.core.extention.showReward
import com.tqascend.lionandfriends.maker.core.extention.toSettingFromHome
import com.tqascend.lionandfriends.maker.core.helper.PermissionHelper
import com.tqascend.lionandfriends.maker.core.helper.RateHelper.showRateDialog
import com.tqascend.lionandfriends.maker.databinding.FragmentHomeBinding
import com.tqascend.lionandfriends.maker.ui.main.quick.QuickViewModel
import com.tqascend.lionandfriends.maker.ui.onboarding.permission.PermissionViewModel
import com.tqascend.lionandfriends.maker.utils.BlockableFrameLayout
import com.tqascend.lionandfriends.maker.utils.key.RequestKey
import com.tqascend.lionandfriends.maker.utils.state.RateState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.lang.System.exit

@AndroidEntryPoint
class HomeFragment : BaseFragment<FragmentHomeBinding, HomeViewModel>(
    FragmentHomeBinding::inflate, HomeViewModel::class.java
), BackPressHandler {

    private val mainViewModel: ViewModelActivity by activityViewModels()
    private val permissionsViewModel: PermissionViewModel by activityViewModels()
    private var countRate = 0
    private var assistantGuideStep = -1

    override fun inflateBinding(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): FragmentHomeBinding = FragmentHomeBinding.inflate(inflater, container, false)

    override fun initView() {
        initNativeCollab()
        setupOfflineAssistant()
        binding.actionBar.apply {
            setImageActionBar(btnActionBarRight, R.drawable.ic_settings)
        }
    }

    private fun initNativeCollab() {
        if (com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds) {
            binding.flNativeCollab.removeAllViews()
            return
        }
        Admob.getInstance().loadNativeCollapNotBanner(
            requireContext(),
            getString(R.string.native_cl_home),
            binding.flNativeCollab
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d("PERF2", "HomeFragment onViewCreated: ${System.currentTimeMillis()}")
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

    override fun onResume() {
        super.onResume()
        Log.d("PERF2", "HomeFragment onResume: ${System.currentTimeMillis()}")
        val mainActivity = activity as? MainActivity ?: return
        when {
            mainActivity.consumeReturnedFromChoose() -> showOfflineAssistant(
                getString(R.string.assistant_need_help)
            )
            mainActivity.consumeLaunchAssistantGreeting() -> showLaunchGreeting()
        }
    }

    private fun setupOfflineAssistant() {
        binding.btnCloseAssistant.setOnClickListener { hideOfflineAssistant() }
        binding.btnAssistantGuide.setOnClickListener { showNextGuideStep() }
    }

    private fun showLaunchGreeting() {
        val preferences = requireContext().getSharedPreferences(
            "offline_assistant", Context.MODE_PRIVATE
        )
        val hasWelcomed = preferences.getBoolean("has_welcomed", false)
        val message = if (hasWelcomed) {
            getString(R.string.assistant_welcome_back, getString(R.string.app_name))
        } else {
            preferences.edit().putBoolean("has_welcomed", true).apply()
            getString(R.string.assistant_first_welcome, getString(R.string.app_name))
        }
        showOfflineAssistant(message)
    }

    private fun showOfflineAssistant(message: String) {
        assistantGuideStep = -1
        binding.tvAssistantMessage.text = message
        binding.btnAssistantGuide.setText(R.string.assistant_guide_button)
        binding.offlineAssistant.visibility = View.VISIBLE
        binding.offlineAssistant.alpha = 0f
        binding.offlineAssistant.translationY = 48f
        binding.offlineAssistant.animate()
            .alpha(1f).translationY(0f).setDuration(350L).start()

        binding.assistantMascot.post {
            binding.assistantMascot.pivotX = binding.assistantMascot.width * 0.5f
            binding.assistantMascot.pivotY = binding.assistantMascot.height.toFloat()
            binding.assistantMascot.animate().cancel()
            binding.assistantMascot.rotation = -2f
            binding.assistantMascot.animate().rotation(2f).setDuration(450L).withEndAction {
                binding.assistantMascot.animate().rotation(0f).setDuration(250L).start()
            }.start()
        }
    }

    private fun showNextGuideStep() {
        val messages = intArrayOf(
            R.string.assistant_guide_choose,
            R.string.assistant_guide_customize,
            R.string.assistant_guide_save
        )
        assistantGuideStep++
        if (assistantGuideStep >= messages.size) {
            hideOfflineAssistant()
            return
        }
        binding.tvAssistantMessage.text = getString(messages[assistantGuideStep])
        binding.btnAssistantGuide.setText(
            if (assistantGuideStep == messages.lastIndex) {
                R.string.assistant_done_button
            } else {
                R.string.assistant_next_button
            }
        )
    }

    private fun hideOfflineAssistant() {
        binding.offlineAssistant.animate().cancel()
        binding.offlineAssistant.visibility = View.GONE
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            findNavController().navigate(R.id.action_home_to_web)
        } else {
            showToast(R.string.granted_camera) // hoặc thông báo lỗi
        }
    }

    private fun checkCameraAndNavigate() {
        when {
            // ✅ Đã có quyền → navigate
            requireContext().checkPermissions(PermissionHelper.cameraPermission) -> {
                findNavController().navigate(R.id.action_home_to_web)
            }

            // ✅ Từ chối 2 lần → mở Settings
            permissionsViewModel.shouldCameraGoToSettings() -> {
                activity?.goToSettings()
            }

            // ✅ Chưa có → xin quyền
            else -> {
                requestPermission(
                    PermissionHelper.cameraPermission,
                    RequestKey.CAMERA_PERMISSION_CODE
                )
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted =
            grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }

        when (requestCode) {
            RequestKey.CAMERA_PERMISSION_CODE -> {
                if (granted) {
                    viewModel.onCameraGranted()
                    findNavController().navigate(R.id.action_home_to_web)
                } else {
                    permissionsViewModel.onCameraDenied()
                }
            }
        }
    }

    override fun viewListener() {
        binding.apply {
            btnCreate.onClick {
                    showInter {
                        findNavController().navigate(R.id.action_home_to_createPony)
                    }

            }
            btnMyAlbum.onClick {
                findNavController().navigate(R.id.action_home_to_myPony)
            }
            btnRandom.onClick(1000) {
                    showInter {
                        findNavController().navigate(R.id.action_home_to_random)
                    }

            }
            btnQuick.onClick(1000) {
                    showInter {
                        findNavController().navigate(R.id.action_home_to_quick)
                    }

            }
            btnWeb.onClick(1000) {
//                checkCameraAndNavigate()

                    showInter {
                        findNavController().navigate(R.id.action_home_to_web)
                    }

            }
            btnCosPlay.onClick(1000) {
                    showInter {
                    findNavController().navigate(R.id.action_home_to_cosplay)
                }
            }
            actionBar.btnActionBarRight.onClick { toSettingFromHome() }
        }
    }

    override fun observeData() {
        binding.root.post {
            Log.d("PERF2", "HomeFragment first frame: ${System.currentTimeMillis()}")
            if (!isAdded || isDetached) return@post
            binding.tv1.isSelected = true
            binding.tv2.isSelected = true
            binding.tv3.isSelected = true
            binding.tv4.isSelected = true
            binding.tv5.isSelected = true
            binding.tv6.isSelected = true

            viewLifecycleOwner.lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    mainViewModel.error.collect { error ->
                        error?.let { Log.e("HomeFragment", "❌ $it") }
                    }
                }
            }
        }
    }

    override fun bindViewModel() {}

    override fun onBackPressed(): Boolean {
        countRate = sharedPreferences.isBackRequest() + 1
        sharedPreferences.setBackRequest(countRate)
        if (!sharedPreferences.isRateRequest() && countRate % 2 == 0) {
            showRateDialog(requireActivity(), sharedPreferences) { state ->
                if (state != RateState.CANCEL) showToast(R.string.have_rated)
                requireActivity().finish()
                exit(0)
            }
        } else {
            requireActivity().finish()
            exit(0)
        }
        return true
    }
}
