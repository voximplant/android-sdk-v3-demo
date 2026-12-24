/*
 * Copyright (c) 2011 - 2026, Voximplant, Inc. All rights reserved.
 */

package com.voximplant.demos.sdk.core.video.effects

import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voximplant.demos.sdk.core.video.effects.model.BlurLevel
import com.voximplant.demos.sdk.core.video.effects.model.VideoEffectTab
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class VideoEffectsViewModel @Inject constructor(
    private val videoEffectsController: VideoEffectsController,
) : ViewModel() {
    val isSupported: Boolean
        get() = videoEffectsController.isSupported

    val selectedTab = videoEffectsController.selectedTab
    val selectedBlurLevel = videoEffectsController.selectedBlurLevel
    val selectedReplacement = videoEffectsController.selectedReplacement
    val previewStream = videoEffectsController.previewStream

    fun startPreview() {
        videoEffectsController.startPreview()
    }

    fun selectTab(tab: VideoEffectTab) {
        videoEffectsController.selectTab(tab)
    }

    fun selectBlur(level: BlurLevel) {
        videoEffectsController.selectBlur(level)
    }

    fun selectReplacementAsset(assetPath: String) {
        videoEffectsController.selectReplacementAsset(assetPath)
    }

    fun selectCustomReplacement(uri: Uri) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return
        }
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.Default) {
                videoEffectsController.decode(uri)
            } ?: return@launch
            videoEffectsController.selectCustomReplacement(bitmap)
        }
    }

    fun apply() {
        videoEffectsController.commit()
    }

    fun discard() {
        videoEffectsController.discard()
    }
}
