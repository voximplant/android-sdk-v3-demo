/*
 * Copyright (c) 2011 - 2026, Voximplant, Inc. All rights reserved.
 */

package com.voximplant.demos.sdk.core.video.effects.model

import android.graphics.Bitmap

enum class VideoEffectTab {
    Off,
    Blur,
    Replacement,
}

enum class BlurLevel {
    Low,
    Medium,
    High,
}

sealed interface ReplacementChoice {
    data class Preset(val assetPath: String) : ReplacementChoice

    data class Custom(val bitmap: Bitmap) : ReplacementChoice
}

object VideoEffectsPresetAssets {
    private const val DIRECTORY = "video_effects"
    private const val DEFAULT_FILE = "vox-bg-1.jpg"

    val paths: List<String> = listOf(
        "vox-bg.jpg",
        DEFAULT_FILE,
        "vox-bg-2.jpg",
        "vox-bg-3.jpg",
        "vox-bg-4.jpg",
        "vox-bg-5.jpg",
        "vox-bg-6.jpg",
        "vox-bg-7.jpg",
        "vox-bg-8.jpg",
        "vox-bg-9.jpg",
        "vox-bg-10.jpg",
        "vox-bg-11.jpg",
    ).map { "$DIRECTORY/$it" }

    const val DEFAULT: String = "$DIRECTORY/$DEFAULT_FILE"
}
