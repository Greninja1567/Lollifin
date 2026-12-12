package com.lollifin.app.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class JellyfinItem(
    @SerialName("Id") val id: String,
    @SerialName("Name") val name: String,
    @SerialName("Type") val type: String? = null,
    @SerialName("Overview") val overview: String? = null,
    @SerialName("PremiereDate") val premiereDate: String? = null,
    @SerialName("ProductionYear") val productionYear: Int? = null,
    @SerialName("RunTimeTicks") val runTimeTicks: Long? = null,
    @SerialName("UserData") val userData: UserData? = null,
    @SerialName("MediaSources") val mediaSources: List<MediaSource>? = null,
    @SerialName("SeriesName") val seriesName: String? = null,
    @SerialName("SeriesId") val seriesId: String? = null,
    @SerialName("SeasonName") val seasonName: String? = null,
    @SerialName("IndexNumber") val indexNumber: Int? = null,
    @SerialName("ParentIndexNumber") val parentIndexNumber: Int? = null,
    @SerialName("CommunityRating") val communityRating: Float? = null,
    @SerialName("ImageTags") val imageTags: Map<String, String>? = null,
    @SerialName("BackdropImageTags") val backdropImageTags: List<String>? = null,
    @SerialName("CollectionType") val collectionType: String? = null,
    @SerialName("IsFolder") val isFolder: Boolean? = null,
    @SerialName("ChildCount") val childCount: Int? = null,
    @SerialName("Genres") val genres: List<String>? = null,
    @SerialName("People") val people: List<PersonInfo>? = null,
    @SerialName("ProviderIds") val providerIds: Map<String, String>? = null,
    @SerialName("CriticRating") val criticRating: Float? = null,
    @SerialName("OfficialRating") val officialRating: String? = null,
    @SerialName("Width") val width: Int? = null,
    @SerialName("Height") val height: Int? = null,
    @SerialName("Taglines") val taglines: List<String>? = null,
    @SerialName("CurrentProgram") val currentProgram: JellyfinItem? = null,
    @SerialName("ChannelId") val channelId: String? = null,
    @SerialName("ChannelName") val channelName: String? = null,
    @SerialName("ChannelNumber") val channelNumber: String? = null,
    @SerialName("StartDate") val startDate: String? = null,
    @SerialName("EndDate") val endDate: String? = null
) {
    val durationMinutes: Long
        get() = (runTimeTicks ?: 0L) / 10_000_000L / 60L

    val playbackPositionPercent: Float
        get() {
            val total = runTimeTicks ?: return 0f
            val current = userData?.playbackPositionTicks ?: return 0f
            return if (total > 0) (current.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
        }
}

@Immutable
@Serializable
data class UserData(
    @SerialName("PlaybackPositionTicks") val playbackPositionTicks: Long? = null,
    @SerialName("PlayCount") val playCount: Int? = null,
    @SerialName("IsFavorite") val isFavorite: Boolean? = null,
    @SerialName("Played") val played: Boolean? = null,
    @SerialName("Key") val key: String? = null
)

@Immutable
@Serializable
data class MediaSource(
    @SerialName("Id") val id: String,
    @SerialName("Container") val container: String? = null,
    @SerialName("Path") val path: String? = null,
    @SerialName("MediaStreams") val mediaStreams: List<MediaStream>? = null,
    @SerialName("TranscodingUrl") val transcodingUrl: String? = null,
    @SerialName("DirectStreamUrl") val directStreamUrl: String? = null,
    @SerialName("LiveStreamId") val liveStreamId: String? = null,
    @SerialName("SupportsDirectPlay") val supportsDirectPlay: Boolean? = true
)

@Immutable
@Serializable
data class PlaybackInfoResponse(
    @SerialName("MediaSources") val mediaSources: List<MediaSource>? = null,
    @SerialName("PlaySessionId") val playSessionId: String? = null
)

@Immutable
@Serializable
data class PersonInfo(
    @SerialName("Name") val name: String,
    @SerialName("Id") val id: String? = null,
    @SerialName("Role") val role: String? = null,
    @SerialName("Type") val type: String? = null,
    @SerialName("PrimaryImageTag") val primaryImageTag: String? = null
)

@Immutable
@Serializable
data class MediaStream(
    @SerialName("Index") val index: Int,
    @SerialName("Type") val type: String, // Video, Audio, Subtitle
    @SerialName("Codec") val codec: String? = null,
    @SerialName("Language") val language: String? = null,
    @SerialName("DisplayLanguage") val displayLanguage: String? = null,
    @SerialName("DisplayTitle") val displayTitle: String? = null,
    @SerialName("IsDefault") val isDefault: Boolean? = null,
    @SerialName("IsForced") val isForced: Boolean? = null,
    @SerialName("IsExternal") val isExternal: Boolean? = null,
    @SerialName("DeliveryUrl") val deliveryUrl: String? = null,
    @SerialName("Width") val width: Int? = null,
    @SerialName("Height") val height: Int? = null,
    @SerialName("Channels") val channels: Int? = null,
    @SerialName("ChannelLayout") val channelLayout: String? = null,
    @SerialName("BitRate") val bitRate: Long? = null,
    @SerialName("SampleRate") val sampleRate: Int? = null,
    @SerialName("AspectRatio") val aspectRatio: String? = null,
    @SerialName("RealFrameRate") val realFrameRate: Float? = null,
    @SerialName("Title") val title: String? = null
)

@Serializable
data class JellyfinItemsResponse(
    @SerialName("Items") val items: List<JellyfinItem> = emptyList(),
    @SerialName("TotalRecordCount") val totalRecordCount: Int = 0
)

@Serializable
data class AuthRequest(
    @SerialName("Username") val username: String,
    @SerialName("Pw") val pw: String
)

@Serializable
data class AuthResponse(
    @SerialName("AccessToken") val accessToken: String,
    @SerialName("User") val user: UserDto,
    @SerialName("ServerId") val serverId: String? = null
)

@Immutable
@Serializable
data class UserDto(
    @SerialName("Id") val id: String,
    @SerialName("Name") val name: String,
    @SerialName("Policy") val policy: UserPolicy? = null,
    @SerialName("PrimaryImageTag") val primaryImageTag: String? = null,
    @SerialName("ServerId") val serverId: String? = null,
    @SerialName("HasPassword") val hasPassword: Boolean? = null
)

@Serializable
data class UserPolicy(
    @SerialName("IsAdministrator") val isAdministrator: Boolean = false,
    @SerialName("IsHidden") val isHidden: Boolean = false,
    @SerialName("EnableContentDeleting") val enableContentDeleting: Boolean = false,
    @SerialName("EnableSyncTranscoding") val enableSyncTranscoding: Boolean = true
)

@Serializable
data class SystemInfoFull(
    @SerialName("ServerName") val serverName: String? = null,
    @SerialName("Version") val version: String? = null,
    @SerialName("OperatingSystem") val operatingSystem: String? = null,
    @SerialName("Id") val id: String? = null,
    @SerialName("LocalAddress") val localAddress: String? = null,
    @SerialName("WanAddress") val wanAddress: String? = null,
    @SerialName("WebSocketPortNumber") val webSocketPortNumber: Int? = null,
    @SerialName("CanSelfRestart") val canSelfRestart: Boolean? = true
)

@Serializable
data class PlayerStateInfo(
    @SerialName("PositionTicks") val positionTicks: Long? = null,
    @SerialName("CanSeek") val canSeek: Boolean? = null,
    @SerialName("IsPaused") val isPaused: Boolean? = null,
    @SerialName("IsMuted") val isMuted: Boolean? = null,
    @SerialName("VolumeLevel") val volumeLevel: Int? = null,
    @SerialName("PlayMethod") val playMethod: String? = null
)

@Serializable
data class SessionInfo(
    @SerialName("Id") val id: String,
    @SerialName("UserId") val userId: String? = null,
    @SerialName("UserName") val userName: String? = null,
    @SerialName("Client") val client: String? = null,
    @SerialName("DeviceName") val deviceName: String? = null,
    @SerialName("ApplicationVersion") val applicationVersion: String? = null,
    @SerialName("NowPlayingItem") val nowPlayingItem: JellyfinItem? = null,
    @SerialName("PlayState") val playState: PlayerStateInfo? = null,
    @SerialName("SupportsRemoteControl") val supportsRemoteControl: Boolean? = null
)

@Serializable
data class ItemCounts(
    @SerialName("MovieCount") val movieCount: Int = 0,
    @SerialName("SeriesCount") val seriesCount: Int = 0,
    @SerialName("EpisodeCount") val episodeCount: Int = 0,
    @SerialName("ArtistCount") val artistCount: Int = 0,
    @SerialName("ProgramCount") val programCount: Int = 0,
    @SerialName("TrailerCount") val trailerCount: Int = 0,
    @SerialName("SongCount") val songCount: Int = 0,
    @SerialName("AlbumCount") val albumCount: Int = 0,
    @SerialName("MusicVideoCount") val musicVideoCount: Int = 0,
    @SerialName("BoxSetCount") val boxSetCount: Int = 0,
    @SerialName("BookCount") val bookCount: Int = 0,
    @SerialName("ItemCount") val itemCount: Int = 0
)

data class UserPlayStats(
    val userId: String,
    val userName: String,
    val movieCount: Int = 0,
    val episodeCount: Int = 0,
    val totalPlayed: Int = 0
)

data class ServerStatistics(
    val totalMoviesPlayed: Int = 0,
    val totalEpisodesPlayed: Int = 0,
    val mostActiveUsers: List<UserPlayStats> = emptyList(),
    val mostPlayedMovies: List<JellyfinItem> = emptyList(),
    val mostPlayedSeries: List<JellyfinItem> = emptyList()
)

@Serializable
data class PlaybackProgressRequest(
    @SerialName("ItemId") val itemId: String,
    @SerialName("PlaySessionId") val playSessionId: String,
    @SerialName("MediaSourceId") val mediaSourceId: String? = null,
    @SerialName("PositionTicks") val positionTicks: Long,
    @SerialName("IsPaused") val isPaused: Boolean,
    @SerialName("AudioStreamIndex") val audioStreamIndex: Int? = null,
    @SerialName("SubtitleStreamIndex") val subtitleStreamIndex: Int? = null
)

@Serializable
data class BrandingConfiguration(
    @SerialName("LoginDisclaimer") val loginDisclaimer: String? = null,
    @SerialName("CustomCss") val customCss: String? = null,
    @SerialName("SplashscreenEnabled") val splashscreenEnabled: Boolean? = null
)

@Serializable
data class QuickConnectResult(
    @SerialName("Code") val code: String = "",
    @SerialName("Secret") val secret: String = "",
    @SerialName("Authenticated") val authenticated: Boolean = false
)

@Serializable
data class QuickConnectAuthRequest(
    @SerialName("Secret") val secret: String
)

@Serializable
data class UpdatePasswordRequest(
    @SerialName("CurrentPw") val currentPw: String? = null,
    @SerialName("NewPw") val newPw: String? = null,
    @SerialName("ResetPassword") val resetPassword: Boolean = false
)

@Serializable
data class PublicSystemInfo(
    @SerialName("ServerName") val serverName: String? = null,
    @SerialName("Version") val version: String? = null,
    @SerialName("Id") val id: String? = null,
    @SerialName("LocalAddress") val localAddress: String? = null
)
