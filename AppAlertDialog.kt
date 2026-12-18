package com.app.meatzy.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.app.meatzy.components.R
import com.app.meatzy.components.theme.AppFontSize
import com.app.meatzy.components.theme.CupertinoActionBlue
import com.app.meatzy.components.theme.CupertinoDestructiveRed
import com.app.meatzy.components.theme.CupertinoDialogMessage
import com.app.meatzy.components.theme.CupertinoDialogPillGray
import com.app.meatzy.components.theme.MeatzyTheme
import com.app.meatzy.components.theme.OnboardingHeadlineDark
import ir.kaaveh.sdpcompose.sdp
import ir.kaaveh.sdpcompose.ssp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private const val DIALOG_DIM_AMOUNT = 0.22f
private val GlassTop = Color.White.copy(alpha = .82f)
private val GlassBottom = Color.White.copy(alpha = .64f)
private const val BACKDROP_CAPTURE_SCALE = 0.35f
private const val LEGACY_STACK_BLUR_RADIUS = 14
private const val IME_SETTLE_RECAPTURE_DELAY_MS = 160L
private const val IME_DISMISS_TIMEOUT_MS = 1200L
private const val FALLBACK_GLASS_TOP_MIN_ALPHA = 0.94f
private const val FALLBACK_GLASS_BOTTOM_MIN_ALPHA = 0.90f


@Composable
fun AppAlertDialog(
    title: String,
    message: String? = null,
    confirmText: String = stringResource(id = R.string.common_ok),
    onConfirmClick: () -> Unit,
    onDismissRequest: () -> Unit = onConfirmClick,
    dismissText: String? = null,
    onDismissClick: (() -> Unit)? = null,
    isDestructive: Boolean = false,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    waitForKeyboardDismissal: Boolean = true,
    dialogWidth: Dp = 286.sdp,
    cornerRadius: Dp = 28.sdp,
    glassTopColor: Color = GlassTop,
    glassBottomColor: Color = GlassBottom,
    rimColor: Color = Color.LightGray,
    pillContainerColor: Color = CupertinoDialogPillGray,
    confirmTextColor: Color = if (isDestructive) CupertinoDestructiveRed else CupertinoActionBlue,
    dismissTextColor: Color = OnboardingHeadlineDark,
) {
    val hostView = LocalView.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val imeInsets = WindowInsets.ime
    val composeImeBottom by rememberUpdatedState(imeInsets.getBottom(density))

    val isImeOpen: () -> Boolean = {
        val rootInsets = ViewCompat.getRootWindowInsets(hostView)
        val rootImeVisible = rootInsets?.isVisible(WindowInsetsCompat.Type.ime()) == true
        val rootImeBottom = rootInsets?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
        (composeImeBottom > 0) || (rootImeBottom > 0) || rootImeVisible
    }

    var isReadyToShow by remember(waitForKeyboardDismissal) {
        mutableStateOf(!waitForKeyboardDismissal || !isImeOpen())
    }

    LaunchedEffect(waitForKeyboardDismissal) {
        if (!waitForKeyboardDismissal || isReadyToShow) return@LaunchedEffect

        focusManager.clearFocus()
        keyboardController?.hide()

        withTimeoutOrNull(IME_DISMISS_TIMEOUT_MS.milliseconds) {
            while (isImeOpen()) {
                withFrameNanos { }
            }
        }

        // Wait two frames after IME disappears so underlying layout (imePadding / scroll) settles cleanly.
        withFrameNanos { }
        withFrameNanos { }

        isReadyToShow = true
    }

    if (!isReadyToShow) return

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = true,
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside,
        ),
    ) {
        ConfigureDialogWindow()

        val dialogView = LocalView.current
        val activity = LocalContext.current.findActivity()
        var cardWindowBounds by remember { mutableStateOf<Rect?>(null) }
        var blurredBackdrop by remember { mutableStateOf<ImageBitmap?>(null) }

        LaunchedEffect(activity, cardWindowBounds) {
            val bounds = cardWindowBounds ?: return@LaunchedEffect
            val hostActivity = activity ?: return@LaunchedEffect

            captureAndPrepareBackdrop(
                activity = hostActivity,
                cropRect = bounds,
            )?.let { blurredBackdrop = it }

            // Re-capture once after any keyboard/layout transition settles behind the dialog.
            delay(IME_SETTLE_RECAPTURE_DELAY_MS.milliseconds)
            captureAndPrepareBackdrop(
                activity = hostActivity,
                cropRect = bounds,
            )?.let { blurredBackdrop = it }
        }

        AppAlertDialogCard(
            title = title,
            message = message,
            confirmText = confirmText,
            onConfirmClick = onConfirmClick,
            dismissText = dismissText,
            onDismissClick = onDismissClick ?: onDismissRequest,
            dialogWidth = dialogWidth,
            cornerRadius = cornerRadius,
            glassTopColor = glassTopColor,
            glassBottomColor = glassBottomColor,
            rimColor = rimColor,
            pillContainerColor = pillContainerColor,
            confirmTextColor = confirmTextColor,
            dismissTextColor = dismissTextColor,
            backdropBitmap = blurredBackdrop,
        ) { posX, posY, width, height ->
            val hostActivity = activity ?: return@AppAlertDialogCard
            val dialogLoc = IntArray(2).also { dialogView.getLocationOnScreen(it) }
            val decorView = hostActivity.window.decorView
            val decorLoc = IntArray(2).also { decorView.getLocationOnScreen(it) }

            val left = ((dialogLoc[0] + posX) - decorLoc[0]).roundToInt().coerceIn(0, decorView.width)
            val top = ((dialogLoc[1] + posY) - decorLoc[1]).roundToInt().coerceIn(0, decorView.height)
            val right = (left + width).coerceIn(left, decorView.width)
            val bottom = (top + height).coerceIn(top, decorView.height)

            if ((right > left) && (bottom > top)) {
                val updatedRect = Rect(left, top, right, bottom)
                if (updatedRect != cardWindowBounds) {
                    cardWindowBounds = updatedRect
                }
            }
        }
    }
}

