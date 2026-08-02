
package com.tqascend.lionandfriends.maker.ui.main.createPony

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.leking.ads.util.Admob
import com.tqascend.lionandfriends.maker.R
import com.tqascend.lionandfriends.maker.ViewModelActivity
import com.tqascend.lionandfriends.maker.core.base.BaseFragment
import com.tqascend.lionandfriends.maker.core.extention.InternetExtension.isInternetAvailable
import com.tqascend.lionandfriends.maker.core.extention.InternetExtension.isNetworkConnected
import com.tqascend.lionandfriends.maker.core.extention.logEvent
import com.tqascend.lionandfriends.maker.core.extention.safeNavigate
import com.tqascend.lionandfriends.maker.core.extention.setImageActionBar
import com.tqascend.lionandfriends.maker.core.extention.setTextActionBar
import com.tqascend.lionandfriends.maker.core.extention.showInter
import com.tqascend.lionandfriends.maker.core.extention.showReward
import com.tqascend.lionandfriends.maker.data.model.custom.CustomModel
import com.tqascend.lionandfriends.maker.databinding.FragmentChoosePonyBinding
import com.tqascend.lionandfriends.maker.ui.main.customize.CustomizeFragment.Companion.ARG_TEMPLATE_ID
import com.tqascend.lionandfriends.maker.ui.main.customize.CustomizeFragment.Companion.ARG_TEMPLATE_INDEX
import com.tqascend.lionandfriends.maker.utils.BlockableFrameLayout
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.collections.get
import kotlin.compareTo
import kotlin.text.category

@AndroidEntryPoint
class ChoosePonyFragment : BaseFragment<FragmentChoosePonyBinding, ChoosePonyViewModel>(
    FragmentChoosePonyBinding::inflate,
    ChoosePonyViewModel::class.java
) {
    private val mainViewModel: ViewModelActivity by activityViewModels()
    private lateinit var adapter: ChoosePonyAdapter
    private var isFirstLoad = true
    private fun initNativeCollab() {
        if (com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds) {
            binding.flNativeCollab.removeAllViews()
            return
        }
        Admob.getInstance().loadNativeCollapNotBanner(
            requireContext(),
            getString(R.string.native_cl_category),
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
    ): FragmentChoosePonyBinding = FragmentChoosePonyBinding.inflate(inflater, container, false)

    override fun initView() {
        initNativeCollab()
        setImageActionBar(binding.actionBar.btnActionBarLeft, R.drawable.back_app)
        setTextActionBar(
            binding.actionBar.tvCenter,
            getString(R.string.category)
        )

        adapter = ChoosePonyAdapter { character, position ->
            val position1 = when {
                character.id.startsWith("online_")   -> character.id.removePrefix("online_")
                character.id.startsWith("template_") -> character.id.removePrefix("template_")
                else -> character.id
            }
            logEvent("click_item_${position1}", character.avatar)
            Log.d("logevent","click_item_${position1}- ${character.avatar}" )
            if (character.id.startsWith("online_")) {
                if (!isInternetAvailable(requireContext())) {
                    showUnstableNetworkDialog(); return@ChoosePonyAdapter
                }
                viewLifecycleOwner.lifecycleScope.launch {
                    val hasInternet = withContext(Dispatchers.IO) {
                        isNetworkConnected(requireContext())
                    }
                    if (!hasInternet) showUnstableNetworkDialog()
                    else showInter {
                        navigateToCustomize(character, position)
                    }
                }
            } else {
                // ✅ Offline item — verify data tồn tại trước khi navigate
                val safeIndex = mainViewModel.templates.value.indexOfFirst { it.id == character.id }
                if (safeIndex < 0) {
                    showToast(getString(R.string.download_failed_please_try_again_later)); return@ChoosePonyAdapter
                }
                navigateToCustomize(character, safeIndex)
            }
        }

        binding.recycleChoose.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter       = this@ChoosePonyFragment.adapter
            itemAnimator  = null
        }
    }
    private fun navigateToCustomize(character: CustomModel, index: Int) {
        val templates = mainViewModel.templates.value
        if (index < 0 || index >= templates.size) {
            showToast(getString(R.string.download_failed_please_try_again_later))
            return
        }
        // Verify khớp
        val correctIndex = if (templates[index].id == character.id) {
            index
        } else {
            templates.indexOfFirst { it.id == character.id }
                .takeIf { it >= 0 }
                ?: run {
                    showToast(getString(R.string.download_failed_please_try_again_later))
                    return
                }
        }
        findNavController().safeNavigate(
            R.id.action_createPony_to_custom,
            bundleOf(
                ARG_TEMPLATE_INDEX to correctIndex,
                ARG_TEMPLATE_ID to character.id  // ✅ Pass thêm id để verify
            )
        )
    }
    override fun viewListener() {
        binding.actionBar.btnActionBarLeft.setOnClickListener { findNavController().navigateUp() }
    }

    override fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    kotlinx.coroutines.flow.combine(
                        mainViewModel.templates,
                        mainViewModel.isFetchingOnlineFlow
                    ) { templates, isFetching -> Pair(templates, isFetching) }
                        .collect { (templates, isFetching) ->
                            // ✅ Lọc theo trạng thái mạng
                            val hasInternet = withContext(Dispatchers.IO) {
                                isInternetAvailable(requireContext())
                            }
                            val filteredTemplates = if (hasInternet) {
                                templates // có mạng → show tất cả
                            } else {
                                templates.filter { !it.id.startsWith("online_") } // mất mạng → chỉ offline
                            }

                            adapter.submitList(filteredTemplates)

                            if (isFirstLoad && !isFetching) {
                                isFirstLoad = false
                                if (filteredTemplates.size <= 1) showNoInternetDialog()
                            }
                        }
                }

                launch {
                    mainViewModel.templates.collect { templates ->
                        val hasOnline = templates.any { it.id.startsWith("online_") }
                        if (!hasOnline && !mainViewModel.isFetchingOnlineFlow.value) {
                            val hasInternet = withContext(Dispatchers.IO) {
                                isInternetAvailable(requireContext())
                            }
                            if (hasInternet) mainViewModel.fetchOnlineTemplates()
                        }
                    }
                }

                launch {
                    mainViewModel.error.collect { error ->
                        error?.let { showSnackbar(it) }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewLifecycleOwner.lifecycleScope.launch {
            val hasInternet = withContext(Dispatchers.IO) {
                isInternetAvailable(requireContext())
            }
            val templates = mainViewModel.templates.value
            val filtered = if (hasInternet) {
                templates
            } else {
                templates.filter { !it.id.startsWith("online_") }
            }
            adapter.submitList(filtered)

            // Fetch online nếu có mạng mà chưa có data online
            if (hasInternet) {
                val hasOnline = templates.any { it.id.startsWith("online_") }
                if (!hasOnline && !mainViewModel.isFetchingOnlineFlow.value) {
                    mainViewModel.fetchOnlineTemplates()
                }
            }
        }
    }

    override fun bindViewModel() {}
}
