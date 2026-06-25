package com.tq.accendlab.lionandfriends.maker.ui.main.random

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.widget.AppCompatImageView
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.leking.ads.util.Admob
import com.tq.accendlab.lionandfriends.maker.R
import com.tq.accendlab.lionandfriends.maker.core.base.BaseFragment
import com.tq.accendlab.lionandfriends.maker.core.extention.InternetExtension.isInternetAvailable
import com.tq.accendlab.lionandfriends.maker.core.extention.InternetExtension.isNetworkConnected
import com.tq.accendlab.lionandfriends.maker.core.extention.onClick
import com.tq.accendlab.lionandfriends.maker.core.extention.popBack
import com.tq.accendlab.lionandfriends.maker.core.extention.select
import com.tq.accendlab.lionandfriends.maker.core.extention.setImageActionBar
import com.tq.accendlab.lionandfriends.maker.core.extention.setTextActionBar
import com.tq.accendlab.lionandfriends.maker.core.extention.showInter
import com.tq.accendlab.lionandfriends.maker.core.extention.showReward
import com.tq.accendlab.lionandfriends.maker.databinding.FragmentRandomBinding
import com.tq.accendlab.lionandfriends.maker.ui.main.cosplay.CosplayViewModel
import com.tq.accendlab.lionandfriends.maker.ui.main.customize.CustomizeFragment
import com.tq.accendlab.lionandfriends.maker.utils.BlockableFrameLayout
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.collections.forEach
import kotlin.text.get

@AndroidEntryPoint
class RandomFragment : BaseFragment<FragmentRandomBinding, RandomViewModel>(
    FragmentRandomBinding::inflate,
    RandomViewModel::class.java
) {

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
    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): FragmentRandomBinding = FragmentRandomBinding.inflate(inflater, container, false)

    override fun initView() {
        initNativeCollab()
        binding.setupActionBar()
    }

    private fun FragmentRandomBinding.setupActionBar() {
        actionBar.apply {
            tvCenter.select()
            setImageActionBar(btnActionBarLeft, R.drawable.back_app)
            setImageActionBar(btnActionBarRight, R.drawable.next_app)
            setTextActionBar(tvCenter, getString(R.string.random))
        }
    }

    override fun viewListener() {
        binding.apply {
            actionBar.btnActionBarLeft.onClick {
               showInter {
                   popBack()
               }
            }
            random.onClick {
                showReward {
                    val isOnline = isNetworkConnected(requireContext()) && isInternetAvailable(requireContext())
                    viewModel.randomize(isOnline = isOnline)
                }
            }
            actionBar.btnActionBarRight.onClick {
                val item = viewModel.randomItem.value ?: return@onClick

                val isOnline = isNetworkConnected(requireContext()) && isInternetAvailable(requireContext())
                val templateId = viewModelActivity.templates.value.getOrNull(item.templateIndex)?.id ?: ""
                if (templateId.startsWith("online_") && !isOnline) {
                    showUnstableNetworkDialog()
                    return@onClick
                }

                val args = CustomizeFragment.newArgs(
                    templateIndex = item.templateIndex,
                    isEdit = false,
                    savedSelections = item.selections
                )
              showInter {
                  findNavController().navigate(R.id.action_random_to_custom, args)
              }
            }
        }
    }

    override fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.isDataReady.collect { ready ->
                if (ready && viewModel.randomItem.value == null) {
                    val isOnline = isNetworkConnected(requireContext()) && isInternetAvailable(requireContext())
                    viewModel.randomize(isOnline = isOnline)
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.randomItem.collectLatest { item ->
                item ?: return@collectLatest

                // ✅ Nếu đã có cache bitmap thì không render lại
                val cached = viewModel.cachedBitmap
                if (cached != null && !cached.isRecycled) {
                    showBitmap(cached)
                    return@collectLatest
                }

                renderCharacter(item)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // ✅ Khi back về: dùng lại bitmap đã cache
        val cached = viewModel.cachedBitmap
        if (cached != null && !cached.isRecycled) {
            showBitmap(cached)
        }
    }

    private fun renderCharacter(item: RandomViewModel.RandomItem) {
        viewLifecycleOwner.lifecycleScope.launch {
            val paths = item.resolvedPaths.filterNotNull()
            if (paths.isEmpty()) return@launch
            binding.imvImage.setImageDrawable(null)
            showLoadingSafe()

            val bitmaps = withContext(Dispatchers.IO) {
                paths.map { path ->
                    async {
                        runCatching {
                            Glide.with(requireContext())
                                .asBitmap()
                                .load(path)
                                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                                .override(800)
                                .submit()
                                .get()
                        }.getOrNull()
                    }
                }.awaitAll().filterNotNull()
            }

            hideLoadingSafe()
            if (bitmaps.isEmpty()) return@launch

            val merged = mergeBitmaps(bitmaps)

            // ✅ Lưu vào cache
            viewModel.setCachedBitmap(merged)

            withContext(Dispatchers.Main) {
                showBitmap(merged)
            }
        }
    }

    private fun showBitmap(bitmap: Bitmap) {
        binding.imvImage.apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageBitmap(bitmap)
        }
    }

    private fun mergeBitmaps(bitmaps: List<Bitmap>): Bitmap {
        val size = 800
        val merged = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(merged)
        bitmaps.forEach { bmp ->
            val scaled = if (bmp.width == size && bmp.height == size) bmp
            else Bitmap.createScaledBitmap(bmp, size, size, true)
            canvas.drawBitmap(scaled, 0f, 0f, null)
            if (scaled != bmp) scaled.recycle()
        }
        return merged
    }

    override fun bindViewModel() {}
}