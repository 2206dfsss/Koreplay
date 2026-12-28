package com.github.tvbox.osc.mobile.reading.ui

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.github.tvbox.osc.mobile.reading.data.ReadingItem
import com.github.tvbox.osc.mobile.ui.image.rememberPicModel
import com.github.tvbox.osc.mobile.ui.theme.SystemBarIconClaim
import kotlin.math.abs
import kotlinx.coroutines.launch

/** 燕尾丝带书签形状（挂于精装书封顶缘） */
private val RibbonBookmarkShape = GenericShape { size, _ ->
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(size.width * 0.5f, size.height * 0.80f)
    lineTo(0f, size.height)
    close()
}

/**
 * 典藏级 3D 实木仿真书架（博物馆书阁级美学）：
 * - 胡桃木书阁墙面 + 柔和展厅聚光 + 上方极简书卷刻度尺（可直观感知当前藏书位置）
 * - 立式 3D 圆柱书脊：柔化封面织布质感底纹（不出现杂乱裁切大字）+ 上下立体装订筋线 + 宣纸双框竖排题签
 * - 选中平滑「展卷」旋出立体精装封面：平稳立于实木台面（零歪斜悬空）、右边缘细腻书口纸页厚度、顶缘燕尾丝带书签
 * - 真实透视 3D 实木层板（顶面景深木台 + 倒角高光棱 + 雕纹木饰立面 + 落墙深影）
 */
