package com.gscotrim.mate.content.infrastructure

import com.gscotrim.mate.content.ingest.ReleaseArchive
import com.gscotrim.mate.content.ingest.ReleaseDownloader
import com.gscotrim.mate.shared.config.ContentIngestProperties
import com.gscotrim.mate.shared.exceptions.ReleaseDownloadException
import com.gscotrim.mate.shared.exceptions.ReleaseNotFoundException
import org.springframework.stereotype.Component
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Duration

@Component
class GitHubReleaseDownloader(
    private val properties: ContentIngestProperties
) : ReleaseDownloader {

    private val maxCompressedBytes: Long = properties.maxCompressedBytes

    private val client: HttpClient = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(CONNECT_TIMEOUT)
        .build()

    override fun download(version: String): ReleaseArchive {
        val uri = URI.create(
            "$GITHUB_BASE/${properties.githubOwner}/${properties.githubRepo}/releases/download/$version/$version$ARCHIVE_SUFFIX"
        )
        val request = HttpRequest.newBuilder(uri)
            .GET()
            .timeout(READ_TIMEOUT)
            .header("User-Agent", USER_AGENT)
            .build()

        val response = send(request)
        when (response.statusCode()) {
            HttpURLConnection.HTTP_OK -> Unit
            HttpURLConnection.HTTP_NOT_FOUND -> throw ReleaseNotFoundException("Release asset not found for version '$version'")
            else -> {
                response.body().safeClose()
                throw ReleaseDownloadException("Unexpected status ${response.statusCode()} downloading '$version'")
            }
        }
        rejectOversizedHeader(response, version)
        return ReleaseArchive(streamToTempFile(response, version))
    }

    private fun send(request: HttpRequest): HttpResponse<InputStream> =
        try {
            client.send(request, HttpResponse.BodyHandlers.ofInputStream())
        } catch (ex: IOException) {
            throw ReleaseDownloadException("I/O error downloading release: ${ex.message}")
        } catch (ex: InterruptedException) {
            Thread.currentThread().interrupt()
            throw ReleaseDownloadException("Interrupted downloading release")
        }

    private fun rejectOversizedHeader(response: HttpResponse<InputStream>, version: String) {
        val declared = response.headers().firstValueAsLong(CONTENT_LENGTH_HEADER)
        if (declared.isPresent && declared.asLong > maxCompressedBytes) {
            response.body().safeClose()
            throw ReleaseDownloadException("Release '$version' exceeds $maxCompressedBytes compressed bytes")
        }
    }

    private fun streamToTempFile(response: HttpResponse<InputStream>, version: String): Path {
        val temp = Files.createTempFile("ingest-archive", ARCHIVE_SUFFIX)
        try {
            response.body().use { body ->
                val capped = CappedInputStream(body, maxCompressedBytes)
                Files.copy(capped, temp, StandardCopyOption.REPLACE_EXISTING)
            }
            verifyZipMagic(temp, version)
            return temp
        } catch (ex: Exception) {
            Files.deleteIfExists(temp)
            throw ex
        }
    }

    private fun verifyZipMagic(file: Path, version: String) {
        val header = Files.newInputStream(file).use { it.readNBytes(ZIP_MAGIC.size) }
        if (!header.contentEquals(ZIP_MAGIC)) {
            throw ReleaseDownloadException("Downloaded body for '$version' is not a zip archive")
        }
    }

    private fun InputStream.safeClose() {
        try {
            close()
        } catch (ignored: IOException) {
        }
    }

    private class CappedInputStream(
        private val delegate: InputStream,
        private val limit: Long
    ) : InputStream() {

        private var read = 0L

        override fun read(): Int {
            val value = delegate.read()
            if (value != -1) {
                increment(1)
            }
            return value
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            val count = delegate.read(buffer, offset, length)
            if (count != -1) {
                increment(count.toLong())
            }
            return count
        }

        private fun increment(delta: Long) {
            read += delta
            if (read > limit) {
                throw ReleaseDownloadException("Release stream exceeds $limit compressed bytes")
            }
        }

        override fun close() = delegate.close()
    }

    companion object {
        private const val GITHUB_BASE = "https://github.com"
        private const val ARCHIVE_SUFFIX = ".zip"
        private const val USER_AGENT = "mate-backend-ingest"
        private const val CONTENT_LENGTH_HEADER = "Content-Length"
        private val CONNECT_TIMEOUT: Duration = Duration.ofSeconds(10)
        private val READ_TIMEOUT: Duration = Duration.ofSeconds(30)
        private val ZIP_MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
    }
}