@Composable
private fun ConfigureDialogWindow() {
    val view = LocalView.current
    val dialogWindow = (view.parent as? DialogWindowProvider)?.window

    SideEffect {
        if (dialogWindow != null) {
            dialogWindow.setLayout(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
            )
            dialogWindow.setDimAmount(DIALOG_DIM_AMOUNT)
            dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            dialogWindow.setBackgroundDrawable(AndroidColor.TRANSPARENT.toDrawable())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dialogWindow.setBackgroundBlurRadius(0)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private suspend fun captureAndPrepareBackdrop(
    activity: Activity,
    cropRect: Rect,
): ImageBitmap? {
    val window = activity.window ?: return null
    val decorView = window.decorView
    if (!decorView.isAttachedToWindow || (cropRect.width() <= 0) || (cropRect.height() <= 0)) {
        return null
    }

    val targetWidth = (cropRect.width() * BACKDROP_CAPTURE_SCALE).roundToInt().coerceAtLeast(1)
    val targetHeight = (cropRect.height() * BACKDROP_CAPTURE_SCALE).roundToInt().coerceAtLeast(1)

    val capturedBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        captureWithPixelCopy(
            window = window,
            srcRect = cropRect,
            targetWidth = targetWidth,
            targetHeight = targetHeight,
        )
    } else {
        captureWithViewDraw(
            decorView = decorView,
            srcRect = cropRect,
            targetWidth = targetWidth,
            targetHeight = targetHeight,
        )
    } ?: return null

    return withContext(Dispatchers.Default) {
        val processedBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            capturedBitmap
        } else {
            boxBlurBitmap(capturedBitmap)
        }
        processedBitmap.asImageBitmap()
    }
}

private suspend fun captureWithPixelCopy(
    window: Window,
    srcRect: Rect,
    targetWidth: Int,
    targetHeight: Int,
): Bitmap? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
    val bitmap = createBitmap(targetWidth, targetHeight)
    return suspendCancellableCoroutine { continuation ->
        try {
            PixelCopy.request(
                window,
                srcRect,
                bitmap,
                { copyResult ->
                    if (!continuation.isActive) return@request
                    if (copyResult == PixelCopy.SUCCESS) {
                        continuation.resume(bitmap)
                    } else {
                        bitmap.recycle()
                        continuation.resume(null)
                    }
                },
                Handler(Looper.getMainLooper()),
            )
        } catch (_: IllegalArgumentException) {
            bitmap.recycle()
            if (continuation.isActive) {
                continuation.resume(null)
            }
        }
    }
}

