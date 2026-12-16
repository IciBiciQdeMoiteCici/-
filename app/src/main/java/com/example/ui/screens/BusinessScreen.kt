package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.directory.BulgarianPhone
import com.example.data.directory.ClaimRequest
import com.example.data.directory.ClaimStatus
import com.example.data.directory.DescriptionOrigin
import com.example.data.directory.DirectoryEntry
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.RequestStatus
import com.example.data.directory.RequestType
import com.example.data.directory.ServiceArea
import com.example.data.directory.provenance
import com.example.data.remote.ServiceCategory
import com.example.data.remote.UserProfile
import com.example.ui.BusinessPage
import com.example.ui.DirectoryState
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.BottomActions
import com.example.ui.components.ButtonTone
import com.example.ui.components.CategoryEmblem
import com.example.ui.components.DirectoryBadgePill
import com.example.ui.components.EmptyState
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InlineMessage
import com.example.ui.components.MetaItem
import com.example.ui.components.PhotoViewerDialog
import com.example.ui.components.PillTone
import com.example.ui.components.PortfolioGrid
import com.example.ui.components.ProfileReviewCard
import com.example.ui.components.ProvenanceCard
import com.example.ui.components.RankRow
import com.example.ui.components.RatingInline
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.SectionHeader
import com.example.ui.components.SkeletonBlock
import com.example.ui.components.StatusPill
import com.example.ui.components.TagChip
import com.example.ui.components.UserAvatar
import com.example.ui.components.dialPhoneNumber
import com.example.ui.components.flushStart
import com.example.ui.components.formatEpochDay
import com.example.ui.components.openLink
import com.example.ui.components.originLabel
import com.example.ui.components.placeLine
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Space
import com.example.ui.theme.extended

/** Everything a person, the owner or a moderator can do on a business page. */
class BusinessPageActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit = {},
    val onOpenAbout: () -> Unit = {},
    val onClaim: () -> Unit = {},
    val onOpenMyRequests: () -> Unit = {},
    val onRequest: (RequestType) -> Unit = {},
    val onEdit: () -> Unit = {},
    val onOpenOwner: (userId: String) -> Unit = {},
    val onMessageOwner: (userId: String, businessName: String) -> Unit = { _, _ -> },
    val onShowMessage: (String) -> Unit = {},
    val moderation: ModerationActions? = null
)

/** Only moderators get these. The database checks the role again for every one of them. */
class ModerationActions(
    val onHide: () -> Unit,
    val onPublish: () -> Unit,
    val onRevokeOwner: () -> Unit,
    val onErase: () -> Unit
)

/**
 * One business of the directory. The page says plainly what it is: a public record of a business
 * that has not joined УслугиБГ, or a profile whose owner proved that they run the business.
 */
