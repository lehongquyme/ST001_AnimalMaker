package com.tqascend.lionandfriends.maker.ui.onboarding.permission

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.leking.ads.util.Admob
import com.tqascend.lionandfriends.maker.R
import com.tqascend.lionandfriends.maker.core.base.BackPressHandler
import com.tqascend.lionandfriends.maker.core.base.BaseFragment
import com.tqascend.lionandfriends.maker.core.extention.checkPermissions
import com.tqascend.lionandfriends.maker.core.extention.goToSettings
import com.tqascend.lionandfriends.maker.core.extention.gone
import com.tqascend.lionandfriends.maker.core.extention.invisible
import com.tqascend.lionandfriends.maker.core.extention.onClick
import com.tqascend.lionandfriends.maker.core.extention.requestPermission
import com.tqascend.lionandfriends.maker.core.extention.select
import com.tqascend.lionandfriends.maker.core.extention.setTextActionBar
import com.tqascend.lionandfriends.maker.core.extention.showInter
import com.tqascend.lionandfriends.maker.core.extention.showReward
import com.tqascend.lionandfriends.maker.core.extention.toHomeFromPermission
import com.tqascend.lionandfriends.maker.core.extention.visible
import com.tqascend.lionandfriends.maker.core.helper.PermissionHelper
import com.tqascend.lionandfriends.maker.core.helper.StringHelper
import com.tqascend.lionandfriends.maker.databinding.FragmentPermissionBinding
import com.tqascend.lionandfriends.maker.utils.key.RequestKey
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.system.exitProcess

@AndroidEntryPoint
class PermissionFragment : BaseFragment<FragmentPermissionBinding, PermissionViewModel>(
    FragmentPermissionBinding::inflate, PermissionViewModel::class.java
), BackPressHandler {


    override fun viewListener() {
            binding.tvContinue.invisible()
            binding.swPermission.onClick(1500) { handlePermissionRequest(isStorage = true) }
            binding.swNotification.onClick(1500) { handlePermissionRequest(isStorage = false) }
            binding.tvContinue.onClick(1000) {
                showInter{
                    handleContinue()}
                }
//
//                handleContinue() }
        lifecycleScope.launch {
            delay(3000)
            if (isAdded) binding.tvContinue.visible()
        }
    }

    override fun inflateBinding(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): FragmentPermissionBinding = FragmentPermissionBinding.inflate(inflater, container, false)

    override fun initView() {
        binding.setupActionBar()
        if (com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds) {
            binding.nativeAds.gone()
        } else {
            binding.nativeAds.post {
                Admob.getInstance().loadNativeAd(
                    requireContext(),
                    getString(R.string.native_per),
                    binding.nativeAds,
                    R.layout.ads_native_collap_avg
                )
            }
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            binding.btnStorage.visible()
            binding.btnNotification.gone()
        } else {
            binding.btnNotification.visible()
            binding.btnStorage.gone()
        }
        // cập nhật UI switch khi vào màn
        updatePermissionUI(
            requireContext().checkPermissions(PermissionHelper.storagePermission),
            true
        )
        updatePermissionUI(
            requireContext().checkPermissions(PermissionHelper.notificationPermission),
            false
        )
    }

    private fun FragmentPermissionBinding.setupActionBar() {
        actionBar.apply {
            tvStart.select()
            setTextActionBar(tvStart, getString(R.string.permission))
        }
    }


// ❌ Xóa 2 dòng này
// private var storageDenyCount = 0
// private var notificationDenyCount = 0

    private fun handlePermissionRequest(isStorage: Boolean) {
        val perms = if (isStorage) PermissionHelper.storagePermission
        else PermissionHelper.notificationPermission

        when {
            requireContext().checkPermissions(perms) ->
                showToast(if (isStorage) R.string.granted_storage else R.string.granted_notification)

            // ✅ Dùng ViewModel thay vì local count
            viewModel.shouldGoToSettings(isStorage) -> activity?.goToSettings()

            else -> requestPermission(
                perms,
                if (isStorage) RequestKey.STORAGE_PERMISSION_CODE
                else RequestKey.NOTIFICATION_PERMISSION_CODE
            )
        }
    }

    override fun onResume() {
        super.onResume()
        // ✅ Cập nhật lại UI khi quay về từ Settings hoặc sau khi grant
        updatePermissionUI(
            requireContext().checkPermissions(PermissionHelper.storagePermission),
            true
        )
        updatePermissionUI(
            requireContext().checkPermissions(PermissionHelper.notificationPermission),
            false
        )
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        val granted =
            grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }

        when (requestCode) {
            RequestKey.STORAGE_PERMISSION_CODE -> {
                if (granted) {
                    viewModel.onStorageGranted()
                } else {
                    viewModel.onStorageDenied()
                }
                // ✅ Luôn update UI dù granted hay denied
                updatePermissionUI(granted, true)
            }

            RequestKey.NOTIFICATION_PERMISSION_CODE -> {
                if (granted) {
                    viewModel.onNotificationGranted()
                } else {
                    viewModel.onNotificationDenied()
                }
                // ✅ Luôn update UI dù granted hay denied
                updatePermissionUI(granted, false)
            }
        }
    }

    private fun updatePermissionUI(granted: Boolean, isStorage: Boolean) {
        val imageView = if (isStorage) binding.swPermission else binding.swNotification
        imageView.setImageResource(if (granted) R.drawable.switch_on else R.drawable.switch_off)
    }


    override fun observeData() {}

    override fun initText() {
        binding.actionBar.tvCenter.select()
        val textRes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            R.string.to_access_13 else R.string.to_access
        binding.txtPermission.text = TextUtils.concat(
            createColoredText(R.string.allow, R.color.app_color),
            " ",
            createColoredText(R.string.app_name, R.color.app_color),
            " ",
            createColoredText(textRes, R.color.app_color)
        )
    }

    private fun handleContinue() {
        sharedPreferences.setPermissionScreen(true)
        toHomeFromPermission()
    }

    override fun bindViewModel() {}

    private fun createColoredText(
        @androidx.annotation.StringRes textRes: Int,
        @androidx.annotation.ColorRes colorRes: Int,
        font: Int = R.font.baloo2_bold
    ) = StringHelper.changeColor(requireContext(), getString(textRes), colorRes, font)

    override fun onBackPressed(): Boolean {
        requireActivity().finish()
        exitProcess(0)
        return true
    }
}