private fun captureWithViewDraw(
    decorView: View,
    srcRect: Rect,
    targetWidth: Int,
    targetHeight: Int,
): Bitmap? {
    return try {
        val bitmap = createBitmap(targetWidth, targetHeight)
        val canvas = android.graphics.Canvas(bitmap)
        val scaleX = targetWidth.toFloat() / srcRect.width().toFloat()
        val scaleY = targetHeight.toFloat() / srcRect.height().toFloat()
        canvas.scale(scaleX, scaleY)
        canvas.translate(-srcRect.left.toFloat(), -srcRect.top.toFloat())
        decorView.draw(canvas)
        bitmap
    } catch (_: Throwable) {
        null
    }
}

private fun boxBlurBitmap(source: Bitmap): Bitmap {
    val radius = LEGACY_STACK_BLUR_RADIUS
    val width = source.width
    val height = source.height
    if ((width <= 1) || (height <= 1)) return source

    val pixels = IntArray(width * height)
    source.getPixels(pixels, 0, width, 0, 0, width, height)
    val temp = IntArray(width * height)

    repeat(2) {
        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                var aSum = 0
                var rSum = 0
                var gSum = 0
                var bSum = 0
                var count = 0
                val minX = (x - radius).coerceAtLeast(0)
                val maxX = (x + radius).coerceAtMost(width - 1)
                for (nx in minX..maxX) {
                    val color = pixels[rowOffset + nx]
                    aSum += (color ushr 24) and 0xFF
                    rSum += (color ushr 16) and 0xFF
                    gSum += (color ushr 8) and 0xFF
                    bSum += color and 0xFF
                    count++
                }
                temp[rowOffset + x] =
                    ((aSum / count) shl 24) or
                    ((rSum / count) shl 16) or
                    ((gSum / count) shl 8) or
                    (bSum / count)
            }
        }
        for (x in 0 until width) {
            for (y in 0 until height) {
                var aSum = 0
                var rSum = 0
                var gSum = 0
                var bSum = 0
                var count = 0
                val minY = (y - radius).coerceAtLeast(0)
                val maxY = (y + radius).coerceAtMost(height - 1)
                for (ny in minY..maxY) {
                    val color = temp[(ny * width) + x]
                    aSum += (color ushr 24) and 0xFF
                    rSum += (color ushr 16) and 0xFF
                    gSum += (color ushr 8) and 0xFF
                    bSum += color and 0xFF
                    count++
                }
                pixels[y * width + x] =
                    ((aSum / count) shl 24) or
                    ((rSum / count) shl 16) or
                    ((gSum / count) shl 8) or
                    (bSum / count)
            }
        }
    }

    val output = createBitmap(width, height)
    output.setPixels(pixels, 0, width, 0, 0, width, height)
    return output
}

