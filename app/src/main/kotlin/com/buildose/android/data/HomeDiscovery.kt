package com.buildose.android.data

import android.net.Uri

data class StyleCollectionItem(
  val id: String,
  val name: String,
  val description: String? = null,
  val coverImageUrl: String? = null,
  val brandName: String,
  val brandId: String? = null,
)

data class TopicItem(
  val id: String,
  val title: String,
  val slug: String,
  val axis: String,
  val coverImageUrl: String? = null,
)

data class BrandVideoItem(
  val id: String,
  val title: String,
  val videoType: String? = null,
  val youtubeUrl: String,
  val brandName: String,
) {
  val youtubeVideoId: String?
    get() {
      val uri = runCatching { Uri.parse(youtubeUrl) }.getOrNull() ?: return null
      val host = uri.host?.lowercase().orEmpty()
      if (host.contains("youtu.be")) {
        return uri.lastPathSegment?.takeIf { it.isNotBlank() }
      }
      val vParam = uri.getQueryParameter("v")
      if (!vParam.isNullOrBlank()) return vParam
      val segments = uri.pathSegments
      val idx = segments.indexOfFirst { it == "embed" || it == "shorts" }
      return if (idx >= 0 && idx + 1 < segments.size) segments[idx + 1] else null
    }

  val thumbnailUrl: String?
    get() = youtubeVideoId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
}

data class EventItem(
  val id: String,
  val title: String,
  val slug: String,
  val description: String? = null,
  val location: String? = null,
  val eventUrl: String? = null,
  val coverImageUrl: String? = null,
  val startsAtLabel: String,
)

data class CompetitionItem(
  val id: String,
  val title: String,
  val slug: String,
  val description: String? = null,
  val kind: String,
  val prize: String? = null,
  val entryUrl: String? = null,
  val coverImageUrl: String? = null,
  val closesAtLabel: String,
)

data class HomeDiscoveryData(
  val styleCollections: List<StyleCollectionItem> = emptyList(),
  val topics: List<TopicItem> = emptyList(),
  val brandVideos: List<BrandVideoItem> = emptyList(),
  val upcomingEvents: List<EventItem> = emptyList(),
  val activeCompetitions: List<CompetitionItem> = emptyList(),
)
