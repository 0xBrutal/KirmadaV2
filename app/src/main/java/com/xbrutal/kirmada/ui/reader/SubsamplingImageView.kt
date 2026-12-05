package com.xbrutal.kirmada.ui.reader

import android.graphics.PointF
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView

@Composable
fun SubsamplingImageView(
    modifier: Modifier = Modifier,
    imageUri: Uri?,
    imageResId: Int? = null,
    sharedScale: Float = 1.0f,
    onScaleChange: (Float) -> Unit = {},
    onTap: () -> Unit = {},
) {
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

                setOnClickListener {
                    onTap()
                }
            }
        },
        update = { view ->
            when {
                imageUri != null -> {
                    view.setImage(ImageSource.uri(imageUri))
                }
                imageResId != null -> {
                    view.setImage(ImageSource.resource(imageResId))
                }
            }

            if (sharedScale > 1.0f && view.isReady) {
                view.setScaleAndCenter(sharedScale, PointF(view.sWidth / 2f, view.sHeight / 2f))
            }
        }
    )
}
