package com.lollifin.app.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.File

@Serializable
data class GitHubReleaseAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
    @SerialName("content_type") val contentType: String? = null
)

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val assets: List<GitHubReleaseAssetDto> = emptyList()
)

@Serializable
data class GitHubCommitterDto(
    val date: String? = null
)

@Serializable
data class GitHubCommitDetailsDto(
    val message: String? = null,
    val committer: GitHubCommitterDto? = null
)

@Serializable
data class GitHubBranchCommitDto(
    val sha: String = "",
    val commit: GitHubCommitDetailsDto? = null,
    @SerialName("html_url") val htmlUrl: String? = null
)

@Serializable
data class GitHubBranchDto(
    val name: String = "",
    val commit: GitHubBranchCommitDto = GitHubBranchCommitDto()
)

data class AppVersionInfo(
    val versionName: String,
    val versionCode: Long
)

sealed class AppUpdateCheckResult {
    data class UpToDate(
        val currentVersion: AppVersionInfo,
        val latestReleaseTag: String? = null,
        val branchShaShort: String? = null,
        val branchCommitDate: String? = null,
        val branchCommitMessage: String? = null,
        val repoUrl: String = GitHubUpdateChecker.GITHUB_REPO_URL
    ) : AppUpdateCheckResult()

    data class UpdateAvailable(
        val currentVersion: AppVersionInfo,
        val latestVersionName: String,
        val latestVersionCode: Long? = null,
        val title: String,
        val notes: String,
        val pageUrl: String,
        val apkDownloadUrl: String? = null,
        val apkSizeBytes: Long? = null,
        val publishedAt: String? = null,
        val sourceLabel: String
    ) : AppUpdateCheckResult()
}

class GitHubUpdateChecker(private val httpClient: HttpClient) {

    companion object {
        const val GITHUB_OWNER = "Greninja1567"
        const val GITHUB_REPO = "Lollifin"
        const val GITHUB_BRANCH = "Development"
        const val GITHUB_REPO_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"
        const val GITHUB_BRANCH_URL = "$GITHUB_REPO_URL/tree/$GITHUB_BRANCH"
        const val GITHUB_RELEASES_URL = "$GITHUB_REPO_URL/releases"
        private const val API_RELEASES_URL = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=5"
        private const val API_BRANCH_URL = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/branches/$GITHUB_BRANCH"
        private const val RAW_GRADLE_URL = "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/$GITHUB_BRANCH/app/build.gradle.kts"

        fun getInstalledVersion(context: Context): AppVersionInfo {
            return try {
                val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                val vName = pInfo.versionName?.takeIf { it.isNotBlank() } ?: "1.0.0"
                val vCode = PackageInfoCompat.getLongVersionCode(pInfo)
                AppVersionInfo(versionName = vName, versionCode = vCode)
            } catch (_: Exception) {
                AppVersionInfo(versionName = "1.0.0", versionCode = 1L)
            }
        }

        /**
         * Compara etiquetas/versiones semánticas (ej. "v1.0.2" vs "1.0.0").
         */
        fun isNewerVersion(candidate: String, current: String): Boolean {
            val candParts = parseVersionParts(candidate)
            val currParts = parseVersionParts(current)
            if (candParts.isEmpty() || currParts.isEmpty()) {
                val cleanCand = candidate.trim().removePrefix("v").removePrefix("V")
                val cleanCurr = current.trim().removePrefix("v").removePrefix("V")
                return cleanCand.isNotEmpty() && cleanCand != cleanCurr
            }
            val maxLen = maxOf(candParts.size, currParts.size)
            for (i in 0 until maxLen) {
                val c = candParts.getOrElse(i) { 0 }
                val cur = currParts.getOrElse(i) { 0 }
                if (c != cur) return c > cur
            }
            return false
        }

        private fun parseVersionParts(version: String): List<Int> {
            val normalized = version.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
            if (normalized.isEmpty()) return emptyList()
            return normalized.split('.').mapNotNull { part ->
                part.filter { it.isDigit() }.toIntOrNull()
            }
        }
    }