@Composable
internal fun ReadingWoodenBookshelf(
    title: String,
    items: List<ReadingItem>,
    allCount: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    editing: Boolean,
    onToggleEdit: () -> Unit,
    onSwitchToGallery: () -> Unit,
    bottomPadding: Dp,
    domain: ReadingDomain,
    progressHint: (ReadingItem) -> String?,
    onBack: () -> Unit,
    onOpen: (ReadingItem) -> Unit,
    onRemove: (ReadingItem) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var selectedIdx by rememberSaveable { mutableIntStateOf(0) }
    val safeIdx = selectedIdx.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val selectedItem = items.getOrNull(safeIdx)

    LaunchedEffect(items.size) {
        if (selectedIdx > items.lastIndex && items.isNotEmpty()) {
            selectedIdx = items.lastIndex
        }
    }

    SystemBarIconClaim(lightIcons = true)

    val wallTop = Color(0xFF5A4131)
    val wallMid = Color(0xFF473225)
    val wallBottom = Color(0xFF342218)
    val sealAccent = when (domain) {
        ReadingDomain.Novel -> Color(0xFFC84B31)
        ReadingDomain.Comic -> Color(0xFFD64F6C)
        ReadingDomain.Audio -> Color(0xFFC77B30)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(wallTop, wallMid, wallBottom)))
            .drawBehind {
                // 柔和博物馆顶部展厅暖灯漫射光（全屏 drawRect 无圆边伪影）
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x3CF8E2C2), Color(0x16D9B589), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.28f),
                        radius = size.maxDimension * 0.74f,
                    ),
                )
            },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = bottomPadding),
        ) {
            WoodenShelfTopBar(
                count = allCount,
                domain = domain,
                sealAccent = sealAccent,
                editing = editing,
                searchOpen = searchOpen,
                hasEnoughForSearch = allCount >= 4,
                onBack = onBack,
                onSwitchToGallery = onSwitchToGallery,
                onToggleSearch = {
                    searchOpen = !searchOpen
                    if (!searchOpen) onQueryChange("")
                },
                onToggleEdit = onToggleEdit,
            )

            AnimatedVisibility(visible = searchOpen || query.isNotEmpty()) {
                WoodenSearchBar(
                    query = query,
                    accent = sealAccent,
                    onQueryChange = onQueryChange,
                )
            }

            if (items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier.padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0x26F5E4CC))
                                .border(0.8.dp, Color(0x3AF5E4CC), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Bookmarks,
                                contentDescription = null,
                                tint = Color(0xFFE7D3B7),
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = if (allCount == 0) {
                                "书架尚空。\n在${domain.label}详情或阅读页点击收藏，心仪佳作将典藏于此。"
                            } else {
                                "书架中未找到与「$query」匹配的作品。"
                            },
                            color = Color(0xFFE9D8C0),
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                return@Column
            }

            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                val density = LocalDensity.current
                val stageW = maxWidth
                val wide = stageW >= 560.dp && stageW > maxHeight
                val maxBookH = if (wide) {
                    (maxHeight * 0.54f).coerceIn(156.dp, 244.dp)
                } else {
                    (maxHeight * 0.46f).coerceIn(210.dp, 286.dp)
                }
                val openWidth = if (domain == ReadingDomain.Audio) {
                    (maxBookH * 0.85f).coerceIn(146.dp, 206.dp)
                } else {
                    (maxBookH * 0.70f).coerceIn(142.dp, 198.dp)
                }
                val edgePad = if (wide) 56.dp else 28.dp

                fun selectBook(index: Int) {
                    if (index !in items.indices) return
                    selectedIdx = index
                    scope.launch {
                        // 居中滚动，让选中的展卷书始终落在视野黄金中央
                        val centerOffsetPx = with(density) { ((stageW - openWidth) * 0.5f - edgePad).toPx() }.toInt()
                        listState.animateScrollToItem(index, scrollOffset = -centerOffsetPx.coerceAtLeast(0))
                    }
                }

                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // 展厅上方极简书卷刻度尺（致敬博物馆时间轴，让顶部胡桃木墙面充满仪式感）
                    MuseumShelfRuler(
                        title = title,
                        currentIndex = safeIdx,
                        total = items.size,
                        sealAccent = sealAccent,
                        compact = wide,
                        onPickIndex = ::selectBook,
                    )

                    Spacer(Modifier.weight(if (wide) 0.25f else 0.50f))

                    // ================= 3D 书脊 + 展卷精装陈列排 =================
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(maxBookH + 14.dp),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        LazyRow(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = edgePad),
                            horizontalArrangement = Arrangement.spacedBy(if (wide) 5.dp else 6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            itemsIndexed(items, key = { _, item -> item.sourceKey + "/" + item.id }) { idx, item ->
                                val isSelected = idx == safeIdx
                                val heightFactor = remember(item.id) { deterministicHeightFactor(item.id) }
                                val spineW = remember(item.id, wide) { deterministicSpineWidth(item.id, wide) }
                                val bookH = maxBookH * heightFactor

                                BookshelfVolumeItem(
                                    item = item,
                                    domain = domain,
                                    selected = isSelected,
                                    editing = editing,
                                    bookHeight = bookH,
                                    spineWidth = spineW,
                                    openWidth = openWidth,
                                    sealAccent = sealAccent,
                                    onClick = {
                                        if (editing) {
                                            selectBook(idx)
                                        } else if (isSelected) {
                                            onOpen(item)
                                        } else {
                                            selectBook(idx)
                                        }
                                    },
                                    onRemove = { onRemove(item) },
                                )
                            }
                        }
                    }

                    // ================= 3D 透视实木层板与木纹投影 =================
                    WoodenShelfLedge(Modifier.fillMaxWidth())

                    // ================= 底部展台铭牌与快捷翻选 =================
                    if (selectedItem != null) {
                        val hint = remember(selectedItem.sourceKey, selectedItem.id) {
                            progressHint(selectedItem)
                        }
                        SelectedBookPlinth(
                            item = selectedItem,
                            index = safeIdx,
                            total = items.size,
                            hint = hint,
                            domain = domain,
                            sealAccent = sealAccent,
                            wide = wide,
                            editing = editing,
                            onPrev = { selectBook((safeIdx - 1).coerceAtLeast(0)) },
                            onNext = { selectBook((safeIdx + 1).coerceAtMost(items.lastIndex)) },
                            onOpen = { onOpen(selectedItem) },
                            onRemove = { onRemove(selectedItem) },
                        )
                    }

                    Spacer(Modifier.weight(if (wide) 0.45f else 0.85f))
                }
            }
        }
    }
}

