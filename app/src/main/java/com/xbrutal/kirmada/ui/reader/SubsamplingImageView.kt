package com.xbrutal.kirmada.ui.reader

import android.graphics.PointF
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.ImageLoader
import coil.request.ImageRequest
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView

@Composable
fun SubsamplingImageView(
    modifier: Modifier = Modifier,
    imageUrl: String?,
    pageNumber: Int? = null,
    sharedScale: Float = 1.0f,
    onScaleChange: (Float) -> Unit = {},
    onTap: () -> Unit = {}
) {
    val context = LocalContext.current
    var isLoading by remember(imageUrl) { mutableStateOf(true) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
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
                    if (view.sWidth == 0 || view.tag != imageUrl) {
                        view.tag = imageUrl
                        view.recycle()
                        isLoading = true

                        val request = ImageRequest.Builder(context)
                            .data(imageUrl)
                            .allowHardware(false) // SSIV requires software bitmaps for tiling
                            .target(
                                onSuccess = { result ->
                                    isLoading = false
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
                                },
                                onError = {
                                    isLoading = false
                                }
                            )
                            .build()

                        ImageLoader(context).enqueue(request)
                    }
                }
            }
        )

        if (isLoading) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp
                )
                if (pageNumber != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Loading Page $pageNumber...",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    DisposableEffect(imageUrl) {
        onDispose {
            // Cleanup handled by SSIV.recycle() on next update or GC
        }
    }
}
