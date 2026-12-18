package com.example.ui.screens.business

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.monetization.SubscriptionPlan
import com.example.data.monetization.SubscriptionPolicy
import com.example.data.portfolio.PortfolioProject
import com.example.data.remote.ServiceCategory
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.PhotoPickerSection
import com.example.ui.components.PhotoViewerDialog
import com.example.ui.components.PillTone
import com.example.ui.components.PortfolioGrid
import com.example.ui.components.StatusPill
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Space

@Composable
fun PortfolioProjectsScreen(
    effectivePlan: SubscriptionPlan,
    projects: List<PortfolioProject>,
    onSaveProject: (PortfolioProject, () -> Unit) -> Unit,
    onDeleteProject: (String) -> Unit,
    onOpenPlans: () -> Unit,
    onBack: () -> Unit
) {
    val canCreate = SubscriptionPolicy.canAccessPortfolioProjects(effectivePlan)
    var editingProject by remember { mutableStateOf<PortfolioProject?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var previewPhotos by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "Портфолио с проекти",
                subtitle = "${projects.size} реализирани проекта",
                onBack = onBack,
                backTag = "portfolio_projects_back_btn"
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = Space.screen, vertical = Space.md),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            item {
                if (canCreate) {
                    AppButton(
                        text = "Добави реализиран проект",
                        onClick = {
                            editingProject = PortfolioProject()
                            showEditor = true
                        },
                        leadingIcon = Icons.Rounded.Add,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_portfolio_project_btn")
                    )
                } else {
                    EmptyStateCard(
                        icon = Icons.Rounded.Lock,
                        title = "Структурираните проекти са за PRO и Business",
                        subtitle = "Основната портфолио галерия в профила остава безплатна за всички, а с PRO или Business добавяте проекти със снимки „Преди / След“, срок и категория.",
                        actionLabel = "Виж плановете",
                        onAction = onOpenPlans
                    )
                }
            }

            if (projects.isEmpty() && canCreate) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Collections,
                        title = "Все още няма добавени проекти",
                        subtitle = "Покажете завършени обекти със снимки „Преди“ и „След“, за да печелите повече доверие от клиенти."
                    )
                }
            } else {
                items(projects, key = { it.id }) { project ->
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(Space.md),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(project.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                StatusPill(text = ServiceCategory.fromKey(project.category).shortName, tone = PillTone.Primary)
                            }
                            if (project.description.isNotBlank()) {
                                Text(project.description, style = MaterialTheme.typography.bodyMedium)
                            }
                            val meta = listOf(project.durationLabel, project.priceLabel).filter { it.isNotBlank() }.joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (project.beforeImages.isNotEmpty()) {
                                Text("Преди:", style = MaterialTheme.typography.labelLarge)
                                PortfolioGrid(
                                    images = project.beforeImages,
                                    onOpen = { idx -> previewPhotos = project.beforeImages to idx },
                                    tagPrefix = "project_before_${project.id}_"
                                )
                            }
                            if (project.afterImages.isNotEmpty()) {
                                Text("След:", style = MaterialTheme.typography.labelLarge)
                                PortfolioGrid(
                                    images = project.afterImages,
                                    onOpen = { idx -> previewPhotos = project.afterImages to idx },
                                    tagPrefix = "project_after_${project.id}_"
                                )
                            }
                            if (project.galleryImages.isNotEmpty()) {
                                Text("Галерия:", style = MaterialTheme.typography.labelLarge)
                                PortfolioGrid(
                                    images = project.galleryImages,
                                    onOpen = { idx -> previewPhotos = project.galleryImages to idx },
                                    tagPrefix = "project_gallery_${project.id}_"
                                )
                            }
                            if (canCreate) {
                                HairlineDivider()
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppOutlinedButton(
                                        text = "Редактирай",
                                        onClick = {
                                            editingProject = project
                                            showEditor = true
                                        },
                                        leadingIcon = Icons.Rounded.Edit,
                                        height = ControlHeight.small,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AppOutlinedButton(
                                        text = "Изтрий",
                                        onClick = { onDeleteProject(project.id) },
                                        leadingIcon = Icons.Rounded.DeleteOutline,
                                        contentColor = MaterialTheme.colorScheme.error,
                                        height = ControlHeight.small,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor && editingProject != null) {
        PortfolioProjectEditorDialog(
            initial = editingProject!!,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                onSaveProject(updated) { showEditor = false }
            }
        )
    }

    val openPreview = previewPhotos
    if (openPreview != null) {
        PhotoViewerDialog(
            images = openPreview.first,
            startIndex = openPreview.second,
            onDismiss = { previewPhotos = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortfolioProjectEditorDialog(
    initial: PortfolioProject,
    onDismiss: () -> Unit,
    onSave: (PortfolioProject) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var category by remember { mutableStateOf(ServiceCategory.fromKey(initial.category)) }
    var description by remember { mutableStateOf(initial.description) }
    var duration by remember { mutableStateOf(initial.durationLabel) }
    var price by remember { mutableStateOf(initial.priceLabel) }
    var beforeImages by remember { mutableStateOf(initial.beforeImages) }
    var afterImages by remember { mutableStateOf(initial.afterImages) }
    var galleryImages by remember { mutableStateOf(initial.galleryImages) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text(if (initial.id.isBlank()) "Нов проект" else "Редакция на проект") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Заглавие на проекта *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("Категория", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ServiceCategory.entries.take(8).forEach { cat ->
                            AppFilterChip(
                                selected = cat == category,
                                onClick = { category = cat },
                                label = cat.shortName
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Кратко описание *") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = duration,
                            onValueChange = { duration = it },
                            label = { Text("Срок (опц.)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it },
                            label = { Text("Цена (опц.)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    PhotoPickerSection(
                        images = beforeImages,
                        onImagesChanged = { beforeImages = it },
                        title = "Снимки „Преди“ (опц.)",
                        subtitle = "Състоянието преди вашата работа",
                        maxPhotos = 3
                    )
                }
                item {
                    PhotoPickerSection(
                        images = afterImages,
                        onImagesChanged = { afterImages = it },
                        title = "Снимки „След“ (опц.)",
                        subtitle = "Завършеният резултат",
                        maxPhotos = 3
                    )
                }
                item {
                    PhotoPickerSection(
                        images = galleryImages,
                        onImagesChanged = { galleryImages = it },
                        title = "Допълнителни снимки",
                        subtitle = "Детайли от изпълнението",
                        maxPhotos = 6
                    )
                }
            }
        },
        confirmButton = {
            AppButton(
                text = "Запази",
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            category = category.name,
                            description = description.trim(),
                            beforeImages = beforeImages,
                            afterImages = afterImages,
                            galleryImages = galleryImages,
                            durationLabel = duration.trim(),
                            priceLabel = price.trim()
                        )
                    )
                },
                enabled = title.trim().length >= 3 && description.trim().length >= 5,
                height = ControlHeight.medium,
                modifier = Modifier.testTag("save_portfolio_project_btn")
            )
        },
        dismissButton = {
            AppTextButton(text = "Отказ", onClick = onDismiss)
        }
    )
}
