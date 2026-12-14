package com.hui.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.EventQueue
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

internal sealed interface TaskReview {
    val title: String
    data class Image(override val title: String, val bitmap: ImageBitmap) : TaskReview
    data class TextSelection(override val title: String, val text: String) : TaskReview
    data class Error(override val title: String, val message: String) : TaskReview
}

@Composable
internal fun TaskReviewContent(review: TaskReview) {
    val scope = rememberCoroutineScope()
    var status by remember(review) { mutableStateOf("") }
    when (review) {
        is TaskReview.Image -> {
            Image(review.bitmap, contentDescription = "${review.title} screenshot", modifier = Modifier.fillMaxWidth().height(250.dp))
            var saving by remember(review) { mutableStateOf(false) }
            Row {
                TextButton(enabled = !saving, onClick = {
                    saving = true
                    scope.launch {
                        try {
                            val path = withContext(Dispatchers.IO) {
                                val directory = Files.createDirectories(Path.of("local-data", "screenshots")).toAbsolutePath()
                                val file = Files.createTempFile(directory, "task-", ".png")
                                try {
                                    if (!ImageIO.write(review.bitmap.toAwtImage(), "PNG", file.toFile())) {
                                        throw java.io.IOException("PNG encoder unavailable")
                                    }
                                    file
                                } catch (failure: Exception) {
                                    Files.deleteIfExists(file)
                                    throw failure
                                }
                            }
                            status = "Saved to $path"
                        } catch (failure: java.io.IOException) {
                            status = "Could not save the screenshot"
                        } finally {
                            saving = false
                        }
                    }
                }) { Text("Save PNG") }
                TextButton(onClick = {
                    val bitmap = review.bitmap.toAwtImage()
                    writeClipboard(object : Transferable {
                        override fun getTransferDataFlavors() = arrayOf(DataFlavor.imageFlavor)
                        override fun isDataFlavorSupported(flavor: DataFlavor) = flavor == DataFlavor.imageFlavor
                        override fun getTransferData(flavor: DataFlavor): Any {
                            if (!isDataFlavorSupported(flavor)) throw UnsupportedFlavorException(flavor)
                            return bitmap
                        }
                    }) { status = if (it) "Screenshot copied" else "Clipboard unavailable" }
                }) { Text("Copy image") }
            }
        }
        is TaskReview.TextSelection -> {
            SelectionContainer { Text(review.text) }
            TextButton(onClick = {
                writeClipboard(StringSelection(review.text)) {
                    status = if (it) "Text copied" else "Clipboard unavailable"
                }
            }) { Text("Copy text") }
        }
        is TaskReview.Error -> Text(review.message, color = MaterialTheme.colorScheme.error)
    }
    if (status.isNotEmpty()) SelectionContainer { Text(status, style = MaterialTheme.typography.bodySmall) }
}

private fun writeClipboard(value: Transferable, done: (Boolean) -> Unit) {
    EventQueue.invokeLater {
        done(runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(value, null) }.isSuccess)
    }
}
