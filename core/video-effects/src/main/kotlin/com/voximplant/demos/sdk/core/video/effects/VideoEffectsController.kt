/*
 * Copyright (c) 2011 - 2026, Voximplant, Inc. All rights reserved.
 */

package com.voximplant.demos.sdk.core.video.effects

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import com.voximplant.android.sdk.calls.LocalVideoStream
import com.voximplant.android.sdk.calls.video.CameraVideoSource
import com.voximplant.android.sdk.calls.video.ScreenCaptureVideoSource
import com.voximplant.android.sdk.video.effects.Background
import com.voximplant.android.sdk.video.effects.BackgroundSource
import com.voximplant.android.sdk.video.effects.VideoEffectsProcessor
import com.voximplant.demos.sdk.core.video.effects.model.BlurLevel
import com.voximplant.demos.sdk.core.video.effects.model.ReplacementChoice
import com.voximplant.demos.sdk.core.video.effects.model.VideoEffectTab
import com.voximplant.demos.sdk.core.video.effects.model.VideoEffectsPresetAssets
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.util.IdentityHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Applies a committed background effect to the camera [LocalVideoStream] sent to the call.
 *
 * While the effects sheet is open, draft changes go only to a separate preview stream. Apply copies
 * the draft onto the camera stream. Cancel drops the preview and leaves the camera stream as it was.
 *
 * [VideoEffectsProcessor] is created only on API 28+.
 */
