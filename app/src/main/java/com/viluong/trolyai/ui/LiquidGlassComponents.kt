package com.viluong.trolyai.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.viluong.trolyai.model.BrowserTargetState
import com.viluong.trolyai.model.VioletShade

object VioletThemePalette {
    val whiteText = Color.White
    val softWhiteText = Color.White.copy(alpha = 0.85f)
    val glassBorder = Color.White.copy(alpha = 0.42f)
    val glassHighlight = Color.White.copy(alpha = 0.22f)
}

@Composable
fun LiquidGlassCard(
    shade: VioletShade,
    glass3D: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val elevation = if (glass3D) 14.dp else 4.dp
    val borderStroke = if (glass3D) {
        BorderStroke(1.5.dp, VioletThemePalette.glassBorder)
    } else {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape),
        shape = shape,
        color = shade.cardColor,
        border = borderStroke
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (glass3D) {
                        Brush.verticalGradient(
                            colors = listOf(
                                VioletThemePalette.glassHighlight,
                                Color.Transparent
                            )
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
                .padding(16.dp),
            content = content
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WhiteLiquidGlassShoppingBrowser(
    target: BrowserTargetState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val encodedQuery = Uri.encode(target.queryOrUrl)
    val searchUrl = if (target.queryOrUrl.startsWith("http")) {
        target.queryOrUrl
    } else {
        "https://shopee.vn/search?keyword=$encodedQuery"
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.White
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFFF5F3FF),
                                Color(0xFFEFF6FF)
                            )
                        )
                    )
                    .border(1.dp, Color(0xFFE2E8F0))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        tint = Color(0xFF4C1D95),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = target.title,
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(searchUrl)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(appIntent)
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = "Mở app hoặc trình duyệt ngoài",
                            tint = Color(0xFF2563EB)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Đóng",
                            tint = Color(0xFF334155)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFAFAFA))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val shopeeIntent = Intent(Intent.ACTION_VIEW, Uri.parse(searchUrl)).apply {
                            setPackage("com.shopee.vn")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(searchUrl)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        if (shopeeIntent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(shopeeIntent)
                        } else {
                            context.startActivity(fallback)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEE4D2D)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Mở App Shopee", color = Color.White, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Quay lại Trợ lý", color = Color(0xFF1E293B))
                }
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(android.graphics.Color.WHITE)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl(searchUrl)
                    }
                },
                update = { webView ->
                    if (webView.url != searchUrl) {
                        webView.loadUrl(searchUrl)
                    }
                }
            )
        }
    }
}
