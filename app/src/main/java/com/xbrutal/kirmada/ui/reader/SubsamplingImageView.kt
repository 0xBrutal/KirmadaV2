package com.xbrutal.kirmada.ui.reader

import android.graphics.PointF
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import coil.ImageLoader
import coil.request.ImageRequest
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView

@Composable
fun SubsamplingImageView(
    modifier: Modifier = Modifier,
    imageUrl: String?,
    sharedScale: Float = 1.0f,
    onScaleChange: (Float) -> Unit = {},
    onTap: () -> Unit = {}
) {
    val context = LocalContext.current

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            SubsamplingScaleImageView(ctx).apply {
                setMinimumTileDpi(160)
                setDoubleTapZoomStyle(SubsamplingScaleImageView.ZOOM_FOCUS_CENTER)
                setOnStateChangedListener(object : SubsamplingScaleImageView.OnStateChangedListener {
                    override fun onScaleChanged(newScale: Float, origin: Int) {
                        onScaleChange(newScale)
                    }
                    override fun onCenterChanged(newCenter: PointF?, origin: Int) {}
                })
                setOnClickListener { onTap() }
            }
        },
        update = { view ->
            if (imageUrl != null) {
                // Only reload if URL changed or view was recycled
                if (view.sWidth == 0 || view.tag != imageUrl) {
                    view.tag = imageUrl
                    view.recycle()

                    val request = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .allowHardware(false) // SSIV requires software bitmaps for tiling
                        .target(
                            onSuccess = { result ->
                                val bitmap = (result as? BitmapDrawable)?.bitmap
                                if (bitmap != null && !bitmap.isRecycled) {
                                    view.setImage(ImageSource.bitmap(bitmap))
                                    if (sharedScale > 1.0f) {
                                        view.setScaleAndCenter(
                                            sharedScale,
                                            PointF(view.sWidth / 2f, view.sHeight / 2f)
                                        )
                                    }
                                }
                            }
                        )
                        .build()

                    ImageLoader(context).enqueue(request)
                }
            }
        }
    )

    DisposableEffect(imageUrl) {
        onDispose {
            // Cleanup handled by SSIV.recycle() on next update or GC
        }
    }
}