package com.dragondiary.app.ui.art

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.dragondiary.app.data.DiaryEntry
import com.dragondiary.app.data.DragonColor
import com.dragondiary.app.data.DragonEmotion
import com.dragondiary.app.data.Mood
import com.dragondiary.app.data.Room
import com.dragondiary.app.ui.theme.DiaryTheme
import java.time.LocalDate

/**
 * 그림 자리(드래곤/배경/삽화)와 실제 이미지 파일을 잇는 곳.
 *
 * 화면은 "어떤 그림이 필요한지"([ArtRequest])만 말하고,
 * 어떤 파일을 고를지는 [DiaryArt.dragonFor] / [DiaryArt.background] 가 정한다.
 * 이미지 파일이 없으면 화면별 플레이스홀더가 그 자리를 채운다.
 *
 * 파일을 추가하는 방법 (코드 수정 없이 반영됨):
 *   app/src/main/res/drawable-nodpi/ 에 아래 이름으로 PNG 또는 WebP 를 넣는다.
 *   - 드래곤:  dragon_<감정키>_<체색>.webp  > dragon_<감정키>.webp  > dragon_default.webp
 *             감정키는 [DragonEmotion.resKey] (예: dragon_joy.webp, dragon_pride_violet.webp)
 *   - 배경:    bg_<자리>_<night|day>.webp  > bg_<자리>.webp
 *             자리 이름은 [ArtPlace.key] (예: bg_today_scene_night.webp)
 *   - 날짜별:  dragon_<yyyyMMdd>.webp 가 있으면 그날은 그 그림이 가장 먼저 쓰인다.
 */
data class ArtRequest(val candidates: List<String>)

/** 한 장면에 필요한 그림들. [room]·[emotion]은 화면 문구(예: '아늑한 침실 · 평온함')에 쓴다. */
data class SceneRequest(
  val story: ArtRequest?,
  val room: Room,
  val roomArt: ArtRequest,
  val emotion: DragonEmotion,
  val dragon: ArtRequest,
)

/** 설정의 바탕 체색. 앱 최상단에서 넣어주어 목록 썸네일까지 같은 아기 용을 쓴다. */
val LocalDragonColor = staticCompositionLocalOf { DragonColor.Amber }

@Composable
fun entryScene(entry: DiaryEntry): SceneRequest = DiaryArt.sceneFor(entry, LocalDragonColor.current)

/** 화면 안의 그림 자리. 비율은 Stitch 원본 표기 그대로. */
enum class ArtPlace(val key: String, val ratio: Float) {
  /** 홈 '오늘 밤 기록' 16:10 삽화 (_1, _5) */
  TodayScene("today_scene", 16f / 10f),
  /** 목록 썸네일 1:1 (_1, _5, _8) */
  Thumbnail("thumb", 1f),
  /** 동화 읽기 완성 삽화 3:4 (_3) */
  StoryScene("story_scene", 3f / 4f),
  /** 동화 생성 캔버스 3:4 (_9) */
  StudioCanvas("studio_canvas", 3f / 4f),
  /** 일기 작성 하단 수채화 배너 (_2, _4) */
  WriteBanner("write_banner", 4f),
}

object DiaryArt {
  fun dragonFor(mood: Mood?, color: DragonColor, date: LocalDate): ArtRequest {
    val emotion: DragonEmotion? = mood?.dragon
    val day = "%04d%02d%02d".format(date.year, date.monthValue, date.dayOfMonth)
    return ArtRequest(
      buildList {
        add("dragon_$day")
        if (emotion != null) {
          add("dragon_${emotion.resKey}_${color.name.lowercase()}")
          add("dragon_${emotion.resKey}")
        }
        add("dragon_default_${color.name.lowercase()}")
        add("dragon_default")
        // 기본 그림이 따로 없으면 '평온함' 아기 용
        add("dragon_${DragonEmotion.Calm.resKey}")
      },
    )
  }

  fun background(place: ArtPlace, isDark: Boolean): ArtRequest = ArtRequest(
    listOf("bg_${place.key}_${if (isDark) "night" else "day"}", "bg_${place.key}"),
  )

  /** 기록별 삽화. 생성 기능이 붙기 전에는 항상 비어 있다. */
  fun storyFor(entryId: Long): ArtRequest = ArtRequest(listOf("story_$entryId"))

  /** 이야기 조각(태그) → 방. 먼저 고른 조각이 우선한다. */
  private val roomByTag = mapOf(
    "tea" to Room.Cafe, "friend" to Room.Cafe,
    "book" to Room.Library, "stars" to Room.Library,
    "meal" to Room.Kitchen,
    "nap" to Room.Bedroom, "rain" to Room.Bedroom,
    "work" to Room.Desk, "praise" to Room.Desk,
    "alone" to Room.Bath,
    "room" to Room.LivingRoom, "walk" to Room.LivingRoom, "breeze" to Room.LivingRoom,
  )

