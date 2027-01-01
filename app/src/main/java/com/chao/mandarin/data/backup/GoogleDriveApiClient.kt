package com.chao.mandarin.data.backup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class DriveFileItem(
    val id: String,
    val name: String,
    val size: Long = 0L,
    val sha256Checksum: String = ""
)

data class DriveHttpResponse(
    val isSuccessful: Boolean,
    val code: Int,
    val bodyBytes: ByteArray
) {
    fun bodyText(): String = bodyBytes.toString(Charsets.UTF_8)
}

interface DriveHttpTransport {
    suspend fun get(url: String, accessToken: String): DriveHttpResponse
    suspend fun post(
        url: String,
        accessToken: String,
        contentType: String,
        bodyBytes: ByteArray
    ): DriveHttpResponse
}

@Singleton
class DefaultDriveHttpTransport @Inject constructor(
    private val client: OkHttpClient
) : DriveHttpTransport {
    override suspend fun get(url: String, accessToken: String): DriveHttpResponse =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                DriveHttpResponse(
                    isSuccessful = resp.isSuccessful,
                    code = resp.code,
                    bodyBytes = resp.body?.bytes() ?: ByteArray(0)
                )
            }
        }

    override suspend fun post(
        url: String,
        accessToken: String,
        contentType: String,
        bodyBytes: ByteArray
    ): DriveHttpResponse = withContext(Dispatchers.IO) {
        val mediaType = contentType.toMediaTypeOrNull()
        val requestBuilder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
        if (mediaType == null) {
            requestBuilder.header("Content-Type", contentType)
        }
        val request = requestBuilder
            .post(bodyBytes.toRequestBody(mediaType))
            .build()
        client.newCall(request).execute().use { resp ->
            DriveHttpResponse(
                isSuccessful = resp.isSuccessful,
                code = resp.code,
                bodyBytes = resp.body?.bytes() ?: ByteArray(0)
            )
        }
    }
}

/**
 * Pure REST Google Drive API v3 client using drive.file scope.
 * Uses an injectable [DriveHttpTransport] for deterministic offline unit tests.
 */