@Composable
private fun AppAlertDialogCard(
    title: String,
    message: String?,
    confirmText: String,
    onConfirmClick: () -> Unit,
    dismissText: String?,
    onDismissClick: () -> Unit,
    dialogWidth: Dp,
    cornerRadius: Dp,
    glassTopColor: Color,
    glassBottomColor: Color,
    rimColor: Color,
    pillContainerColor: Color,
    confirmTextColor: Color,
    dismissTextColor: Color,
    backdropBitmap: ImageBitmap? = null,
    onCardPositioned: ((posX: Float, posY: Float, width: Int, height: Int) -> Unit)? = null,
) {
    val dialogShape = RoundedCornerShape(cornerRadius)
    val glassBrush = if (backdropBitmap == null) {
        Brush.verticalGradient(
            listOf(
                glassTopColor.copy(alpha = maxOf(glassTopColor.alpha, FALLBACK_GLASS_TOP_MIN_ALPHA)),
                glassBottomColor.copy(alpha = maxOf(glassBottomColor.alpha, FALLBACK_GLASS_BOTTOM_MIN_ALPHA)),
            )
        )
    } else {
        Brush.verticalGradient(
            0f to glassTopColor,
            .18f to glassTopColor.copy(alpha = .46f),
            .65f to glassBottomColor.copy(alpha = .34f),
            1f to glassBottomColor,
        )
    }
    val boundedDialogWidth = dialogWidth.coerceAtMost(336.dp)

    Box(
        modifier = Modifier
            .width(boundedDialogWidth)
            .onGloballyPositioned { coordinates ->
                val pos = coordinates.positionInRoot()
                onCardPositioned?.invoke(
                    pos.x,
                    pos.y,
                    coordinates.size.width,
                    coordinates.size.height,
                )
            }
            .shadow(
                elevation = 16.sdp,
                shape = dialogShape,
                clip = true,
                ambientColor = Color.Black.copy(alpha = .16f),
                spotColor = Color.Black.copy(alpha = .28f),
            ),
    ) {
        backdropBitmap?.let { bitmap ->
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .matchParentSize()
                    .blur(14.sdp)
                    .graphicsLayer {
                        scaleX = 1.12f
                        scaleY = 1.45f
                    },
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(brush = glassBrush)
                .border(width = 0.1.dp, color = rimColor, shape = dialogShape),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.sdp, vertical = 20.sdp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = title,
                color = OnboardingHeadlineDark,
                fontSize = AppFontSize.titleMedium,
                fontWeight = FontWeight.Bold,
                lineHeight = 22.ssp,
                textAlign = TextAlign.Start,
            )

            if (!message.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.sdp))
                Text(
                    text = message,
                    color = CupertinoDialogMessage,
                    fontSize = AppFontSize.bodyLarge,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 20.ssp,
                    textAlign = TextAlign.Start,
                )
            }

            Spacer(modifier = Modifier.height(20.sdp))

            if (dismissText.isNullOrBlank()) {
                AppAlertDialogPillButton(
                    text = confirmText,
                    containerColor = pillContainerColor,
                    textColor = confirmTextColor,
                    fontWeight = FontWeight.SemiBold,
                    onClick = onConfirmClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.sdp),
                ) {
                    AppAlertDialogPillButton(
                        text = dismissText,
                        containerColor = pillContainerColor,
                        textColor = dismissTextColor,
                        fontWeight = FontWeight.SemiBold,
                        onClick = onDismissClick,
                        modifier = Modifier.weight(1f),
                    )

                    AppAlertDialogPillButton(
                        text = confirmText,
                        containerColor = pillContainerColor,
                        textColor = confirmTextColor,
                        fontWeight = FontWeight.Medium,
                        onClick = onConfirmClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppAlertDialogPillButton(
    text: String,
    containerColor: Color,
    textColor: Color,
    fontWeight: FontWeight,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillShape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(44.sdp)
            .semantics { role = Role.Button },
        shape = pillShape,
        color = containerColor,
        tonalElevation = 0.sdp,
        shadowElevation = 0.sdp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.sdp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                color = textColor,
                fontSize = AppFontSize.bodyLarge,
                fontWeight = fontWeight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(name = "Frosted Glass Single Action Alert")
@Composable
private fun AppAlertDialogSinglePreview() {
    MeatzyTheme {
        Box(modifier = Modifier.padding(16.sdp)) {
            AppAlertDialogCard(
                title = stringResource(id = R.string.auth_invalid_mobile_title),
                message = stringResource(id = R.string.auth_invalid_mobile_message),
                confirmText = stringResource(id = R.string.common_ok),
                onConfirmClick = {},
                dismissText = null,
                onDismissClick = {},
                dialogWidth = 286.sdp,
                cornerRadius = 28.sdp,
                glassTopColor = GlassTop,
                glassBottomColor = GlassBottom,
                rimColor = Color.LightGray,
                pillContainerColor = CupertinoDialogPillGray,
                confirmTextColor = CupertinoActionBlue,
                dismissTextColor = OnboardingHeadlineDark,
            )
        }
    }
}

@Preview(name = "Frosted Glass Two Action Alert")
@Composable
private fun AppAlertDialogDoublePreview() {
    MeatzyTheme {
        Box(modifier = Modifier.padding(16.sdp)) {
            AppAlertDialogCard(
                title = "Cancel Order?",
                message = "Are you sure you want to cancel #MZ821844?",
                confirmText = "Cancel Order",
                onConfirmClick = {},
                dismissText = "Keep Order",
                onDismissClick = {},
                dialogWidth = 286.sdp,
                cornerRadius = 28.sdp,
                glassTopColor = GlassTop,
                glassBottomColor = GlassBottom,
                rimColor = Color.LightGray,
                pillContainerColor = CupertinoDialogPillGray,
                confirmTextColor = CupertinoDestructiveRed,
                dismissTextColor = OnboardingHeadlineDark,
            )
        }
    }
}