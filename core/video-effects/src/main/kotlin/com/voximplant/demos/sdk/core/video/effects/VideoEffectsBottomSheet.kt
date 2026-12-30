/*
 * Copyright (c) 2011 - 2026, Voximplant, Inc. All rights reserved.
 */

package com.voximplant.demos.sdk.core.video.effects

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voximplant.android.sdk.calls.LocalVideoStream
import com.voximplant.android.sdk.calls.RenderScaleType
import com.voximplant.android.sdk.renderer.compose.VideoRenderer
import com.voximplant.demos.sdk.core.video.effects.model.BlurLevel
import com.voximplant.demos.sdk.core.video.effects.model.ReplacementChoice
import com.voximplant.demos.sdk.core.video.effects.model.VideoEffectTab
import com.voximplant.demos.sdk.core.video.effects.model.VideoEffectsPresetAssets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoEffectsBottomSheet(
    onDismiss: () -> Unit,
    viewModel: VideoEffectsViewModel = hiltViewModel(),
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedBlurLevel by viewModel.selectedBlurLevel.collectAsStateWithLifecycle()
    val selectedReplacement by viewModel.selectedReplacement.collectAsStateWithLifecycle()
    val previewStream by viewModel.previewStream.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.startPreview()
    }
    DisposableEffect(Unit) {
        onDispose {
            viewModel.discard()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            viewModel.discard()
            onDismiss()
        },
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = false,
            shouldDismissOnClickOutside = false,
        ),
    ) {
        VideoEffectsSheetContent(
            selectedTab = selectedTab,
            selectedBlurLevel = selectedBlurLevel,
            selectedReplacement = selectedReplacement,
            previewStream = previewStream,
            onTabSelected = viewModel::selectTab,
            onBlurSelected = viewModel::selectBlur,
            onReplacementAssetSelected = viewModel::selectReplacementAsset,
            onCustomImageSelected = viewModel::selectCustomReplacement,
            onApply = {
                viewModel.apply()
                onDismiss()
            },
            onCancel = {
                viewModel.discard()
                onDismiss()
            },
        )
    }
}

@Composable
private fun VideoEffectsSheetContent(
    selectedTab: VideoEffectTab,
    selectedBlurLevel: BlurLevel,
    selectedReplacement: ReplacementChoice,
    previewStream: LocalVideoStream?,
    onTabSelected: (VideoEffectTab) -> Unit,
    onBlurSelected: (BlurLevel) -> Unit,
    onReplacementAssetSelected: (String) -> Unit,
    onCustomImageSelected: (Uri) -> Unit,
    onApply: () -> Unit,
    onCancel: () -> Unit,
) {
    val choosePhoto = rememberChoosePhotoClick(onCustomImageSelected)
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        Text(
            text = stringResource(R.string.video_effects),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.DarkGray),
            contentAlignment = Alignment.Center,
        ) {
            if (previewStream != null) {
                VideoRenderer(
                    modifier = Modifier.wrapContentSize(),
                    videoStream = previewStream,
                    renderScaleType = RenderScaleType.Fit,
                )
            }
        }
        PrimaryTabRow(
            selectedTabIndex = selectedTab.ordinal,
            modifier = Modifier.padding(top = 8.dp),
        ) {
            VideoEffectTab.entries.forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = { onTabSelected(tab) },
                    text = { Text(text = stringResource(tab.label)) },
                )
            }
        }
        when (selectedTab) {
            VideoEffectTab.Off -> Unit
            VideoEffectTab.Blur -> {
                BlurLevel.entries.forEach { level ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable { onBlurSelected(level) }
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = stringResource(level.label))
                        RadioButton(
                            selected = selectedBlurLevel == level,
                            onClick = { onBlurSelected(level) },
                        )
                    }
                }
            }
            VideoEffectTab.Replacement -> {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .height(72.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                ) {
                    val customBitmap = (selectedReplacement as? ReplacementChoice.Custom)?.bitmap
                    if (customBitmap != null) {
                        item {
                            ReplacementThumbnail(
                                bitmap = customBitmap,
                                selected = true,
                                onClick = {},
                            )
                        }
                    }
                    items(VideoEffectsPresetAssets.paths) { assetPath ->
                        val selected = selectedReplacement is ReplacementChoice.Preset &&
                            selectedReplacement.assetPath == assetPath
                        AssetThumbnail(
                            assetPath = assetPath,
                            selected = selected,
                            onClick = { onReplacementAssetSelected(assetPath) },
                        )
                    }
                }
                OutlinedButton(
                    onClick = choosePhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                ) {
                    Text(text = stringResource(R.string.video_effects_choose_photo))
                }
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onApply,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.video_effects_apply))
            }
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.video_effects_cancel))
            }
        }
    }
}

private val VideoEffectTab.label: Int
    get() = when (this) {
        VideoEffectTab.Off -> R.string.video_effects_off
        VideoEffectTab.Blur -> R.string.video_effects_blur
        VideoEffectTab.Replacement -> R.string.video_effects_background
    }

private val BlurLevel.label: Int
    get() = when (this) {
        BlurLevel.Low -> R.string.video_effects_blur_low
        BlurLevel.Medium -> R.string.video_effects_blur_medium
        BlurLevel.High -> R.string.video_effects_blur_high
    }

@Composable
private fun rememberChoosePhotoClick(onCustomImageSelected: (Uri) -> Unit): () -> Unit {
    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onCustomImageSelected(uri)
        }
    }
    return remember(pickImageLauncher, onCustomImageSelected) {
        {
            pickImageLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
    }
}

@Composable
private fun AssetThumbnail(
    assetPath: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val thumbnail = remember(assetPath) { decodeAssetThumbnail(context, assetPath) }
    ReplacementThumbnail(
        bitmap = thumbnail,
        selected = selected,
        onClick = onClick,
    )
}

@Composable
private fun ReplacementThumbnail(
    bitmap: Bitmap?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .size(width = 96.dp, height = 64.dp)
            .clip(shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = shape,
            )
            .clickable(onClick = onClick),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

private fun decodeAssetThumbnail(context: Context, assetPath: String): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = thumbnailSampleSize(bounds.outWidth, bounds.outHeight, maxSize = 192)
        }
        context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, options) }
    } catch (_: java.io.IOException) {
        null
    }
}

private fun thumbnailSampleSize(width: Int, height: Int, maxSize: Int): Int {
    var sampleSize = 1
    val halfWidth = width / 2
    val halfHeight = height / 2
    while (halfWidth / sampleSize >= maxSize && halfHeight / sampleSize >= maxSize) {
        sampleSize *= 2
    }
    return sampleSize
}
