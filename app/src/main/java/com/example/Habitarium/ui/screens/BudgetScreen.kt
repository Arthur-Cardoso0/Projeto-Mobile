package com.example.Habitarium.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import android.content.Intent
import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.Habitarium.R
import com.example.Habitarium.ui.theme.*
import android.os.Build
import com.example.Habitarium.data.pdf.BudgetPdf
import com.example.Habitarium.data.pdf.PdfLine
import androidx.compose.material.icons.automirrored.outlined.Send


private data class BudgetRowData(
    val id: String,
    val name: String,
    val company: String,
    val quantity: Int,
    val unitPrice: Double,
    val isService: Boolean = false
)


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(navController: NavController, state: CatalogState) {
    val items = state.budgetProducts.map { BudgetRowData(it.id, it.name, it.company, state.quantity(it.id), it.price) }
    val context = LocalContext.current
    val shareBudget: () -> Unit = {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.budget_share_subject))
            putExtra(Intent.EXTRA_TEXT, state.budgetText())
        }
        try {
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.budget_share_chooser)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.budget_share_no_app, Toast.LENGTH_LONG).show()
        }
    }
    val savePdf: () -> Unit = {
        val lines = items.map { PdfLine(it.name, it.company, it.quantity, it.unitPrice) }
        val uri = BudgetPdf.saveToDownloads(context, lines)
        if (uri == null) {
            Toast.makeText(context, R.string.budget_pdf_error, Toast.LENGTH_LONG).show()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Toast.makeText(context, R.string.budget_pdf_saved_downloads, Toast.LENGTH_LONG).show()
            val view = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(view)
            } catch (_: ActivityNotFoundException) {
                // Sem aplicativo leitor de PDF: o arquivo continua salvo em Downloads.
            }
        } else {
            Toast.makeText(context, R.string.budget_pdf_saved_documents, Toast.LENGTH_LONG).show()
        }
    }

    val materialsTotal = items.filter { !it.isService }.sumOf { it.unitPrice * it.quantity }
    val servicesTotal  = items.filter { it.isService  }.sumOf { it.unitPrice * it.quantity }
    val grandTotal     = materialsTotal + servicesTotal

    if (items.isEmpty()) {
        BudgetEmptyState(onSearchClick = { navController.navigateToTab(Screen.Search.route) })
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BudgetHeader(
            total         = grandTotal,
            itemCount     = items.count { !it.isService },
            serviceCount  = items.count { it.isService },
            onShareClick  = shareBudget
        )

        LazyColumn(modifier = Modifier.weight(1f)) {

            val materials = items.filter { !it.isService }
            if (materials.isNotEmpty()) {
                item { SectionLabel(stringResource(R.string.budget_materials)) }
                items(materials) { item ->
                    BudgetRow(
                        item     = item,
                        onRemove = { state.remove(item.id) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }

            val services = items.filter { it.isService }
            if (services.isNotEmpty()) {
                item { SectionLabel(stringResource(R.string.budget_services)) }
                items(services) { item ->
                    ServiceRow(
                        item     = item,
                        onRemove = { state.remove(item.id) }
                    )
                }
            }

            item {
                TotalsSummary(
                    materialsTotal = materialsTotal,
                    servicesTotal  = servicesTotal,
                    grandTotal     = grandTotal
                )
            }
        }

        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.budget_demo_notice),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                onClick  = savePdf,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.budget_save_pdf), style = MaterialTheme.typography.titleMedium)
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick  = shareBudget,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(12.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = BrandGreen)
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.budget_send), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}


@Composable
private fun BudgetHeader(
    total: Double,
    itemCount: Int,
    serviceCount: Int,
    onShareClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BrandGreen)
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.Top
        ) {
            Column {
                Text(
                    text  = stringResource(R.string.budget_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text  = currency(total),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text  = stringResource(
                        R.string.budget_counts,
                        pluralStringResource(R.plurals.budget_material_count, itemCount, itemCount),
                        pluralStringResource(R.plurals.budget_service_count, serviceCount, serviceCount)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }
            IconButton(onClick = onShareClick) {
                Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.budget_share), tint = Color.White)
            }
        }
    }
}


@Composable
private fun SectionLabel(text: String) {
    Text(
        text     = text.uppercase(),
        style    = MaterialTheme.typography.labelSmall,
        color    = NeutralMuted,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}


@Composable
private fun BudgetRow(item: BudgetRowData, onRemove: () -> Unit) {
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.bodyMedium)
            Text(
                text  = stringResource(R.string.budget_item_quantity, item.company, item.quantity),
                style = MaterialTheme.typography.bodySmall,
                color = NeutralMuted
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text  = currency(item.unitPrice * item.quantity),
                style = MaterialTheme.typography.bodyMedium
            )
            IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.remove),
                    tint     = NeutralMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ServiceRow(item: BudgetRowData, onRemove: () -> Unit) {
    Surface(
        shape    = RoundedCornerShape(12.dp),
        color    = BrandGreenLight,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier              = Modifier.padding(12.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Outlined.Build, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.bodyMedium, color = BrandGreenDark)
                Text(
                    text  = stringResource(R.string.brand_and_company, item.company, currency(item.unitPrice)),
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandGreen
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.remove), tint = BrandGreenMid, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun TotalsSummary(materialsTotal: Double, servicesTotal: Double, grandTotal: Double) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        HorizontalDivider()
        Spacer(Modifier.height(12.dp))
        TotalLine(stringResource(R.string.budget_materials), materialsTotal)
        TotalLine(stringResource(R.string.budget_services), servicesTotal)
        Spacer(Modifier.height(4.dp))
        TotalLine(stringResource(R.string.budget_grand_total), grandTotal, isGrand = true)
    }
}

@Composable
private fun TotalLine(label: String, value: Double, isGrand: Boolean = false) {
    Row(
        modifier              = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text  = label,
            style = if (isGrand) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (isGrand) MaterialTheme.colorScheme.onSurface else NeutralMuted
        )
        Text(
            text  = currency(value),
            style = if (isGrand) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (isGrand) BrandGreen else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun BudgetEmptyState(onSearchClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Text("🧾", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            Text(
                text      = stringResource(R.string.budget_empty_title),
                style     = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text      = stringResource(R.string.budget_empty_message),
                style     = MaterialTheme.typography.bodySmall,
                color     = NeutralMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onSearchClick,
                colors  = ButtonDefaults.buttonColors(containerColor = BrandGreen)
            ) {
                Text(stringResource(R.string.budget_search_materials))
            }
        }
    }
}

