package com.tqascend.lionandfriends.maker.ui.main.quick

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.leking.ads.util.Admob
import com.tqascend.lionandfriends.maker.R
import com.tqascend.lionandfriends.maker.core.base.BaseFragment
import com.tqascend.lionandfriends.maker.core.extention.onClick
import com.tqascend.lionandfriends.maker.core.extention.setImageActionBar
import com.tqascend.lionandfriends.maker.core.extention.showInter
import com.tqascend.lionandfriends.maker.core.extention.showReward
import com.tqascend.lionandfriends.maker.core.extention.InternetExtension.isInternetAvailable
import com.tqascend.lionandfriends.maker.core.extention.InternetExtension.isNetworkConnected
import com.tqascend.lionandfriends.maker.databinding.FragmentQuickBinding
import com.tqascend.lionandfriends.maker.ui.main.customize.CustomizeFragment
import com.tqascend.lionandfriends.maker.utils.BlockableFrameLayout
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class QuickFragment : BaseFragment<FragmentQuickBinding, QuickViewModel>(
    FragmentQuickBinding::inflate,
    QuickViewModel::class.java
) {

    private val adapter by lazy {
        QuickMixAdapter(viewModel).apply {   // ← truyền viewModel thay vì context
            onItemClick = { item, loaded ->
                val isOnlineItem = item.template.id.startsWith("online_")
                val hasNetwork = isInternetAvailable(requireContext())
                val hasValidatedInternet = isNetworkConnected(requireContext())

                if (isOnlineItem && !hasNetwork) {
                    showNoInternetDialog()
                } else if (isOnlineItem && !hasValidatedInternet) {
                    showUnstableNetworkDialog()
                } else if (!loaded) {
                    showToast(R.string.please_wait)
                }else{

                val args = CustomizeFragment.newArgs(
                    templateIndex = item.templateIndex,
                    isEdit = false,
                    savedSelections = item.selections
                )

                showReward {
                    findNavController().navigate(R.id.action_quick_to_custom, args)
                }
            }}
            onRegenerateClick = { pos -> viewModel.regenerateAt(pos) }
        }
    }

    private fun initNativeCollab() {
        if (com.tqascend.lionandfriends.maker.utils.WebViewCompatibility.shouldDisableWebViewAds) {
            binding.flNativeCollab.removeAllViews()
            return
        }
        Admob.getInstance().loadNativeCollapNotBanner(
            requireContext(),
            getString(R.string.native_cl_quick),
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
    override fun initView() {
        initNativeCollab()
        setImageActionBar(binding.actionBar.btnActionBarLeft, R.drawable.back_app)
        binding.recyclerViewQuick.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter       = this@QuickFragment.adapter
            itemAnimator  = null
        }
        binding.recyclerViewQuick.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                notifyVisibleRange()
            }
            // ✅ Báo ngay khi scroll dừng — ưu tiên load đúng vùng đang xem
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) notifyVisibleRange()
            }
        })

        binding.btnRefreshAll.setOnClickListener {

            viewModel.forceGenerate()
        }

        // Chốt chế độ dữ liệu ngay khi đi từ Home vào Quick:
        // offline chỉ sinh item local; online mới cho phép dùng catalogue online.
        val isOnlineOnEntry = isInternetAvailable(requireContext()) &&
                isNetworkConnected(requireContext())
        viewModel.generate(isOnlineOnEntry)
    }

    private fun notifyVisibleRange() {
        val lm    = binding.recyclerViewQuick.layoutManager as? GridLayoutManager ?: return
        val first = lm.findFirstVisibleItemPosition()
        val last  = lm.findLastVisibleItemPosition()
        if (first == RecyclerView.NO_POSITION) return
        viewModel.updateVisibleRange(first, last)
    }

    override fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.items.collect { list ->
                        adapter.submitList(viewModel.visibleItems(list)) {
                            // RecyclerView layout xong → báo visible range ngay
                            binding.recyclerViewQuick.post { notifyVisibleRange() }
                        }
                    }
                }
                launch {
                    var previousState: Boolean? = null
                    viewModel.networkOnline.collect { isOnline ->
                        val lostWhileVisible = previousState == true && !isOnline
                        previousState = isOnline

                        if (lostWhileVisible) showNoInternetDialog()

                        adapter.submitList(viewModel.visibleItems()) {
                            if (isOnline) {
                                binding.recyclerViewQuick.post { notifyVisibleRange() }
                            }
                        }
                    }
                }
                launch {
                    viewModel.readyKey.collect { key ->
                        // Luôn notify holder sau khi bitmap hoàn tất. Khi offline,
                        // submitList đơn thuần không đủ vì DiffUtil thấy model
                        // không đổi và sẽ không bind lại item đang hiện loading.
                        adapter.submitList(viewModel.visibleItems()) {
                            adapter.notifyKeyReady(key)
                        }
                    }
                }
//                launch {
//                    viewModel.isLoading.collect { loading ->
//                        binding.btnRefreshAll?.isEnabled = !loading
//                        if (loading) showLoadingSafe() else hideLoadingSafe()
//                    }
//                }
            }
        }
    }
    override fun viewListener() {
        binding.actionBar.btnActionBarLeft.onClick {
            findNavController().navigateUp()
        }
    }

    override fun bindViewModel() {}

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): FragmentQuickBinding = FragmentQuickBinding.inflate(inflater, container, false)

    override fun onResume() {
        super.onResume()
        hideLoadingSafe()
    }
}