@Singleton
class VideoEffectsController @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val appContext = context.applicationContext

    val isSupported: Boolean
        @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.P)
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

    private val _selectedBlurLevel = MutableStateFlow(BlurLevel.Low)
    val selectedBlurLevel = _selectedBlurLevel.asStateFlow()

    private val _selectedTab = MutableStateFlow(VideoEffectTab.Off)
    val selectedTab = _selectedTab.asStateFlow()

    private val _selectedReplacement = MutableStateFlow<ReplacementChoice>(
        ReplacementChoice.Preset(VideoEffectsPresetAssets.DEFAULT),
    )
    val selectedReplacement = _selectedReplacement.asStateFlow()

    private val _previewStream = MutableStateFlow<LocalVideoStream?>(null)
    val previewStream = _previewStream.asStateFlow()

    private var committedBlurLevel: BlurLevel = BlurLevel.Low
    private var draftBlurLevel: BlurLevel = BlurLevel.Low
    private var committedReplacement: ReplacementSource = ReplacementSource.Asset(VideoEffectsPresetAssets.DEFAULT)
    private var draftReplacement: ReplacementSource = committedReplacement
    private var committedEffect: VideoBackgroundEffect = VideoBackgroundEffect.None
    private var draftEffect: VideoBackgroundEffect = VideoBackgroundEffect.None
    private var sessionActive: Boolean = false

    private var boundStream: LocalVideoStream? = null
    private var previewVideoStream: LocalVideoStream? = null
    private val attached = IdentityHashMap<LocalVideoStream, VideoEffectsProcessor>()

    fun bind(stream: LocalVideoStream) {
        boundStream = stream
        apply(stream, committedEffect)
    }

    fun unbind(stream: LocalVideoStream) {
        if (boundStream === stream) {
            boundStream = null
        }
        detach(stream)
    }

    fun unbindCurrent() {
        boundStream?.let(::unbind)
    }

    fun startPreview() {
        if (!isSupported) {
            return
        }
        beginSession()
        if (previewVideoStream != null) {
            return
        }
        val stream = LocalVideoStream(CameraVideoSource)
        previewVideoStream = stream
        _previewStream.value = stream
        apply(stream, draftEffect)
    }

    fun selectTab(tab: VideoEffectTab) {
        if (!isSupported || !sessionActive) {
            return
        }
        _selectedTab.value = tab
        draftEffect = when (tab) {
            VideoEffectTab.Off -> VideoBackgroundEffect.None
            VideoEffectTab.Blur -> draftBlurLevel.toEffect()
            VideoEffectTab.Replacement -> replacementEffect(draftReplacement) ?: return
        }
        previewVideoStream?.let { stream -> apply(stream, draftEffect) }
    }

    fun selectBlur(level: BlurLevel) {
        if (!isSupported || !sessionActive) {
            return
        }
        draftBlurLevel = level
        _selectedBlurLevel.value = level
        if (_selectedTab.value == VideoEffectTab.Blur) {
            draftEffect = level.toEffect()
            previewVideoStream?.let { stream -> apply(stream, draftEffect) }
        }
    }

    fun selectReplacementAsset(assetPath: String) {
        if (!isSupported || !sessionActive) {
            return
        }
        val bitmap = loadAssetBitmap(assetPath) ?: return
        draftReplacement = ReplacementSource.Asset(assetPath, bitmap)
        _selectedReplacement.value = ReplacementChoice.Preset(assetPath)
        selectTab(VideoEffectTab.Replacement)
    }

    fun selectCustomReplacement(bitmap: Bitmap) {
        if (!isSupported || !sessionActive) {
            return
        }
        draftReplacement = ReplacementSource.Custom(bitmap)
        _selectedReplacement.value = ReplacementChoice.Custom(bitmap)
        selectTab(VideoEffectTab.Replacement)
    }

    fun commit() {
        if (!isSupported) {
            return
        }
        if (sessionActive) {
            committedBlurLevel = draftBlurLevel
            committedReplacement = draftReplacement
            committedEffect = draftEffect
        }
        closeSession(republishCamera = true)
    }

    fun discard() {
        if (!sessionActive && previewVideoStream == null) {
            return
        }
        draftEffect = committedEffect
        draftBlurLevel = committedBlurLevel
        draftReplacement = committedReplacement
        publishDraft()
        closeSession(republishCamera = false)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    fun decode(uri: Uri): Bitmap? {
        return try {
            val source = ImageDecoder.createSource(appContext.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } catch (_: IOException) {
            null
        }
    }

    fun reset() {
        committedBlurLevel = BlurLevel.Low
        draftBlurLevel = BlurLevel.Low
        committedReplacement = ReplacementSource.Asset(VideoEffectsPresetAssets.DEFAULT)
        draftReplacement = committedReplacement
        committedEffect = VideoBackgroundEffect.None
        draftEffect = VideoBackgroundEffect.None
        sessionActive = false
        val preview = previewVideoStream
        previewVideoStream = null
        _previewStream.value = null
        preview?.let(::detach)
        boundStream?.let(::detach)
        publishDraft()
    }

    private fun beginSession() {
        if (!isSupported || sessionActive) {
            return
        }
        sessionActive = true
        draftEffect = committedEffect
        draftBlurLevel = committedBlurLevel
        draftReplacement = committedReplacement
        publishDraft()
    }

    private fun publishDraft() {
        _selectedBlurLevel.value = draftBlurLevel
        _selectedTab.value = when (draftEffect) {
            VideoBackgroundEffect.None -> VideoEffectTab.Off
            is VideoBackgroundEffect.Blur -> VideoEffectTab.Blur
            is VideoBackgroundEffect.Replacement -> VideoEffectTab.Replacement
        }
        _selectedReplacement.value = draftReplacement.toChoice()
    }

    private fun closeSession(republishCamera: Boolean) {
        sessionActive = false
        val preview = previewVideoStream
        previewVideoStream = null
        _previewStream.value = null
        preview?.let(::detach)
        if (republishCamera) {
            boundStream?.let { stream -> apply(stream, committedEffect) }
        }
    }

    private fun apply(stream: LocalVideoStream, backgroundEffect: VideoBackgroundEffect) {
        if (!isSupported || stream.videoSource is ScreenCaptureVideoSource) {
            return
        }
        when (backgroundEffect) {
            VideoBackgroundEffect.None -> detach(stream)
            is VideoBackgroundEffect.Blur -> attach(stream, Background.Blur(backgroundEffect.strength))
            is VideoBackgroundEffect.Replacement -> attach(
                stream,
                Background.Replacement(BackgroundSource.Image(backgroundEffect.bitmap)),
            )
        }
    }

    private fun attach(stream: LocalVideoStream, background: Background) {
        val current = attached[stream]
        val processor = if (current != null && stream.processor === current) {
            current
        } else {
            VideoEffectsProcessor(appContext).also { created ->
                attached[stream] = created
                stream.processor = created
            }
        }
        processor.background = background
    }

    private fun detach(stream: LocalVideoStream) {
        attached.remove(stream)
        if (isSupported) {
            stream.processor = null
        }
    }

    private fun replacementEffect(source: ReplacementSource): VideoBackgroundEffect.Replacement? {
        val bitmap = source.bitmap ?: when (source) {
            is ReplacementSource.Asset -> loadAssetBitmap(source.path)?.also { decoded ->
                draftReplacement = source.copy(bitmap = decoded)
            }
            is ReplacementSource.Custom -> source.bitmap
        } ?: return null
        return VideoBackgroundEffect.Replacement(bitmap)
    }

    private fun loadAssetBitmap(assetPath: String): Bitmap? {
        return try {
            appContext.assets.open(assetPath).use(BitmapFactory::decodeStream)
        } catch (_: IOException) {
            null
        }
    }

    private fun BlurLevel.toEffect(): VideoBackgroundEffect.Blur {
        val strength = when (this) {
            BlurLevel.Low -> Background.Blur.LIGHT_STRENGTH
            BlurLevel.Medium -> Background.Blur.MEDIUM_STRENGTH
            BlurLevel.High -> Background.Blur.HEAVY_STRENGTH
        }
        return VideoBackgroundEffect.Blur(strength)
    }

    private fun ReplacementSource.toChoice(): ReplacementChoice {
        return when (this) {
            is ReplacementSource.Asset -> ReplacementChoice.Preset(path)
            is ReplacementSource.Custom -> ReplacementChoice.Custom(bitmap)
        }
    }

    private sealed interface ReplacementSource {
        val bitmap: Bitmap?

        data class Asset(
            val path: String,
            override val bitmap: Bitmap? = null,
        ) : ReplacementSource

        data class Custom(
            override val bitmap: Bitmap,
        ) : ReplacementSource
    }

    private sealed interface VideoBackgroundEffect {
        data object None : VideoBackgroundEffect

        data class Blur(val strength: Float) : VideoBackgroundEffect

        data class Replacement(val bitmap: Bitmap) : VideoBackgroundEffect
    }
}