  /** 맞는 조각이 없을 때 기분으로 고르는 방 */
  private fun roomByMood(mood: Mood?): Room = when (mood) {
    Mood.Healing -> Room.Bedroom
    Mood.Proud -> Room.Desk
    Mood.Thoughtful -> Room.Library
    Mood.Tired -> Room.Bath
    Mood.Excited -> Room.Cafe
    null -> Room.Library
  }

  fun roomFor(mood: Mood?, tags: Collection<String>): Room =
    tags.firstNotNullOfOrNull { roomByTag[it] } ?: roomByMood(mood)

  /** 방 + 아기 용 장면. 기록별 삽화(story_<id>)가 있으면 그것이 먼저다. */
  fun sceneFor(mood: Mood?, tags: Collection<String>, color: DragonColor, date: LocalDate, entryId: Long? = null): SceneRequest {
    val room = roomFor(mood, tags)
    return SceneRequest(
      story = entryId?.let(::storyFor),
      room = room,
      roomArt = ArtRequest(listOf("room_${room.resKey}")),
      emotion = mood?.dragon ?: DragonEmotion.Calm,
      dragon = dragonFor(mood, color, date),
    )
  }

  fun sceneFor(entry: DiaryEntry, color: DragonColor): SceneRequest =
    sceneFor(entry.mood, entry.tags, color, entry.date, entry.id)

  private val cache = HashMap<String, Int>()

  @SuppressLint("DiscouragedApi") // 파일만 넣으면 바로 반영되도록 이름으로 찾는다
  fun resolve(context: Context, request: ArtRequest): Int {
    for (name in request.candidates) {
      val id = cache.getOrPut(name) {
        context.resources.getIdentifier(name, "drawable", context.packageName)
      }
      if (id != 0) return id
    }
    return 0
  }
}

/**
 * 그림 자리 하나. 이미지가 있으면 꽉 채워 그리고, 없으면 [placeholder] 를 그린다.
 * 실제 에셋을 넣은 뒤에는 플레이스홀더가 자동으로 사라진다.
 */
@Composable
fun ArtFrame(
  request: ArtRequest,
  modifier: Modifier = Modifier,
  contentDescription: String? = null,
  placeholder: @Composable BoxScope.() -> Unit,
) {
  val context = LocalContext.current
  val resId = remember(request) { DiaryArt.resolve(context, request) }
  Box(modifier) {
    if (resId != 0) {
      Image(
        painter = painterResource(resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      placeholder()
    }
  }
}

/**
 * 장면 자리. 기록별 삽화가 있으면 그것을, 없으면 방 배경 위에 감정별 아기 용을 올려 그린다.
 * 방 그림도 없으면 [placeholder].
 *
 * @param dragonHeight 자리 높이 대비 아기 용 높이 (0~1)
 * @param dragonBias 아기 용 가로 위치 (-1 왼쪽, 0 가운데, 1 오른쪽)
 * @param dragonVBias 아기 용 세로 위치 (1 이면 바닥에 붙음, 작을수록 위로 — 방바닥 위에 앉히는 용도)
 */
@Composable
fun SceneFrame(
  scene: SceneRequest,
  modifier: Modifier = Modifier,
  dragonHeight: Float = 0.45f,
  dragonBias: Float = 0f,
  dragonVBias: Float = 1f,
  placeholder: @Composable BoxScope.() -> Unit,
) {
  val context = LocalContext.current
  val storyId = remember(scene) { scene.story?.let { DiaryArt.resolve(context, it) } ?: 0 }
  val roomId = remember(scene) { DiaryArt.resolve(context, scene.roomArt) }
  val dragonId = remember(scene) { DiaryArt.resolve(context, scene.dragon) }
  val c = DiaryTheme.colors
  Box(modifier) {
    when {
      storyId != 0 -> Image(painterResource(storyId), "동화 삽화", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
      roomId != 0 -> {
        Image(painterResource(roomId), scene.room.korean, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        // 밤 테마에서는 낮 그림을 살짝 어둡게
        if (c.isDark) Box(Modifier.fillMaxSize().background(c.background.copy(alpha = 0.22f)))
        if (dragonId != 0) {
          Image(
            painterResource(dragonId),
            "${scene.emotion.korean} 아기 용",
            Modifier.align(BiasAlignment(dragonBias, dragonVBias)).fillMaxHeight(dragonHeight).aspectRatio(1f),
            contentScale = ContentScale.Fit,
          )
        }
      }
      else -> placeholder()
    }
  }
}