@Singleton
class GoogleDriveApiClient @Inject constructor(
    private val transport: DriveHttpTransport,
    private val json: Json
) {
    suspend fun findOrCreateFolder(
        accessToken: String,
        folderName: String,
        parentId: String? = null
    ): Result<String> = runCatching {
        val escapedName = folderName.replace("'", "\\'")
        val parentClause = if (!parentId.isNullOrBlank()) " and '$parentId' in parents" else ""
        val rawQuery = "name='$escapedName' and mimeType='$FOLDER_MIME' and trashed=false$parentClause"
        val encodedQuery = URLEncoder.encode(rawQuery, "UTF-8")
        val listUrl = "$FILES_ENDPOINT?q=$encodedQuery&fields=files(id,name,size,sha256Checksum)&pageSize=5"

        val listResp = transport.get(listUrl, accessToken)
        if (!listResp.isSuccessful) {
            error("Drive folder lookup failed (HTTP ${listResp.code}): ${listResp.bodyText().take(120)}")
        }
        val existing = parseFilesList(json, listResp.bodyText()).firstOrNull()
        if (existing != null) return@runCatching existing.id

        val meta = buildJsonObject {
            put("name", folderName)
            put("mimeType", FOLDER_MIME)
            if (!parentId.isNullOrBlank()) {
                put("parents", buildJsonArray { add(JsonPrimitive(parentId)) })
            }
        }
        val createResp = transport.post(
            url = "$FILES_ENDPOINT?fields=id,name,size,sha256Checksum",
            accessToken = accessToken,
            contentType = "application/json; charset=utf-8",
            bodyBytes = meta.toString().toByteArray(Charsets.UTF_8)
        )
        if (!createResp.isSuccessful) {
            error("Drive folder creation failed (HTTP ${createResp.code}): ${createResp.bodyText().take(120)}")
        }
        parseUploadedFile(json, createResp.bodyText()).id
    }

    suspend fun uploadMultipartFile(
        accessToken: String,
        fileName: String,
        mimeType: String,
        parentFolderId: String,
        contentBytes: ByteArray
    ): Result<DriveFileItem> = runCatching {
        val boundary = "chao_${UUID.randomUUID().toString().replace("-", "")}"
        val metadataJson = buildJsonObject {
            put("name", fileName)
            put("parents", buildJsonArray { add(JsonPrimitive(parentFolderId)) })
        }.toString()
        val multipartBytes = buildMultipartBody(
            metadataJson = metadataJson,
            mimeType = mimeType,
            contentBytes = contentBytes,
            boundary = boundary
        )
        val resp = transport.post(
            url = "$UPLOAD_ENDPOINT?uploadType=multipart&fields=id,name,size,sha256Checksum",
            accessToken = accessToken,
            contentType = "multipart/related; boundary=$boundary",
            bodyBytes = multipartBytes
        )
        if (!resp.isSuccessful) {
            error("Drive upload failed (HTTP ${resp.code}): ${resp.bodyText().take(140)}")
        }
        parseUploadedFile(json, resp.bodyText())
    }

    suspend fun downloadFile(accessToken: String, fileId: String): Result<ByteArray> = runCatching {
        val resp = transport.get("$FILES_ENDPOINT/$fileId?alt=media", accessToken)
        if (!resp.isSuccessful) {
            error("Drive download failed (HTTP ${resp.code}): ${resp.bodyText().take(120)}")
        }
        resp.bodyBytes
    }

    suspend fun listBackupFiles(accessToken: String, folderId: String): Result<List<DriveFileItem>> =
        runCatching {
            val rawQuery = "'$folderId' in parents and trashed=false"
            val encodedQuery = URLEncoder.encode(rawQuery, "UTF-8")
            val url = "$FILES_ENDPOINT?q=$encodedQuery&fields=files(id,name,size,sha256Checksum)&pageSize=100"
            val resp = transport.get(url, accessToken)
            if (!resp.isSuccessful) {
                error("Drive list failed (HTTP ${resp.code}): ${resp.bodyText().take(120)}")
            }
            parseFilesList(json, resp.bodyText())
        }

    companion object {
        const val FOLDER_MIME = "application/vnd.google-apps.folder"
        const val FILES_ENDPOINT = "https://www.googleapis.com/drive/v3/files"
        const val UPLOAD_ENDPOINT = "https://www.googleapis.com/upload/drive/v3/files"

        fun buildMultipartBody(
            metadataJson: String,
            mimeType: String,
            contentBytes: ByteArray,
            boundary: String
        ): ByteArray {
            val out = ByteArrayOutputStream(metadataJson.length + contentBytes.size + 256)
            val header = "--$boundary\r\n" +
                "Content-Type: application/json; charset=UTF-8\r\n\r\n" +
                metadataJson + "\r\n" +
                "--$boundary\r\n" +
                "Content-Type: $mimeType\r\n\r\n"
            out.write(header.toByteArray(Charsets.UTF_8))
            out.write(contentBytes)
            out.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
            return out.toByteArray()
        }

        fun parseFilesList(json: Json, raw: String): List<DriveFileItem> {
            val root = json.parseToJsonElement(raw) as? JsonObject ?: return emptyList()
            val files = root["files"] as? JsonArray ?: return emptyList()
            return files.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val id = (obj["id"] as? JsonPrimitive)?.content.orEmpty()
                val name = (obj["name"] as? JsonPrimitive)?.content.orEmpty()
                if (id.isEmpty()) return@mapNotNull null
                DriveFileItem(
                    id = id,
                    name = name,
                    size = (obj["size"] as? JsonPrimitive)?.longOrNull ?: 0L,
                    sha256Checksum = (obj["sha256Checksum"] as? JsonPrimitive)?.content.orEmpty()
                )
            }
        }

        fun parseUploadedFile(json: Json, raw: String): DriveFileItem {
            val obj = json.parseToJsonElement(raw) as? JsonObject
                ?: error("Invalid Drive API response JSON")
            val id = (obj["id"] as? JsonPrimitive)?.content.orEmpty()
            require(id.isNotEmpty()) { "Drive API response missing file id" }
            return DriveFileItem(
                id = id,
                name = (obj["name"] as? JsonPrimitive)?.content.orEmpty(),
                size = (obj["size"] as? JsonPrimitive)?.longOrNull ?: 0L,
                sha256Checksum = (obj["sha256Checksum"] as? JsonPrimitive)?.content.orEmpty()
            )
        }
    }
}