/** 博物馆风顶栏：永不换行，左「返回 + 印章 + 书架|画廊」，右「搜索 + 管理」 */
@Composable
private fun WoodenShelfTopBar(
    count: Int,
    domain: ReadingDomain,
    sealAccent: Color,
    editing: Boolean,
    searchOpen: Boolean,
    hasEnoughForSearch: Boolean,
    onBack: () -> Unit,
    onSwitchToGallery: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleEdit: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "返回",
                tint = Color(0xFFF5E9D6),
                modifier = Modifier.size(22.dp),
            )
        }

        // 古籍朱红印章微徽标
        Box(
            Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(sealAccent)
                .border(0.6.dp, Color(0x55FFF0D8), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when (domain) {
                    ReadingDomain.Novel -> "阁"
                    ReadingDomain.Comic -> "漫"
                    ReadingDomain.Audio -> "声"
                },
                color = Color(0xFFFFF6EB),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                maxLines = 1,
                softWrap = false,
            )
        }

        Spacer(Modifier.width(10.dp))

        // 「书架 | 画廊」切换（严格单行不折行）
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0x2A000000))
                .border(0.6.dp, Color(0x36F5E4CC), RoundedCornerShape(50))
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x38F6DFBE))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "书架",
                    color = Color(0xFFFFF5E6),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onSwitchToGallery)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "画廊",
                    color = Color(0xFFCBB69B),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        Spacer(Modifier.weight(1f))

        if (hasEnoughForSearch) {
            IconButton(onClick = onToggleSearch, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = "查找藏书",
                    tint = Color(0xFFF3E4CE),
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        if (count > 0) {
            Box(
                Modifier
                    .padding(start = 4.dp, end = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (editing) sealAccent else Color(0x28F5E4CC))
                    .border(0.6.dp, Color(0x3DF5E4CC), RoundedCornerShape(50))
                    .clickable(onClick = onToggleEdit)
                    .padding(horizontal = 13.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (editing) "完成" else "管理",
                    color = Color(0xFFFFF5E6),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** 展厅墙面书卷刻度尺：呈现藏书总数与当前定位刻度，致敬博物馆展陈氛围 */
@Composable
private fun MuseumShelfRuler(
    title: String,
    currentIndex: Int,
    total: Int,
    sealAccent: Color,
    compact: Boolean,
    onPickIndex: (Int) -> Unit,
) {
    Column(
        Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = if (compact) 2.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(4.dp).clip(CircleShape).background(sealAccent))
            Text(
                text = "$title  ·  典藏 $total 卷",
                color = Color(0xFFE6D2B5),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.8.sp,
                maxLines = 1,
            )
            Text(
                text = "(${currentIndex + 1}/$total)",
                color = Color(0xFFBFA688),
                fontSize = 11.sp,
                maxLines = 1,
            )
        }

        Spacer(Modifier.height(if (compact) 6.dp else 10.dp))

        // 精细横向游标刻度线（支持直接点按快速跳转）
        val visibleTicks = total.coerceIn(1, 24)
        Box(
            Modifier
                .fillMaxWidth()
                .height(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(0.7.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Color(0x55E9D3B0), Color(0x55E9D3B0), Color.Transparent),
                        ),
                    ),
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (t in 0 until visibleTicks) {
                    val mappedIdx = if (visibleTicks == 1) 0
                    else (t * (total - 1).toFloat() / (visibleTicks - 1)).toInt().coerceIn(0, total - 1)
                    val active = mappedIdx == currentIndex
                    Box(
                        Modifier
                            .size(width = if (active) 10.dp else 8.dp, height = 16.dp)
                            .clickable { onPickIndex(mappedIdx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .width(if (active) 2.5.dp else 1.dp)
                                .height(if (active) 12.dp else 5.dp)
                                .clip(CircleShape)
                                .background(if (active) Color(0xFFF3C68F) else Color(0x66D5BCA0)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WoodenSearchBar(
    query: String,
    accent: Color,
    onQueryChange: (String) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0x381C110B))
            .border(0.6.dp, Color(0x3CF5E4CC), RoundedCornerShape(50))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = Color(0xFFCBB69B), modifier = Modifier.size(16.dp))
        Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text("在书架中按书名或作者检索…", fontSize = 12.5.sp, color = Color(0xFFB59E84))
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                cursorBrush = SolidColor(accent),
                textStyle = TextStyle(color = Color(0xFFFFF5E6), fontSize = 13.sp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "清空",
                tint = Color(0xFFD9C3A8),
                modifier = Modifier.size(16.dp).clip(CircleShape).clickable { onQueryChange("") },
            )
        }
    }
}

/**
 * 单册立体典藏书本：
 * - 书脊态：柔化布艺质感底纹（避免杂乱封面大字喧宾夺主）+ 3D 圆柱高光暗部 + 上下立体凸筋 + 宣纸双框竖排题签
 * - 展卷态：稳健贴合木台面（零歪斜悬空）、微 3D 侧透视、左侧装订槽、右侧厚实纸页书口、顶缘精致燕尾丝带书签
 */
@Composable
private fun BookshelfVolumeItem(
    item: ReadingItem,
    domain: ReadingDomain,
    selected: Boolean,
    editing: Boolean,
    bookHeight: Dp,
    spineWidth: Dp,
    openWidth: Dp,
    sealAccent: Color,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val animWidth by animateDpAsState(
        targetValue = if (selected) openWidth else spineWidth,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
        label = "bookW",
    )
    val animRotY by animateFloatAsState(
        targetValue = if (selected) -5f else 0f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
        label = "bookRotY",
    )

    val title = readableName(item.name, "无题")
    val hasCover = item.cover.isNotBlank() && !ReadingCoverPlaceholder.isPlaceholder(item.cover)
    val clothPalette = remember(item.id) { bookClothPalette(item.id) }
    val shape = RoundedCornerShape(
        topStart = if (selected) 4.dp else 3.dp,
        topEnd = if (selected) 7.dp else 3.dp,
        bottomStart = 2.dp,
        bottomEnd = if (selected) 5.dp else 2.dp,
    )

    Box(
        modifier = Modifier
            .width(animWidth)
            .height(bookHeight)
            .graphicsLayer {
                rotationY = animRotY
                cameraDistance = 18f * density
                shadowElevation = if (selected) 28f else 10f
                this.shape = shape
                clip = false
            }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(clothPalette.first, clothPalette.second)))
            .clickable(onClick = onClick),
    ) {
        if (selected) {
            // ================= 展卷态：完整立体精装书封 =================
            if (hasCover) {
                AsyncImage(
                    model = rememberPicModel(item.cover),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().padding(end = 4.dp),
                )
            } else {
                OpenFallbackCover(title = title, author = item.author, cloth = clothPalette)
            }

            // 左侧精装书脊装订压槽 + 纸面自然微光
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(end = 4.dp)
                    .background(
                        Brush.horizontalGradient(
                            0.00f to Color(0x70000000),
                            0.04f to Color(0x22FFFFFF),
                            0.07f to Color(0x32000000),
                            0.11f to Color.Transparent,
                            0.94f to Color.Transparent,
                            1.00f to Color(0x28000000),
                        ),
                    ),
            )

            // 右边缘立体书口纸页厚叠层（4.5dp 象牙白纸页纹理）
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(4.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFFB5A38C),
                                Color(0xFFF4EBDC),
                                Color(0xFFE3D5BF),
                                Color(0xFFF6EFE1),
                                Color(0xFFCBB9A1),
                            ),
                        ),
                    ),
            )

            // 书封极细质感描边
            Box(Modifier.fillMaxSize().border(0.7.dp, Color(0x45FFF3DE), shape))

            // 顶缘垂坠燕尾丝带书签（小巧克制，绝不压盖封面人物主视觉）
            if (!editing) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 15.dp)
                        .width(20.dp)
                        .height(44.dp)
                        .shadow(4.dp, RibbonBookmarkShape)
                        .clip(RibbonBookmarkShape)
                        .background(Brush.verticalGradient(listOf(sealAccent, sealAccent.copy(alpha = 0.88f)))),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Text(
                        text = when (domain) {
                            ReadingDomain.Novel -> "展\n卷"
                            ReadingDomain.Comic -> "追\n漫"
                            ReadingDomain.Audio -> "聆\n听"
                        },
                        modifier = Modifier.padding(top = 5.dp),
                        color = Color(0xFFFFF5E8),
                        fontSize = 9.5.sp,
                        lineHeight = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (editing) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .shadow(5.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFFD93829))
                        .clickable(onClick = onRemove),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, "移出书架", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        } else {
            // ================= 书脊态：典藏布面 3D 圆柱书脊 + 宣纸竖排题签 =================
            if (hasCover) {
                val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.fillMaxSize().blur(6.dp)
                } else {
                    Modifier.fillMaxSize()
                }
                AsyncImage(
                    model = rememberPicModel(item.cover),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = blurMod.graphicsLayer { alpha = 0.42f },
                )
            }

            // 书布融合压色层（统一雅致织布色调，让竖排题签极其清爽突出）
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to clothPalette.first.copy(alpha = 0.56f),
                            0.5f to clothPalette.first.copy(alpha = 0.48f),
                            1.0f to clothPalette.second.copy(alpha = 0.78f),
                        ),
                    ),
            )

            // 真实 3D 圆柱弧面明暗光影（左缝暗 -> 高光圆脊 -> 柔过渡 -> 右缝深影）
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.00f to Color(0x90000000),
                            0.12f to Color(0x22000000),
                            0.28f to Color(0x32FFF6E8),
                            0.52f to Color.Transparent,
                            0.84f to Color(0x3A000000),
                            1.00f to Color(0x8A000000),
                        ),
                    ),
            )

            // 精装书脊上下凸筋（Book Spine Raised Bands：一亮一暗双线营造实体浮雕筋骨）
            SpineRaisedBand(Modifier.align(Alignment.TopCenter).padding(top = 12.dp))
            SpineRaisedBand(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp))

            // 宣纸双框竖排题签条（自带轻柔投影，每本书名皆如宣纸手拓般清晰优雅）
            val verticalChars = remember(title) { formatVerticalTitle(title, maxChars = 7) }
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 26.dp, bottom = 42.dp)
                    .width((spineWidth - 15.dp).coerceIn(26.dp, 34.dp))
                    .shadow(3.dp, RoundedCornerShape(2.dp))
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xF6F7EFE2))
                    .border(0.7.dp, Color(0xFFB39B7E), RoundedCornerShape(2.dp))
                    .padding(2.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .border(0.5.dp, Color(0x998C755A), RoundedCornerShape(1.dp))
                        .padding(horizontal = 2.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = verticalChars,
                        color = Color(0xFF221912),
                        fontSize = 11.5.sp,
                        lineHeight = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // 书脊底部典藏朱红小方印
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp)
                    .size(13.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(sealAccent.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .border(0.7.dp, Color(0xD8FFF3DF), RoundedCornerShape(1.dp)),
                )
            }
        }
    }
}

