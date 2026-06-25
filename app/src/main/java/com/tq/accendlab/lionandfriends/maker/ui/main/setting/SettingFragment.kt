package com.tq.accendlab.lionandfriends.maker.ui.main.setting

import androidx.fragment.app.viewModels
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.tq.accendlab.lionandfriends.maker.R
import com.tq.accendlab.lionandfriends.maker.core.base.BaseFragment
import com.tq.accendlab.lionandfriends.maker.core.extention.gone
import com.tq.accendlab.lionandfriends.maker.core.extention.onClick
import com.tq.accendlab.lionandfriends.maker.core.extention.policy
import com.tq.accendlab.lionandfriends.maker.core.extention.popBack
import com.tq.accendlab.lionandfriends.maker.core.extention.select
import com.tq.accendlab.lionandfriends.maker.core.extention.setImageActionBar
import com.tq.accendlab.lionandfriends.maker.core.extention.setTextActionBar
import com.tq.accendlab.lionandfriends.maker.core.extention.shareApp
import com.tq.accendlab.lionandfriends.maker.core.extention.toHomeFromSetting
import com.tq.accendlab.lionandfriends.maker.core.extention.toLangFromSetting
import com.tq.accendlab.lionandfriends.maker.core.extention.visible
import com.tq.accendlab.lionandfriends.maker.core.helper.RateHelper
import com.tq.accendlab.lionandfriends.maker.databinding.FragmentQuickBinding
import com.tq.accendlab.lionandfriends.maker.databinding.FragmentSettingBinding
import com.tq.accendlab.lionandfriends.maker.ui.main.quick.QuickViewModel
import com.tq.accendlab.lionandfriends.maker.utils.state.RateState
import dagger.hilt.android.AndroidEntryPoint
import kotlin.getValue
@AndroidEntryPoint
class SettingFragment : BaseFragment<FragmentSettingBinding, SettingViewModel>( FragmentSettingBinding::inflate, SettingViewModel::class.java) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupBackPressHandler()
    }

    private fun setupBackPressHandler() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    popBack()
                }
            }
        )
    }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): FragmentSettingBinding = FragmentSettingBinding.inflate(inflater, container, false)

    override fun initView() {
        binding.apply {

            setupActionBar()
            setupActionTiltleBar()
            setupRateButton()
        }
    }

    private fun FragmentSettingBinding.setupActionBar() {
        actionBar.apply {
            setImageActionBar(
                btnActionBarLeft,
                R.drawable.back_app
            )
        }
    }
    private fun FragmentSettingBinding.setupActionTiltleBar() {
        layoutTitleBar.apply {
            layoutTitle.apply {
                txt1.isSelected = true
                txt2.isSelected = true
                txt3.isSelected = true
                txt4.isSelected = true
                setTextActionBar(
                    txtLang,
                    getString(R.string.settings)
                )
                txtLang.isSelected =true
            }
        }
    }



    private fun FragmentSettingBinding.setupRateButton() {
        if (sharedPreferences.isRateRequest()) {
            btnRate.gone()
        } else {
            btnRate.visible()
        }
    }



    override fun viewListener() {
        binding.apply {
            setupActionBarListeners()
            setupNavigationListeners()
        }
    }

    private fun FragmentSettingBinding.setupActionBarListeners() {
        actionBar.btnActionBarLeft.onClick {
            popBack()
        }
    }

    private fun FragmentSettingBinding.setupNavigationListeners() {
        btnLang.onClick {
            toLangFromSetting()
        }

        btnPolicy.onClick {
            policy()
        }

        btnRate.onClick {
            RateHelper.showRateDialog(requireActivity(), sharedPreferences) { state ->
                if (state != RateState.CANCEL) {
                    btnRate.gone()
                    showToast(R.string.have_rated)
                }
            }
        }

        btnShare.onClick {
            shareApp()
        }
    }


    override fun observeData() {}

    override fun bindViewModel() {}
}