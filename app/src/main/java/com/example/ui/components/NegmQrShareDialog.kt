package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NewsArticle
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmNavy
import com.example.ui.theme.NegmWhite
import com.example.util.NegmQrGenerator
import com.example.util.ShareHelper

/**
 * Offline QR Code popup modal for instant mobile sharing of any news article directly from the feed.
 * Uses pure-Kotlin ISO/IEC 18004 generation with zero external tracking requests.
 */
@Composable
fun NegmQrShareDialog(
    article: NewsArticle,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onShareLink: (NewsArticle) -> Unit
) {
    val context = LocalContext.current
    val articleUrl = remember(article.id) { article.permanentLink() }
    val qrBitmap = remember(articleUrl) {
        NegmQrGenerator.generateBitmap(content = articleUrl, targetSizePx = 520)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCode2,
                        contentDescription = null,
                        tint = NegmCrimson
                    )
                    Text(
                        text = if (isEnglish) "Instant QR Share" else "مشاركة فورية برمز QR",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("qr_share_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isEnglish) "Close" else "إغلاق"
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, NegmNavy.copy(alpha = 0.2f)),
                    modifier = Modifier.testTag("qr_share_image_box")
                ) {
                    Box(modifier = Modifier.padding(12.dp)) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = if (isEnglish) "QR Code for article" else "رمز QR للخبر",
                            modifier = Modifier
                                .size(210.dp)
                                .background(Color.White)
                        )
                    }
                }
                Surface(
                    color = NegmNavy.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = articleUrl,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onShareLink(article) },
                colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                modifier = Modifier.testTag("qr_share_send_btn")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(16.dp))
                Text(
                    text = if (isEnglish) " Share" else " مشاركة",
                    color = NegmWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { ShareHelper.copyArticleLink(context, article) },
                modifier = Modifier.testTag("qr_share_copy_btn")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(if (isEnglish) " Copy Link" else " نسخ الرابط")
            }
        },
        modifier = Modifier.testTag("qr_share_dialog")
    )
}