/** 实体精装书脊浮雕凸筋（顶高光 + 底暗槽） */
@Composable
private fun SpineRaisedBand(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x5CEAD5B4)))
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(Color(0x45000000)))
    }
}

@Composable
private fun OpenFallbackCover(title: String, author: String, cloth: Pair<Color, Color>) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(end = 4.dp)
            .background(Brush.linearGradient(listOf(cloth.first, cloth.second)))
            .padding(14.dp),
    ) {
        Column(
            Modifier
                .align(Alignment.TopStart)
                .padding(start = 6.dp, top = 6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xF2F6EDE0))
                .border(0.8.dp, Color(0xFF9F886C), RoundedCornerShape(3.dp))
                .padding(horizontal = 9.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = formatVerticalTitle(title, maxChars = 7),
                color = Color(0xFF211811),
                fontSize = 14.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center,
            )
        }
        if (author.isNotBlank()) {
            Text(
                text = author,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 4.dp),
                color = Color(0xFFE9D8BF),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 3D 透视实木书架层板：
 * 1. 承书台面景深平面（受顶光斜照，书底压出真实接触深影）
 * 2. 倒角高光棱边（聚光中心泛出细腻暖金木光）
 * 3. 雕纹实木前立面 + 下方深沉落墙建筑投影
 */
@Composable
private fun WoodenShelfLedge(modifier: Modifier = Modifier) {
    Column(modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(26.dp),
        ) {
            val topPlaneH = size.height * 0.44f
            // 1. 实木台面顶视景深面（后暗前亮，模拟顶灯打在木台上的层次）
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFF311E13),
                    0.35f to Color(0xFF6B4C35),
                    1.0f to Color(0xFF8F694B),
                    startY = 0f,
                    endY = topPlaneH,
                ),
                topLeft = Offset.Zero,
                size = androidx.compose.ui.geometry.Size(size.width, topPlaneH),
            )
            // 书本紧贴台面后缘的真实接触压影
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0x99120A05), Color.Transparent),
                    startY = 0f,
                    endY = topPlaneH * 0.72f,
                ),
                topLeft = Offset.Zero,
                size = androidx.compose.ui.geometry.Size(size.width, topPlaneH * 0.72f),
            )

            // 2. 实木层板前立面（深胡桃木厚板）
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFF7B573C),
                    0.35f to Color(0xFF563B28),
                    0.85f to Color(0xFF3E291B),
                    1.0f to Color(0xFF2A1B11),
                    startY = topPlaneH,
                    endY = size.height,
                ),
                topLeft = Offset(0f, topPlaneH),
                size = androidx.compose.ui.geometry.Size(size.width, size.height - topPlaneH),
            )

            // 3. 细腻水平实木纹理线
            val grain = Color(0x22170D07)
            for (i in 1..3) {
                val y = topPlaneH + (size.height - topPlaneH) * (i * 0.25f)
                drawLine(grain, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.2f)
            }

            // 4. 台面前沿倒角高光棱线（中央聚光最亮，两侧柔和消隐）
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color(0x18FFE8C8), Color(0x88FFE7C4), Color(0x18FFE8C8)),
                ),
                start = Offset(0f, topPlaneH),
                end = Offset(size.width, topPlaneH),
                strokeWidth = 1.8f,
            )
        }
        // 层板下方深沉落墙投影
        Box(
            Modifier
                .fillMaxWidth()
                .height(20.dp)
                .background(Brush.verticalGradient(listOf(Color(0x78100804), Color(0x18100804), Color.Transparent))),
        )
    }
}

