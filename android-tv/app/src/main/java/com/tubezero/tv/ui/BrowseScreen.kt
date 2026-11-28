package com.tubezero.tv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.FilterChip
import androidx.tv.material3.FilterChipDefaults
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.tubezero.tv.data.Video

@OptIn(ExperimentalTvMaterial3Api::class) // FilterChip
@Composable
fun BrowseScreen(vm: BrowseViewModel, onPlay: (Video) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(TzColors.Background)
            .padding(start = 48.dp, end = 48.dp, top = 27.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("TubeZero", color = TzColors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(32.dp))
            SearchField(
                value = vm.query,
                onValueChange = { vm.query = it },
                onSearch = { vm.search() },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(16.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(vm.chips) { chip ->
                FilterChip(
                    selected = chip.equals(vm.activeQuery, ignoreCase = true),
                    onClick = { vm.query = chip; vm.search(chip) },
                    colors = FilterChipDefaults.colors(
                        containerColor = TzColors.Surface,
                        contentColor = TzColors.TextPrimary,
                        selectedContainerColor = Color(0xFF3F3F3F),
                        selectedContentColor = TzColors.TextPrimary,
                        focusedContainerColor = TzColors.Focus,
                        focusedContentColor = Color.Black,
                        focusedSelectedContainerColor = TzColors.Focus,
                        focusedSelectedContentColor = Color.Black,
                    ),
                ) { Text(chip) }
            }
        }
        Spacer(Modifier.height(20.dp))

        Box(Modifier.fillMaxSize()) {
            when {
                vm.loading && vm.results.isEmpty() -> Message("Loading…")
                vm.error != null -> Message(vm.error!!)
                else -> VideoGrid(vm.results, onPlay)
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, onSearch: () -> Unit, modifier: Modifier) {
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = TzColors.TextPrimary, fontSize = 20.sp),
        cursorBrush = SolidColor(TzColors.Focus),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .clip(RoundedCornerShape(24.dp))
            .background(TzColors.Surface)
            .border(BorderStroke(2.dp, if (focused) TzColors.Focus else Color.Transparent), RoundedCornerShape(24.dp))
            .padding(horizontal = 24.dp, vertical = 12.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text("Search YouTube", color = TzColors.TextSecondary, fontSize = 20.sp)
                inner()
            }
        },
    )
}

@Composable
private fun VideoGrid(videos: List<Video>, onPlay: (Video) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
        contentPadding = PaddingValues(bottom = 48.dp, top = 8.dp),
    ) {
        items(videos, key = { it.url }) { video -> VideoCard(video, onClick = { onPlay(video) }) }
    }
}

@Composable
private fun VideoCard(video: Video, onClick: () -> Unit) {
    Column {
        Card(
            onClick = onClick,
            shape = CardDefaults.shape(RoundedCornerShape(12.dp)),
            scale = CardDefaults.scale(focusedScale = 1.04f),
            border = CardDefaults.border(
                focusedBorder = Border(BorderStroke(3.dp, TzColors.Focus), shape = RoundedCornerShape(12.dp)),
            ),
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
        ) {
            Box(Modifier.fillMaxSize().background(TzColors.Surface)) {
                AsyncImage(
                    model = video.thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                val badge = if (video.isLive) "LIVE" else video.durationLabel
                if (badge != null) {
                    Text(
                        badge,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (video.isLive) TzColors.Live else Color(0xCC000000))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            video.title,
            color = TzColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(video.meta, color = TzColors.TextSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Message(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = TzColors.TextSecondary, fontSize = 20.sp)
    }
}
