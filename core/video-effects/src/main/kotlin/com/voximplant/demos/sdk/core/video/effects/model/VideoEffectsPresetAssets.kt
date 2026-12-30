/*
 * Copyright (c) 2011 - 2026, Voximplant, Inc. All rights reserved.
 */

package com.voximplant.demos.sdk.core.video.effects.model

object VideoEffectsPresetAssets {
    private const val DIRECTORY = "video_effects"

    var paths: List<String> = listOf(
        "vox-bg.jpg",
        "vox-bg-1.jpg",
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

    var DEFAULT: String = "$DIRECTORY/${paths[1]}"
}