/** 底部展台铭牌：展示当前展卷书名、作者与进度、左右翻选按钮与「展卷阅读」行动按钮 */
@Composable
private fun SelectedBookPlinth(
    item: ReadingItem,
    index: Int,
    total: Int,
    hint: String?,
    domain: ReadingDomain,
    sealAccent: Color,
    wide: Boolean,
    editing: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
) {
    val title = readableName(item.name, "未命名")
    val hasPrev = index > 0
    val hasNext = index < total - 1
    val metaLine = listOfNotNull(
        item.author.takeIf { it.isNotBlank() },
        hint?.takeIf { it.isNotBlank() } ?: item.remarks.takeIf { it.isNotBlank() },
    ).joinToString("  ·  ")
    val ctaLabel = when (domain) {
        ReadingDomain.Novel -> "展卷阅读"
        ReadingDomain.Comic -> "继续追漫"
        ReadingDomain.Audio -> "开始收听"
    }

    Column(
        Modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = if (wide) 0.dp else 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ShelfArrowButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                description = "上一卷",
                enabled = hasPrev,
                onClick = onPrev,
            )

            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    color = Color(0xFFFFF6E8),
                    fontSize = if (wide) 19.sp else 21.sp,
                    lineHeight = if (wide) 24.sp else 27.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (metaLine.isNotBlank()) {
                    Text(
                        text = metaLine,
                        modifier = Modifier.padding(top = 5.dp),
                        color = Color(0xFFD9C3A6),
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            ShelfArrowButton(
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                description = "下一卷",
                enabled = hasNext,
                onClick = onNext,
            )
        }

        Spacer(Modifier.height(if (wide) 8.dp else 16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                Modifier
                    .shadow(8.dp, RoundedCornerShape(50), ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            listOf(sealAccent, sealAccent.copy(red = (sealAccent.red * 0.84f).coerceIn(0f, 1f))),
                        ),
                    )
                    .border(0.7.dp, Color(0x66FFF2DC), RoundedCornerShape(50))
                    .clickable(onClick = onOpen)
                    .padding(horizontal = 24.dp, vertical = if (wide) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = ctaLabel,
                    color = Color(0xFFFFF8EE),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false,
                )
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Color(0xFFFFF2DC),
                    modifier = Modifier.size(15.dp),
                )
            }

            if (editing) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x45D93829))
                        .border(0.7.dp, Color(0x88FF7B70), RoundedCornerShape(50))
                        .clickable(onClick = onRemove)
                        .padding(horizontal = 14.dp, vertical = if (wide) 8.dp else 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, null, tint = Color(0xFFFFCFC9), modifier = Modifier.size(16.dp))
                        Text("移出", color = Color(0xFFFFE5E1), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        if (!wide) {
            Text(
                text = "轻点书脊展卷  ·  再点封面直达",
                modifier = Modifier.padding(top = 12.dp),
                color = Color(0xFFA88F73),
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun ShelfArrowButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(if (enabled) 0x22FFF3E0 else 0x0CFFF3E0))
            .border(0.7.dp, Color(if (enabled) 0x45F3DCBF else 0x1CF3DCBF), RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color(0xFFF5E6D0).copy(alpha = if (enabled) 0.92f else 0.28f),
            modifier = Modifier.size(18.dp),
        )
    }
}