    suspend fun checkForUpdates(context: Context): Result<AppUpdateCheckResult> = withContext(Dispatchers.IO) {
        runCatching {
            val installed = getInstalledVersion(context)

            // 1. Consultar Releases de GitHub (soporta estable y pre-release)
            val releasesResponse = httpClient.get(API_RELEASES_URL) {
                header("Accept", "application/vnd.github+json")
                header("User-Agent", "Lollifin-Android/${installed.versionName}")
            }

            if (releasesResponse.status.value == 403 || releasesResponse.status.value == 429) {
                throw Exception("Límite de consultas de GitHub alcanzado temporalmente. Intenta de nuevo en unos minutos.")
            }

            val releases: List<GitHubReleaseDto> = if (releasesResponse.status.isSuccess()) {
                releasesResponse.body<List<GitHubReleaseDto>>().filterNot { it.draft }
            } else {
                emptyList()
            }

            val preferredRelease = releases.firstOrNull { !it.prerelease } ?: releases.firstOrNull()
            if (preferredRelease != null && isNewerVersion(preferredRelease.tagName, installed.versionName)) {
                val apkAsset = preferredRelease.assets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true) && it.name.contains("release", ignoreCase = true)
                } ?: preferredRelease.assets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true)
                }

                return@runCatching AppUpdateCheckResult.UpdateAvailable(
                    currentVersion = installed,
                    latestVersionName = preferredRelease.tagName,
                    title = preferredRelease.name?.takeIf { it.isNotBlank() } ?: "Versión ${preferredRelease.tagName}",
                    notes = preferredRelease.body?.takeIf { it.isNotBlank() }
                        ?: "Nueva versión publicada en GitHub Releases.",
                    pageUrl = preferredRelease.htmlUrl.ifBlank { GITHUB_RELEASES_URL },
                    apkDownloadUrl = apkAsset?.browserDownloadUrl?.takeIf { it.isNotBlank() },
                    apkSizeBytes = apkAsset?.size?.takeIf { it > 0L },
                    publishedAt = preferredRelease.publishedAt,
                    sourceLabel = if (preferredRelease.prerelease) "Pre-release de GitHub" else "GitHub Releases"
                )
            }

            // 2. Verificar la rama Development en GitHub
            val branchResponse = httpClient.get(API_BRANCH_URL) {
                header("Accept", "application/vnd.github+json")
                header("User-Agent", "Lollifin-Android/${installed.versionName}")
            }
            if (!branchResponse.status.isSuccess() && !releasesResponse.status.isSuccess()) {
                throw Exception("No se pudo conectar con GitHub (HTTP ${branchResponse.status.value}).")
            }

            val branchDto: GitHubBranchDto? = if (branchResponse.status.isSuccess()) {
                runCatching { branchResponse.body<GitHubBranchDto>() }.getOrNull()
            } else {
                null
            }

            // Consultar app/build.gradle.kts en Development para comparar versionCode / versionName
            val rawGradleResponse = runCatching {
                httpClient.get(RAW_GRADLE_URL) {
                    header("User-Agent", "Lollifin-Android/${installed.versionName}")
                }
            }.getOrNull()

            if (rawGradleResponse != null && rawGradleResponse.status.isSuccess()) {
                val gradleText = rawGradleResponse.bodyAsText()
                val remoteCode = Regex("""versionCode\s*=\s*(\d+)""")
                    .find(gradleText)?.groupValues?.getOrNull(1)?.toLongOrNull()
                val remoteName = Regex("""versionName\s*=\s*"([^"]+)"""")
                    .find(gradleText)?.groupValues?.getOrNull(1)

                val codeNewer = remoteCode != null && remoteCode > installed.versionCode
                val nameNewer = remoteName != null && isNewerVersion(remoteName, installed.versionName)

                if (codeNewer || nameNewer) {
                    val commitMsg = branchDto?.commit?.commit?.message?.lineSequence()?.firstOrNull()?.trim()
                    val shaShort = branchDto?.commit?.sha?.take(7)
                    val notes = buildString {
                        append("Se detectó una versión más reciente en la rama $GITHUB_BRANCH.")
                        if (!shaShort.isNullOrBlank()) append("\nCommit: $shaShort")
                        if (!commitMsg.isNullOrBlank()) append("\n$commitMsg")
                    }
                    return@runCatching AppUpdateCheckResult.UpdateAvailable(
                        currentVersion = installed,
                        latestVersionName = remoteName ?: "Compilación ${remoteCode ?: ""}",
                        latestVersionCode = remoteCode,
                        title = "Actualización en rama $GITHUB_BRANCH",
                        notes = notes,
                        pageUrl = GITHUB_BRANCH_URL,
                        apkDownloadUrl = null,
                        publishedAt = branchDto?.commit?.commit?.committer?.date,
                        sourceLabel = "Rama $GITHUB_BRANCH"
                    )
                }
            }

            AppUpdateCheckResult.UpToDate(
                currentVersion = installed,
                latestReleaseTag = preferredRelease?.tagName?.takeIf { it.isNotBlank() },
                branchShaShort = branchDto?.commit?.sha?.take(7)?.takeIf { it.isNotBlank() },
                branchCommitDate = branchDto?.commit?.commit?.committer?.date,
                branchCommitMessage = branchDto?.commit?.commit?.message?.lineSequence()?.firstOrNull()?.trim(),
                repoUrl = GITHUB_REPO_URL
            )
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "lollifin-update.apk")
            if (outFile.exists()) outFile.delete()

            httpClient.prepareGet(downloadUrl) {
                header("User-Agent", "Lollifin-Android")
            }.execute { response ->
                if (!response.status.isSuccess()) {
                    throw Exception("Error al descargar el APK (HTTP ${response.status.value})")
                }
                val totalBytes = response.contentLength() ?: -1L
                val channel = response.bodyAsChannel()
                val buffer = ByteArray(16 * 1024)
                var downloaded = 0L

                outFile.outputStream().use { fos ->
                    while (!channel.isClosedForRead) {
                        val read = channel.readAvailable(buffer, 0, buffer.size)
                        if (read <= 0) break
                        fos.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
                onProgress(1f)
            }
            outFile
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(permIntent)
                throw Exception("Habilita 'Instalar apps desconocidas' para Lollifin y vuelve a tocar Instalar.")
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
        }
    }

    fun openRepositoryUrl(context: Context, url: String = GITHUB_REPO_URL) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