@Composable
fun BusinessScreen(
    state: DirectoryState<BusinessPage>,
    currentUserId: String,
    actions: BusinessPageActions,
    modifier: Modifier = Modifier,
    /** The owner's public УслугиБГ profile, once the business is claimed. */
    owner: UserProfile? = null,
    myClaim: ClaimRequest? = null,
    isBusy: Boolean = false
) {
    BackHandler(onBack = actions.onBack)
    val page = (state as? DirectoryState.Ready)?.data
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(
            title = page?.let { originLabel(it.entry.origin) } ?: "Фирмен каталог",
            onBack = actions.onBack,
            backTag = "business_back_btn"
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .testTag("business_page"),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
            ) {
                when (state) {
                    DirectoryState.Loading -> item(key = "loading") { BusinessSkeleton() }
                    DirectoryState.Unavailable -> item(key = "unavailable") {
                        EmptyState(
                            title = "Записът не е достъпен",
                            subtitle = "Възможно е да е скрит за проверка или премахнат.",
                            art = { SceneIllustration(SceneArt.Search, it) },
                            actionLabel = "Назад",
                            onAction = actions.onBack,
                            actionTag = "business_unavailable_back"
                        )
                    }
                    is DirectoryState.Failed -> item(key = "failed") {
                        EmptyState(
                            title = "Записът не се зареди",
                            subtitle = state.message,
                            art = { SceneIllustration(SceneArt.Error, it) },
                            actionLabel = "Опитай отново",
                            onAction = actions.onRetry,
                            actionTag = "business_retry"
                        )
                    }
                    is DirectoryState.Ready -> businessSections(state.data, currentUserId, actions, owner, myClaim, isBusy)
                }
                item(key = "nav_spacer") {
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
        if (page != null && page.entry.isVisible) ContactBar(page.entry, currentUserId, actions)
    }
}

private fun LazyListScope.businessSections(
    page: BusinessPage,
    currentUserId: String,
    actions: BusinessPageActions,
    owner: UserProfile?,
    myClaim: ClaimRequest?,
    isBusy: Boolean
) {
    val entry = page.entry
    val isOwner = entry.claim == ClaimStatus.CLAIMED && entry.ownerUserId == currentUserId
    val section = Modifier.padding(start = Space.screen, end = Space.screen, top = 12.dp)

    item(key = "hero") { HeroCard(page, owner, actions, Modifier.padding(horizontal = Space.screen)) }
    if (isOwner) {
        item(key = "owner") {
            if (entry.isVisible) OwnerCard(actions, section) else InlineMessage(
                text = "Модератор проверява записа. Ще можете да го редактирате, когато отново бъде публикуван.",
                tone = PillTone.Neutral,
                modifier = section
            )
        }
    }
    item(key = "contacts") { ContactsCard(entry, actions, section) }
    if (entry.description.isNotBlank()) item(key = "about") { AboutCard(entry, section) }

    // Photos and reviews belong to the owner's own УслугиБГ profile, so only a verified business has them.
    if (entry.isOwnerVerified) {
        val photos = owner?.portfolioImages.orEmpty().filter { it.isNotBlank() }
        if (photos.isNotEmpty()) item(key = "portfolio") { PhotosCard(photos, section) }
        reviews(page, currentUserId)
        item(key = "owner_profile") {
            AppOutlinedButton(
                text = "Профил и обяви в УслугиБГ",
                onClick = { actions.onOpenOwner(entry.ownerUserId) },
                leadingIcon = Icons.Rounded.Person,
                modifier = section
                    .fillMaxWidth()
                    .testTag("directory_owner_profile")
            )
        }
    }

    if (entry.isVisible && entry.claim == ClaimStatus.UNCLAIMED) {
        item(key = "claim") { ClaimCard(myClaim, actions, section) }
    }
    item(key = "provenance") {
        val context = LocalContext.current
        ProvenanceCard(
            provenance = entry.provenance(),
            facts = recordFacts(entry),
            onOpenSource = { link ->
                if (!openLink(context, link)) actions.onShowMessage("Няма приложение, което да отвори връзката.")
            },
            modifier = section
        )
    }
    if (entry.isVisible && !isOwner) item(key = "requests") { RequestsCard(actions, section) }
    actions.moderation?.let { moderation ->
        item(key = "moderation") { ModerationCard(entry, moderation, isBusy, section) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroCard(page: BusinessPage, owner: UserProfile?, actions: BusinessPageActions, modifier: Modifier) {
    val entry = page.entry
    AppCard(modifier = modifier) {
        Column(modifier = Modifier.padding(start = Space.lg, end = Space.lg, top = Space.lg, bottom = if (page.badges.isEmpty()) Space.lg else 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val photo = owner?.photoUrl?.takeIf { entry.isOwnerVerified && it.isNotBlank() }
                if (photo != null) {
                    UserAvatar(name = entry.name, size = 64.dp, photoUrl = photo)
                } else {
                    CategoryEmblem(category = ServiceCategory.fromKey(entry.category), modifier = Modifier.size(64.dp))
                }
                Spacer(modifier = Modifier.width(Space.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = ServiceCategory.fromKey(entry.category).displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(Space.md))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entry.professions.mapNotNull(DirectoryProfessions::byId).forEach { TagChip(text = it.label, tone = PillTone.Primary) }
            }
            Spacer(modifier = Modifier.height(Space.sm))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MetaItem(icon = Icons.Rounded.LocationOn, text = placeLine(entry))
                when (entry.serviceArea) {
                    ServiceArea.LOCAL -> Unit
                    ServiceArea.NATIONWIDE -> MetaItem(icon = Icons.Rounded.Map, text = "Работи в цялата страна")
                    ServiceArea.REMOTE -> MetaItem(icon = Icons.Rounded.Language, text = "Работи дистанционно")
                }
                if (page.reviews.count > 0) RatingInline(average = page.reviews.average, count = page.reviews.count)
            }
            if (page.badges.isNotEmpty()) {
                Spacer(modifier = Modifier.height(Space.md))
                HairlineDivider()
                Spacer(modifier = Modifier.height(Space.sm))
                page.rank?.let { RankRow(it, entry.city, Modifier.padding(bottom = Space.sm)) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    page.badges.forEach { DirectoryBadgePill(it, compact = false) }
                }
                AppTextButton(
                    text = if (page.badges.size == 1) "Какво означава този знак" else "Какво означават тези знаци",
                    onClick = actions.onOpenAbout,
                    leadingIcon = Icons.Rounded.Info,
                    modifier = Modifier
                        .flushStart()
                        .testTag("business_badges_explained")
                )
            }
            if (!entry.isVisible) {
                Spacer(modifier = Modifier.height(Space.md))
                StatusPill(
                    text = "${entry.publication.label} · не се вижда в каталога",
                    tone = PillTone.Warning,
                    icon = Icons.Rounded.VisibilityOff
                )
            }
        }
    }
}

@Composable
private fun OwnerCard(actions: BusinessPageActions, modifier: Modifier) {
    AppCard(modifier = modifier, color = MaterialTheme.extended.offerContainer, border = null) {
        Column(modifier = Modifier.padding(Space.md)) {
            Text(text = "Това е вашият фирмен профил", style = MaterialTheme.typography.titleSmall)
            Text(
                text = "Телефонът, сайтът, описанието и обхватът се променят веднага. Името, услугите и мястото минават през проверка.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.height(Space.sm))
            AppButton(
                text = "Редактирай профила",
                onClick = actions.onEdit,
                leadingIcon = Icons.Rounded.Edit,
                height = ControlHeight.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("directory_edit_button")
            )
            AppTextButton(
                text = "Заяви промяна на име, услуга или място",
                onClick = { actions.onRequest(RequestType.CORRECTION) },
                modifier = Modifier
                    .flushStart()
                    .testTag("directory_owner_correction")
            )
            AppTextButton(
                text = "Поискай премахване от каталога",
                onClick = { actions.onRequest(RequestType.REMOVAL) },
                modifier = Modifier
                    .flushStart()
                    .testTag("directory_owner_removal")
            )
        }
    }
}

@Composable
private fun ContactsCard(entry: DirectoryEntry, actions: BusinessPageActions, modifier: Modifier) {
    val context = LocalContext.current
    CardSection(title = "Контакти", modifier = modifier) {
        entry.phone?.let { phone ->
            LinkRow(
                icon = Icons.Rounded.Call,
                title = BulgarianPhone.displayOf(phone.e164),
                body = "Телефон на фирмата",
                onClick = { call(context, phone.e164, actions) },
                tag = "directory_phone_row"
            )
        }
        if (entry.website.isNotBlank()) {
            LinkRow(
                icon = Icons.Rounded.Language,
                title = siteName(entry.website),
                body = "Сайт на фирмата",
                onClick = { openSite(context, entry.website, actions) },
                tag = "directory_website_row"
            )
        }
        if (entry.phone == null && entry.website.isBlank()) {
            Text(
                text = "Няма публикуван телефон или сайт. Показваме контакт само когато имаме право да го публикуваме.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = Space.md, vertical = 8.dp)
                    .testTag("directory_no_contact")
            )
        }
        LinkRow(
            icon = Icons.Rounded.Map,
            title = "Потърси в карти",
            body = "Отваря вашето приложение за карти",
            onClick = {
                val place = Uri.encode("${entry.name}, ${entry.city}")
                if (!openLink(context, "geo:0,0?q=$place")) actions.onShowMessage("Няма инсталирано приложение за карти.")
            },
            tag = "directory_map_row"
        )
    }
}

@Composable
private fun AboutCard(entry: DirectoryEntry, modifier: Modifier) {
    CardSection(title = "За фирмата", modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = Space.md, vertical = 4.dp)) {
            Text(text = entry.description, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = when (entry.descriptionOrigin) {
                    DescriptionOrigin.NEUTRAL_FACTS -> "Описанието е съставено от УслугиБГ по данните от източника."
                    DescriptionOrigin.SUPPLIED_BY_BUSINESS -> "Описанието е от фирмата."
                    DescriptionOrigin.LICENSED_FROM_SOURCE -> "Описанието е от посочения източник."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun PhotosCard(photos: List<String>, modifier: Modifier) {
    var opened by remember { mutableStateOf<Int?>(null) }
    CardSection(title = "Снимки от фирмата", modifier = modifier) {
        PortfolioGrid(
            images = photos,
            onOpen = { opened = it },
            tagPrefix = "business_photo_",
            modifier = Modifier.padding(start = Space.md, end = Space.md, top = 4.dp, bottom = 12.dp)
        )
    }
    opened?.let { index -> PhotoViewerDialog(images = photos, startIndex = index, onDismiss = { opened = null }) }
}

private fun LazyListScope.reviews(page: BusinessPage, currentUserId: String) {
    item(key = "reviews_header") {
        SectionHeader(
            title = if (page.reviews.count == 0) "Отзиви" else "Отзиви (${page.reviews.count})",
            subtitle = if (page.reviews.count == 0) {
                "Още няма отзиви от клиенти в УслугиБГ."
            } else {
                "Само от клиенти на УслугиБГ, след работа, потвърдена и от двете страни."
            },
            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.section)
        )
    }
    items(page.latestReviews, key = { "review_${it.id}" }) { review ->
        ProfileReviewCard(
            review = review,
            isOwnReview = review.authorId == currentUserId,
            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 12.dp)
        )
    }
}

@Composable
private fun ClaimCard(myClaim: ClaimRequest?, actions: BusinessPageActions, modifier: Modifier) {
    val waiting = myClaim?.status == RequestStatus.PENDING
    AppCard(modifier = modifier) {
        Column(modifier = Modifier.padding(Space.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (waiting) "Заявката ви се проверява" else "Това е вашата фирма?",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Text(
                text = if (waiting) {
                    "Ще видите решението в „Моите заявки“. Дотогава записът остава без промяна."
                } else {
                    "Заявете профила безплатно. След проверка ще можете да добавите телефон, сайт и описание."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)
            )
            if (waiting) {
                AppOutlinedButton(
                    text = "Моите заявки",
                    onClick = actions.onOpenMyRequests,
                    height = ControlHeight.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directory_my_requests_button")
                )
            } else {
                AppButton(
                    text = "Заяви профила",
                    onClick = actions.onClaim,
                    tone = ButtonTone.Secondary,
                    height = ControlHeight.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directory_claim_button")
                )
            }
        }
    }
}

@Composable
private fun RequestsCard(actions: BusinessPageActions, modifier: Modifier) {
    CardSection(title = "Нещо не е наред?", modifier = modifier) {
        LinkRow(
            icon = Icons.Rounded.EditNote,
            title = "Предложи корекция",
            body = "Грешно име, услуга, място, телефон или сайт",
            onClick = { actions.onRequest(RequestType.CORRECTION) },
            tag = "directory_correction_button"
        )
        LinkRow(
            icon = Icons.Rounded.PrivacyTip,
            title = "Възрази или поискай премахване",
            body = "Ако данните се отнасят до вас или управлявате фирмата",
            onClick = { actions.onRequest(RequestType.REMOVAL) },
            tag = "directory_removal_button"
        )
        LinkRow(
            icon = Icons.Rounded.Flag,
            title = "Подай сигнал",
            body = "Подвеждащ запис, измама или представяне за друга фирма",
            onClick = { actions.onRequest(RequestType.REPORT) },
            tag = "directory_report_button"
        )
    }
}

private enum class ModeratorStep(val title: String, val effect: String, val button: String) {
    HIDE(
        "Скриване до проверка",
        "Записът изчезва от каталога веднага, но данните остават. По-късно може да го публикувате отново.",
        "Скрий"
    ),
    REVOKE(
        "Отнемане на управлението",
        "Собственикът губи достъп. Добавените от него телефон, сайт и описание се изтриват, а записът се скрива, докато го проверите.",
        "Отнеми"
    ),
    ERASE(
        "Изтриване на данните",
        "Данните на фирмата се изтриват окончателно и тя не може да бъде внесена повторно. Това не може да се върне.",
        "Изтрий"
    )
}

@Composable
private fun ModerationCard(entry: DirectoryEntry, moderation: ModerationActions, isBusy: Boolean, modifier: Modifier) {
    var asking by rememberSaveable { mutableStateOf<ModeratorStep?>(null) }
    CardSection(title = "Модерация", modifier = modifier.testTag("business_moderation")) {
        Text(
            text = "Знаците не се дават на ръка. APPROVED пада, когато скриете записа. TRUSTED и „Потвърден“ падат, когато отнемете управлението.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Space.md, vertical = 4.dp)
        )
        if (entry.isVisible) {
            LinkRow(
                icon = Icons.Rounded.VisibilityOff,
                title = "Скрий до проверка",
                body = null,
                onClick = { asking = ModeratorStep.HIDE },
                tag = "moderation_hide",
                enabled = !isBusy
            )
        } else {
            LinkRow(
                icon = Icons.Rounded.Visibility,
                title = "Публикувай записа",
                body = null,
                onClick = moderation.onPublish,
                tag = "moderation_publish",
                enabled = !isBusy
            )
        }
        if (entry.claim == ClaimStatus.CLAIMED) {
            LinkRow(
                icon = Icons.Rounded.PersonRemove,
                title = "Отнеми управлението",
                body = null,
                onClick = { asking = ModeratorStep.REVOKE },
                tag = "moderation_revoke",
                enabled = !isBusy
            )
        }
        LinkRow(
            icon = Icons.Rounded.DeleteOutline,
            title = "Изтрий данните на фирмата",
            body = null,
            onClick = { asking = ModeratorStep.ERASE },
            tag = "moderation_erase",
            tint = MaterialTheme.colorScheme.error,
            enabled = !isBusy
        )
    }
    asking?.let { step ->
        AlertDialog(
            onDismissRequest = { asking = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = { Text(step.title) },
            text = { Text("„${entry.name}“\n\n${step.effect}") },
            confirmButton = {
                AppButton(
                    text = step.button,
                    onClick = {
                        asking = null
                        when (step) {
                            ModeratorStep.HIDE -> moderation.onHide()
                            ModeratorStep.REVOKE -> moderation.onRevokeOwner()
                            ModeratorStep.ERASE -> moderation.onErase()
                        }
                    },
                    tone = if (step == ModeratorStep.HIDE) ButtonTone.Primary else ButtonTone.Danger,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("moderation_confirm")
                )
            },
            dismissButton = { AppTextButton(text = "Отказ", onClick = { asking = null }) }
        )
    }
}

/** The quickest way to reach the business. A message is possible only when its owner is a user here. */
@Composable
private fun ContactBar(entry: DirectoryEntry, currentUserId: String, actions: BusinessPageActions) {
    val context = LocalContext.current
    val phone = entry.phone
    val hasWebsite = entry.website.isNotBlank()
    val canMessage = entry.isOwnerVerified && entry.ownerUserId != currentUserId
    if (phone == null && !hasWebsite && !canMessage) return
    BottomActions {
        if (canMessage) {
            AppOutlinedButton(
                text = "Съобщение",
                onClick = { actions.onMessageOwner(entry.ownerUserId, entry.name) },
                leadingIcon = Icons.AutoMirrored.Rounded.Chat,
                modifier = Modifier
                    .weight(1f)
                    .testTag("directory_message_button")
            )
        } else if (phone != null && hasWebsite) {
            AppOutlinedButton(
                text = "Сайт",
                onClick = { openSite(context, entry.website, actions) },
                leadingIcon = Icons.Rounded.Language,
                modifier = Modifier
                    .weight(1f)
                    .testTag("directory_website_button")
            )
        }
        if (phone != null) {
            AppButton(
                text = "Обади се",
                onClick = { call(context, phone.e164, actions) },
                leadingIcon = Icons.Rounded.Call,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("directory_call_button")
            )
        } else if (hasWebsite) {
            AppButton(
                text = "Отвори сайта",
                onClick = { openSite(context, entry.website, actions) },
                leadingIcon = Icons.Rounded.Language,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("directory_website_button")
            )
        }
    }
}

private fun call(context: Context, e164: String, actions: BusinessPageActions) {
    if (!dialPhoneNumber(context, e164)) actions.onShowMessage("Неуспешно отваряне на телефона.")
}

private fun openSite(context: Context, link: String, actions: BusinessPageActions) {
    if (!openLink(context, link)) actions.onShowMessage("Няма приложение, което да отвори сайта.")
}

/** "example.com" for "https://www.example.com/". */
private fun siteName(link: String): String =
    Uri.parse(link).host.orEmpty().removePrefix("www.").ifBlank { link }

private fun recordFacts(entry: DirectoryEntry): List<String> = listOfNotNull(
    entry.quality.label,
    entry.licenceRef.takeIf { it.isNotBlank() && entry.claim == ClaimStatus.UNCLAIMED }?.let { "Лиценз: $it" },
    "Данните са взети на ${formatEpochDay(entry.importedOnDay)}",
    entry.updatedOnDay?.let { "Последна промяна: ${formatEpochDay(it)}" }
)

/** A titled card whose rows run to its edges. */
@Composable
internal fun CardSection(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    AppCard(modifier = modifier) {
        Column(modifier = Modifier.padding(top = Space.md, bottom = 6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .padding(start = Space.md, end = Space.md, bottom = 6.dp)
                    .semantics { heading() }
            )
            content()
        }
    }
}

/** A full-width row that does one thing: its icon, what it does and, when needed, one line more. */
@Composable
internal fun LinkRow(
    icon: ImageVector,
    title: String,
    body: String?,
    onClick: () -> Unit,
    tag: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    Surface(onClick = onClick, enabled = enabled, color = Color.Transparent, modifier = Modifier.testTag(tag)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = Space.md, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (body != null) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (trailing != null) {
                trailing()
            } else {
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Placeholder with the shape of the first two cards. */
@Composable
private fun BusinessSkeleton() {
    Column(modifier = Modifier.padding(horizontal = Space.screen), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppCard {
            Column(modifier = Modifier.padding(Space.lg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBlock(modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.width(Space.md))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.8f).height(22.dp))
                        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.5f).height(14.dp))
                    }
                }
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.6f).height(28.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.4f).height(14.dp))
            }
        }
        AppCard {
            Column(modifier = Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.36f).height(18.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth().height(40.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth().height(40.dp))
            }
        }
    }
}