private fun deterministicHeightFactor(key: String): Float {
    val bucket = abs(key.hashCode()) % 5
    return when (bucket) {
        0 -> 1.00f
        1 -> 0.94f
        2 -> 0.97f
        3 -> 0.90f
        else -> 0.96f
    }
}

private fun deterministicSpineWidth(key: String, wide: Boolean): Dp {
    val base = if (wide) 44 else 48
    val delta = abs(key.hashCode() / 7) % 4
    return (base + delta * 3).dp
}

private fun formatVerticalTitle(title: String, maxChars: Int): String {
    val clean = title.trim().replace(Regex("\\s+"), "")
    if (clean.isEmpty()) return "无\n题"
    val clipped = if (clean.length > maxChars) clean.take(maxChars - 1) + "…" else clean
    return clipped.toCharArray().joinToString("\n")
}

private fun bookClothPalette(key: String): Pair<Color, Color> {
    val palettes = listOf(
        Color(0xFF3E4E5E) to Color(0xFF222C38), // 黛蓝
        Color(0xFF6B3C33) to Color(0xFF3D1F1A), // 绛红
        Color(0xFF4C5E4A) to Color(0xFF2B3829), // 竹青
        Color(0xFF6E5B3D) to Color(0xFF3F321F), // 檀褐
        Color(0xFF4D4258) to Color(0xFF2B2333), // 紫檀
        Color(0xFF2D3338) to Color(0xFF171A1D), // 墨黑
        Color(0xFF7A6A4E) to Color(0xFF493E2B), // 绢黄
        Color(0xFF3A5A5C) to Color(0xFF1E3335), // 苍碧
    )
    return palettes[abs(key.hashCode()) % palettes.size]
}
