package com.xbrutal.kirmada.ui.reader

import android.graphics.PointF
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
    var isError by remember(imageUrl) { mutableStateOf(false) }
    var reloadKey by remember(imageUrl) { mutableIntStateOf(0) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                SubsamplingScaleImageView(ctx).apply {
                    setMinimumTileDpi(160)
                    setDoubleTapZoomStyle(SubsamplingScaleImageView.ZOOM_FOCUS_CENTER)
                    setDoubleTapZoomScale(2.5f)
                    setDoubleTapZoomDpi(240)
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
                    val tagKey = "$imageUrl#$reloadKey"
                    if (view.sWidth == 0 || view.tag != tagKey) {
                        view.tag = tagKey
                        view.recycle()
                        isLoading = true
                        isError = false

                        val request = ImageRequest.Builder(context)
                            .data(imageUrl)
                            .allowHardware(false) // SSIV requires software bitmaps for tiling
                            .target(
                                onSuccess = { result ->
                                    isLoading = false
                                    isError = false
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
                                    isError = true
                                }
                            )
                            .build()

                        coil.Coil.imageLoader(context).enqueue(request)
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
        } else if (isError) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable {
                        reloadKey++
                    }
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BrokenImage,
                    contentDescription = "Failed to load page",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (pageNumber != null) "Failed to load Page $pageNumber" else "Failed to load image",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap to retry",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp
                )
            }
        }
    }

    DisposableEffect(imageUrl) {
        onDispose {
            // Cleanup handled by SSIV.recycle() on next update or GC
        }
    }
}
