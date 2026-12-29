/*
 * Copyright (c) 2011 - 2026, Voximplant, Inc. All rights reserved.
 */

package com.voximplant.demos.sdk.core.video.effects.model

import android.graphics.Bitmap

sealed interface ReplacementChoice {
    data class Preset(val assetPath: String) : ReplacementChoice

    data class Custom(val bitmap: Bitmap) : ReplacementChoice
}