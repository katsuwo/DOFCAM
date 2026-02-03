package com.soniclabo.dofcam.ui.result

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.soniclabo.dofcam.ui.SharedLabelViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    sharedViewModel: SharedLabelViewModel,
    onNavigateBack: () -> Unit,
    resultViewModel: ResultViewModel = viewModel()
) {
    val sharedData by sharedViewModel.labelData.collectAsState()
    val sharedPreprocessingInfo by sharedViewModel.preprocessingInfo.collectAsState()
    val editableData by resultViewModel.editableData.collectAsState()
    val showRawText by resultViewModel.showRawText.collectAsState()
    val showImagePreview by resultViewModel.showImagePreview.collectAsState()
    val preprocessingInfo by resultViewModel.preprocessingInfo.collectAsState()
    val isProcessing by resultViewModel.isProcessing.collectAsState()
    val context = LocalContext.current

    // State for region selection dialogs
    var showPriceRegionSelector by remember { mutableStateOf(false) }
    var showProductNameRegionSelector by remember { mutableStateOf(false) }
    var showMakerRegionSelector by remember { mutableStateOf(false) }
    var showModelNumberRegionSelector by remember { mutableStateOf(false) }

    // State for search checkboxes (which fields to include in search)
    var includeProductName by remember { mutableStateOf(true) }
    var includeMaker by remember { mutableStateOf(true) }
    var includeModelNumber by remember { mutableStateOf(true) }

    LaunchedEffect(sharedData) {
        resultViewModel.initFromLabelData(sharedData)
    }

    LaunchedEffect(sharedPreprocessingInfo) {
        resultViewModel.setPreprocessingInfo(sharedPreprocessingInfo)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("スキャン結果") },
                navigationIcon = {
                    TextButton(onClick = onNavigateBack) {
                        Text("戻る")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Label type chips
            if (editableData.storeType.displayName != "不明" ||
                editableData.labelType.displayName != "不明"
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (editableData.storeType.displayName != "不明") {
                        AssistChip(
                            onClick = {},
                            label = { Text(editableData.storeType.displayName) }
                        )
                    }
                    if (editableData.labelType.displayName != "不明") {
                        AssistChip(
                            onClick = {},
                            label = { Text(editableData.labelType.displayName) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Product Name field with manual correction button and search checkbox
            FieldWithManualCorrection(
                value = editableData.productName,
                onValueChange = { resultViewModel.updateProductName(it) },
                label = "品名",
                onManualCorrect = { showProductNameRegionSelector = true },
                enabled = preprocessingInfo.originalImageUri != null && !isProcessing,
                checked = includeProductName,
                onCheckedChange = { includeProductName = it }
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Maker field with manual correction button and search checkbox
            FieldWithManualCorrection(
                value = editableData.maker,
                onValueChange = { resultViewModel.updateMaker(it) },
                label = "メーカー",
                onManualCorrect = { showMakerRegionSelector = true },
                enabled = preprocessingInfo.originalImageUri != null && !isProcessing,
                checked = includeMaker,
                onCheckedChange = { includeMaker = it }
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Model number field with manual correction button and search checkbox
            FieldWithManualCorrection(
                value = editableData.modelNumber,
                onValueChange = { resultViewModel.updateModelNumber(it) },
                label = "型番",
                onManualCorrect = { showModelNumberRegionSelector = true },
                enabled = preprocessingInfo.originalImageUri != null && !isProcessing,
                checked = includeModelNumber,
                onCheckedChange = { includeModelNumber = it }
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Price field (no checkbox - not used in search)
            FieldWithManualCorrection(
                value = editableData.price,
                onValueChange = { resultViewModel.updatePrice(it) },
                label = "価格",
                onManualCorrect = { showPriceRegionSelector = true },
                enabled = preprocessingInfo.originalImageUri != null && !isProcessing,
                checked = null,
                onCheckedChange = null
            )

            if (isProcessing) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CircularProgressIndicator(modifier = Modifier.width(20.dp).height(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("抽出中...", style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Search buttons
            val searchQuery = buildSearchQuery(
                productName = if (includeProductName) editableData.productName else "",
                maker = if (includeMaker) editableData.maker else "",
                modelNumber = if (includeModelNumber) editableData.modelNumber else ""
            )

            Text(
                text = "外部サイトで検索",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 8.dp)
            )

            // Display the search query
            Text(
                text = if (searchQuery.isNotBlank()) "検索ワード: $searchQuery" else "検索ワード: (チェックを入れてください)",
                style = MaterialTheme.typography.bodyMedium,
                color = if (searchQuery.isNotBlank())
                    MaterialTheme.colorScheme.onSurface
                else
                    MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val url = "https://jp.mercari.com/search?keyword=${Uri.encode(searchQuery)}"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    },
                    modifier = Modifier.weight(1f),
                    enabled = searchQuery.isNotBlank()
                ) {
                    Text("メルカリ", style = MaterialTheme.typography.bodySmall)
                }
                FilledTonalButton(
                    onClick = {
                        val url = "https://auctions.yahoo.co.jp/search/search?p=${Uri.encode(searchQuery)}"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    },
                    modifier = Modifier.weight(1f),
                    enabled = searchQuery.isNotBlank()
                ) {
                    Text("ヤフオク", style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val url = "https://www.amazon.co.jp/s?k=${Uri.encode(searchQuery)}"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    },
                    modifier = Modifier.weight(1f),
                    enabled = searchQuery.isNotBlank()
                ) {
                    Text("Amazon", style = MaterialTheme.typography.bodySmall)
                }
                FilledTonalButton(
                    onClick = {
                        val repairQuery = "$searchQuery 修理"
                        val url = "https://www.google.com/search?q=${Uri.encode(repairQuery)}"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    },
                    modifier = Modifier.weight(1f),
                    enabled = searchQuery.isNotBlank()
                ) {
                    Text("修理情報", style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Raw OCR text toggle
            OutlinedButton(
                onClick = { resultViewModel.toggleRawText() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (showRawText) "OCRテキストを隠す" else "OCRテキストを表示")
            }

            AnimatedVisibility(visible = showRawText) {
                Text(
                    text = editableData.rawOcrText.ifEmpty { "(テキストなし)" },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Image preview toggle (original + preprocessed comparison)
            if (preprocessingInfo.preprocessedImageUri != null) {
                OutlinedButton(
                    onClick = { resultViewModel.toggleImagePreview() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (showImagePreview) "画像プレビューを隠す" else "画像プレビューを表示")
                }

                AnimatedVisibility(visible = showImagePreview) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        // Preprocessing status
                        val statusText = buildString {
                            append("ラベル検出: ")
                            append(if (preprocessingInfo.labelDetected) "OK" else "---")
                            append("  /  台形補正: ")
                            append(if (preprocessingInfo.perspectiveCorrected) "OK" else "---")
                            append("  /  傾き補正: ")
                            append(if (preprocessingInfo.deskewCorrected) "OK" else "---")
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Original image
                        ImagePreview(
                            label = "元画像",
                            uri = preprocessingInfo.originalImageUri,
                            loadFromContentResolver = true
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Preprocessed image (same as original when using Document Scanner)
                        ImagePreview(
                            label = "前処理済み画像",
                            uri = preprocessingInfo.preprocessedImageUri,
                            loadFromContentResolver = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onNavigateBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("再撮影")
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Region selection dialogs
    if (showPriceRegionSelector && preprocessingInfo.originalImageUri != null) {
        ImageRegionSelectorDialog(
            imageUri = preprocessingInfo.originalImageUri!!,
            fieldName = "価格",
            onRegionSelected = { bitmap ->
                resultViewModel.extractPriceFromRegion(bitmap)
                showPriceRegionSelector = false
            },
            onDismiss = { showPriceRegionSelector = false }
        )
    }

    if (showProductNameRegionSelector && preprocessingInfo.originalImageUri != null) {
        ImageRegionSelectorDialog(
            imageUri = preprocessingInfo.originalImageUri!!,
            fieldName = "品名",
            onRegionSelected = { bitmap ->
                resultViewModel.extractProductNameFromRegion(bitmap)
                showProductNameRegionSelector = false
            },
            onDismiss = { showProductNameRegionSelector = false }
        )
    }

    if (showMakerRegionSelector && preprocessingInfo.originalImageUri != null) {
        ImageRegionSelectorDialog(
            imageUri = preprocessingInfo.originalImageUri!!,
            fieldName = "メーカー",
            onRegionSelected = { bitmap ->
                resultViewModel.extractMakerFromRegion(bitmap)
                showMakerRegionSelector = false
            },
            onDismiss = { showMakerRegionSelector = false }
        )
    }

    if (showModelNumberRegionSelector && preprocessingInfo.originalImageUri != null) {
        ImageRegionSelectorDialog(
            imageUri = preprocessingInfo.originalImageUri!!,
            fieldName = "型番",
            onRegionSelected = { bitmap ->
                resultViewModel.extractModelNumberFromRegion(bitmap)
                showModelNumberRegionSelector = false
            },
            onDismiss = { showModelNumberRegionSelector = false }
        )
    }
}

@Composable
private fun FieldWithManualCorrection(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    onManualCorrect: () -> Unit,
    enabled: Boolean,
    checked: Boolean?,
    onCheckedChange: ((Boolean) -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Checkbox for search inclusion (only shown if checked is not null)
        if (checked != null && onCheckedChange != null) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        FilledTonalButton(
            onClick = onManualCorrect,
            enabled = enabled
        ) {
            Text("修正")
        }
    }
}

@Composable
private fun ImagePreview(
    label: String,
    uri: Uri?,
    loadFromContentResolver: Boolean
) {
    if (uri == null) return
    val context = LocalContext.current
    val bitmap = remember(uri) {
        if (loadFromContentResolver) {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } else {
            uri.path?.let { BitmapFactory.decodeFile(it) }
        }
    }
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (bitmap != null) {
            val aspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = label,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio),
                contentScale = ContentScale.Fit
            )
        } else {
            Text(
                text = "(画像を読み込めませんでした)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * Build a search query from product information.
 * Combines all non-empty fields that are checked.
 */
private fun buildSearchQuery(
    productName: String,
    maker: String,
    modelNumber: String
): String {
    val parts = mutableListOf<String>()

    if (maker.isNotBlank()) {
        parts.add(maker)
    }
    if (modelNumber.isNotBlank()) {
        parts.add(modelNumber)
    }
    if (productName.isNotBlank()) {
        parts.add(productName)
    }

    return parts.joinToString(" ")
}
