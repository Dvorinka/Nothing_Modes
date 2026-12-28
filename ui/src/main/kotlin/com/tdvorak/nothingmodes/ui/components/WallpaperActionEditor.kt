package com.tdvorak.nothingmodes.ui.components

import androidx.compose.ui.platform.LocalResources
import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.res.stringResource
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tdvorak.nothingmodes.capabilities.controllers.WallpaperRestoreStore
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.WallpaperEndMode
import com.tdvorak.nothingmodes.engine.model.effectiveEndMode
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingPrimaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingSecondaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.util.WallpaperCropMath
import com.tdvorak.nothingmodes.ui.util.WallpaperCropOffset
import com.tdvorak.nothingmodes.ui.util.WallpaperCropRect
import com.tdvorak.nothingmodes.ui.util.decodeSampledBitmap
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val WALLPAPER_DECODE_MAX_DIM = 3000
private const val WALLPAPER_EXPORT_LONG_EDGE = 2400

/**
 * Editor for [Action.SetWallpaper]. Picked images are cropped interactively and
 * copied into app storage, so applying the automation later needs no picker,
 * gallery permission prompt, or system wallpaper activity.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WallpaperActionEditor(
    action: Action.SetWallpaper,
    onActionChange: (Action.SetWallpaper) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var thumbnail by remember { mutableStateOf<Bitmap?>(null) }
    var cropSource by remember { mutableStateOf<Uri?>(null) }
    var fallbackThumbnail by remember { mutableStateOf<Bitmap?>(null) }
    var fallbackCropSource by remember { mutableStateOf<Uri?>(null) }
    var liveReadable by remember { mutableStateOf<Boolean?>(null) }
    val endMode = action.effectiveEndMode

    val imagePicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent(),
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            // Persist the grant so the crop editor can read the original image
            // even if the user leaves and reopens this action before saving.
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            cropSource = uri
        }

    val fallbackPicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent(),
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            fallbackCropSource = uri
        }

    LaunchedEffect(action.uri) {
        thumbnail =
            withContext(Dispatchers.IO) {
                loadWallpaperThumbnail(context, action.uri)
            }
    }
    LaunchedEffect(action.fallbackUri) {
        fallbackThumbnail =
            withContext(Dispatchers.IO) {
                loadWallpaperThumbnail(context, action.fallbackUri)
            }
    }
    val needsLiveCheck = endMode == WallpaperEndMode.PREVIOUS && action.fallbackUri.isBlank()
    LaunchedEffect(needsLiveCheck, action.which) {
        liveReadable =
            if (needsLiveCheck) {
                withContext(Dispatchers.IO) {
                    WallpaperRestoreStore.canReadLiveWallpaper(context, action.which)
                }
            } else {
                null
            }
    }
    LaunchedEffect(action.which, action.fallbackUri, endMode) {
        if (endMode != WallpaperEndMode.KEEP && action.fallbackUri.isNotBlank()) {
            WallpaperRestoreStore.saveFallback(context, action.which, action.fallbackUri)
        }
    }

    Column(modifier = modifier) {
        if (thumbnail != null) {
            Image(
                bitmap = thumbnail!!.asImageBitmap(),
                contentDescription = stringResource(StringsR.string.wp_selected_wallpaper),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(NothingShapes.input),
                contentScale = ContentScale.Crop,
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
        } else if (action.uri.isNotBlank()) {
            Text(
                text = stringResource(StringsR.string.wp_selected_prefix, Uri.parse(action.uri).lastPathSegment ?: action.uri),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
        }

        NothingPrimaryButton(
            text = stringResource(if (action.uri.isBlank()) StringsR.string.wp_pick_and_crop else StringsR.string.wp_replace_image),
            onClick = { imagePicker.launch("image/*") },
            modifier = Modifier.fillMaxWidth(),
        )
        if (action.uri.isNotBlank()) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingSecondaryButton(
                text = stringResource(StringsR.string.wp_adjust_crop),
                onClick = { cropSource = Uri.parse(action.uri) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        val managedPrefix = Uri.fromFile(File(context.filesDir, "wallpapers")).toString()
        if (action.uri.startsWith(managedPrefix)) {
            Text(
                text = stringResource(StringsR.string.wp_cropped_saved),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            NothingInput(
                value = action.uri,
                onValueChange = { onActionChange(action.copy(uri = it)) },
                label = stringResource(StringsR.string.wp_image_uri),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        WallpaperTargetSelector(
            value = action.which,
            onValueChange = { onActionChange(action.copy(which = it)) },
        )

        Spacer(modifier = Modifier.height(NothingSpacing.md))
        NothingLabel(text = stringResource(StringsR.string.wp_end_behavior))
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
        ) {
            NothingCompactPillButton(
                text = stringResource(StringsR.string.wp_end_keep),
                onClick = {
                    onActionChange(action.copy(restore = false, endMode = WallpaperEndMode.KEEP, fallbackUri = ""))
                },
                active = endMode == WallpaperEndMode.KEEP,
            )
            NothingCompactPillButton(
                text = stringResource(StringsR.string.wp_end_restore_previous),
                onClick = {
                    onActionChange(action.copy(restore = true, endMode = WallpaperEndMode.PREVIOUS))
                },
                active = endMode == WallpaperEndMode.PREVIOUS,
            )
            NothingCompactPillButton(
                text = stringResource(StringsR.string.wp_end_set_specific),
                onClick = {
                    onActionChange(action.copy(restore = true, endMode = WallpaperEndMode.SPECIFIC))
                },
                active = endMode == WallpaperEndMode.SPECIFIC,
            )
        }

        if (endMode != WallpaperEndMode.KEEP) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            val specific = endMode == WallpaperEndMode.SPECIFIC
            val fallbackBlank = action.fallbackUri.isBlank()
            NothingLabel(
                text =
                    stringResource(
                        if (specific) StringsR.string.wp_fallback_title_specific else StringsR.string.wp_fallback_title_fallback,
                    ),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Text(
                text =
                    stringResource(
                        if (specific) StringsR.string.wp_fallback_specific_desc else StringsR.string.wp_fallback_optional_desc,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (fallbackThumbnail != null) {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                Image(
                    bitmap = fallbackThumbnail!!.asImageBitmap(),
                    contentDescription = stringResource(StringsR.string.wp_selected_wallpaper),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(NothingShapes.input),
                    contentScale = ContentScale.Crop,
                )
            }
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            NothingSecondaryButton(
                text =
                    stringResource(
                        if (action.fallbackUri.isBlank()) StringsR.string.wp_fallback_pick else StringsR.string.wp_fallback_replace,
                    ),
                onClick = { fallbackPicker.launch("image/*") },
                modifier = Modifier.fillMaxWidth(),
            )
            if (specific && fallbackBlank) {
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                Text(
                    text = stringResource(StringsR.string.wp_fallback_required_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingColors.accent,
                )
            } else if (!specific && fallbackBlank && liveReadable == false) {
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                Text(
                    text = stringResource(StringsR.string.wp_live_unreadable_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingColors.accent,
                )
            } else if (liveReadable == true || !fallbackBlank) {
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                Text(
                    text = stringResource(StringsR.string.wp_restore_enabled_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    fallbackCropSource?.let { source ->
        WallpaperCropDialog(
            source = source,
            initialWhich = action.which,
            onDismiss = { fallbackCropSource = null },
            onCrop = { cropped, _ ->
                val mode = endMode.takeIf { it != WallpaperEndMode.KEEP } ?: WallpaperEndMode.PREVIOUS
                onActionChange(
                    action.copy(
                        restore = true,
                        endMode = mode,
                        fallbackUri = cropped.toString(),
                    ),
                )
                WallpaperRestoreStore.saveFallback(context, action.which, cropped.toString())
                fallbackCropSource = null
            },
        )
    }

    cropSource?.let { source ->
        WallpaperCropDialog(
            source = source,
            initialWhich = action.which,
            onDismiss = { cropSource = null },
            onCrop = { cropped, which ->
                onActionChange(action.copy(uri = cropped.toString(), which = which))
                cropSource = null
            },
        )
    }
}

@Composable
private fun WallpaperTargetSelector(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        NothingLabel(text = stringResource(StringsR.string.wp_apply_to))
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
            listOf("home" to stringResource(StringsR.string.wp_home), "lock" to stringResource(StringsR.string.wp_lock), "both" to stringResource(StringsR.string.wp_both)).forEach { (option, label) ->
                NothingCompactPillButton(
                    text = label,
                    onClick = { onValueChange(option) },
                    active = value == option,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun WallpaperCropDialog(
    source: Uri,
    initialWhich: String,
    onDismiss: () -> Unit,
    onCrop: (Uri, String) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var selectedWhich by remember { mutableStateOf(initialWhich) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(source) {
        bitmap =
            withContext(Dispatchers.IO) {
                runCatching { decodeWallpaperBitmap(context, source, WALLPAPER_DECODE_MAX_DIM) }.getOrNull()
            }
        loadFailed = bitmap == null
    }

    val screenAspect =
        if (configuration.screenHeightDp > 0) {
            configuration.screenWidthDp.toFloat() / configuration.screenHeightDp.toFloat()
        } else {
            0.45f
        }
    val availableHeight = (configuration.screenHeightDp - 340).coerceAtLeast(240).dp
    val maxFrameWidth = (configuration.screenWidthDp - 32).coerceAtLeast(160).dp
    val frameWidthDp = minOf(maxFrameWidth, availableHeight * screenAspect)
    val frameHeightDp = frameWidthDp / screenAspect
    val frameWidthPx = with(density) { frameWidthDp.toPx() }
    val frameHeightPx = with(density) { frameHeightDp.toPx() }

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
            ) {
                NothingTopBar(
                    title = stringResource(StringsR.string.wp_adjust_title),
                    onBack = { if (!saving) onDismiss() },
                )
                Column(modifier = Modifier.padding(horizontal = NothingSpacing.lg)) {
                    Text(
                        text = stringResource(StringsR.string.wp_pinch_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(NothingSpacing.xs))
                    Text(
                        text = stringResource(StringsR.string.wp_only_crop_saved),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = NothingSpacing.md),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        color = Color.Black,
                        shape = NothingShapes.compact,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(frameWidthDp, frameHeightDp),
                    ) {
                        when {
                            bitmap != null -> {
                                val imageBitmap = remember(bitmap) { bitmap!!.asImageBitmap() }
                                Canvas(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .background(Color.Black)
                                            .pointerInput(bitmap, frameWidthPx, frameHeightPx) {
                                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                                    val nextZoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                                    val clamped =
                                                        WallpaperCropMath.clampedOffset(
                                                            offset = WallpaperCropOffset(offset.x + pan.x, offset.y + pan.y),
                                                            imageWidth = bitmap!!.width,
                                                            imageHeight = bitmap!!.height,
                                                            frameWidth = frameWidthPx,
                                                            frameHeight = frameHeightPx,
                                                            zoom = nextZoom,
                                                        )
                                                    zoom = nextZoom
                                                    offset = Offset(clamped.x, clamped.y)
                                                }
                                            },
                                ) {
                                    val image = bitmap!!
                                    val scale =
                                        WallpaperCropMath.coverScale(
                                            imageWidth = image.width,
                                            imageHeight = image.height,
                                            frameWidth = size.width,
                                            frameHeight = size.height,
                                        ) * zoom
                                    val scaledWidth = image.width * scale
                                    val scaledHeight = image.height * scale
                                    val drawLeft = size.width / 2f + offset.x - scaledWidth / 2f
                                    val drawTop = size.height / 2f + offset.y - scaledHeight / 2f
                                    drawImage(
                                        image = imageBitmap,
                                        srcOffset = IntOffset.Zero,
                                        srcSize = IntSize(image.width, image.height),
                                        dstOffset = IntOffset(drawLeft.roundToInt(), drawTop.roundToInt()),
                                        dstSize =
                                            IntSize(
                                                scaledWidth.roundToInt().coerceAtLeast(1),
                                                scaledHeight.roundToInt().coerceAtLeast(1),
                                            ),
                                    )
                                }
                            }
                            loadFailed -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(StringsR.string.wp_could_not_load),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            else -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        }
                    }
                }

                WallpaperTargetSelector(
                    value = selectedWhich,
                    onValueChange = { selectedWhich = it },
                    modifier = Modifier.padding(horizontal = NothingSpacing.lg),
                )
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = NothingSpacing.lg, vertical = NothingSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    NothingSecondaryButton(
                        text = stringResource(StringsR.string.wp_reset),
                        onClick = {
                            zoom = 1f
                            offset = Offset.Zero
                        },
                        enabled = bitmap != null && !saving,
                        modifier = Modifier.weight(1f),
                    )
                    NothingPrimaryButton(
                        text = stringResource(if (saving) StringsR.string.wp_saving else StringsR.string.wp_use_crop),
                        onClick = {
                            val image = bitmap ?: return@NothingPrimaryButton
                            val crop =
                                WallpaperCropMath.visibleCrop(
                                    imageWidth = image.width,
                                    imageHeight = image.height,
                                    frameWidth = frameWidthPx,
                                    frameHeight = frameHeightPx,
                                    zoom = zoom,
                                    offset = WallpaperCropOffset(offset.x, offset.y),
                                ) ?: return@NothingPrimaryButton
                            saving = true
                            scope.launch {
                                val stored =
                                    withContext(Dispatchers.IO) {
                                        runCatching {
                                            saveCroppedWallpaper(context, image, crop, screenAspect)
                                        }.getOrNull()
                                    }
                                saving = false
                                if (stored != null) {
                                    onCrop(stored, selectedWhich)
                                } else {
                                    Toast.makeText(context, resources.getString(StringsR.string.wp_save_failed), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = bitmap != null && !saving,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun decodeWallpaperBitmap(
    context: Context,
    uri: Uri,
    maxDim: Int,
): Bitmap {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        // Cropping reads pixels; ImageDecoder otherwise typically returns HARDWARE.
        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE)
        val longEdge = maxOf(info.size.width, info.size.height)
        if (longEdge > maxDim) {
            val scale = maxDim.toFloat() / longEdge
            decoder.setTargetSize(
                (info.size.width * scale).toInt().coerceAtLeast(1),
                (info.size.height * scale).toInt().coerceAtLeast(1),
            )
        }
    }
}

private fun saveCroppedWallpaper(
    context: Context,
    source: Bitmap,
    crop: WallpaperCropRect,
    aspectRatio: Float,
): Uri? {
    val (outputWidth, outputHeight) = WallpaperCropMath.outputSize(aspectRatio, WALLPAPER_EXPORT_LONG_EDGE)
    val output = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
    AndroidCanvas(output).drawBitmap(
        source,
        Rect(crop.left, crop.top, crop.left + crop.width, crop.top + crop.height),
        Rect(0, 0, outputWidth, outputHeight),
        Paint(Paint.FILTER_BITMAP_FLAG),
    )
    val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
    val file = File(dir, "${UUID.randomUUID()}.jpg")
    val written = file.outputStream().use { output.compress(Bitmap.CompressFormat.JPEG, 92, it) }
    output.recycle()
    if (!written) {
        file.delete()
        return null
    }
    return Uri.fromFile(file)
}

private fun loadWallpaperThumbnail(
    context: Context,
    uriString: String,
): Bitmap? {
    if (uriString.isBlank()) return null
    val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null

    return runCatching {
        decodeSampledBitmap(context.contentResolver, uri, 1024)?.scaledToMax(512)
    }.getOrNull()
        ?: runCatching {
            decodeWallpaperBitmap(context, uri, 1024).scaledToMax(512)
        }.getOrNull()
}

private fun Bitmap.scaledToMax(maxDim: Int): Bitmap {
    if (width <= maxDim && height <= maxDim) return this
    val scale = (maxDim.toFloat() / maxOf(width, height)).coerceAtMost(1f)
    return Bitmap.createScaledBitmap(
        this,
        (width * scale).toInt(),
        (height * scale).toInt(),
        true,
    )
}
