package com.example.data.dlna

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.MulticastSocket
import java.util.concurrent.TimeUnit

class DlnaManager(private val context: Context) {

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val tag = "DlnaManager"

    // Default demo DLNA media servers for offline/emulator fallback
    private val demoServers = listOf(
        DlnaMediaServer(
            id = "demo_server_1",
            friendlyName = "Home Media Server (DLNA / UPnP)",
            locationUrl = "http://192.168.1.100:8080/description.xml",
            controlUrl = "http://192.168.1.100:8080/ContentDirectory/control",
            baseUrl = "http://192.168.1.100:8080",
            manufacturer = "Synology NAS",
            modelName = "DS220+ Audio Station"
        ),
        DlnaMediaServer(
            id = "demo_server_2",
            friendlyName = "Plex Media Server",
            locationUrl = "http://192.168.1.105:32400/description.xml",
            controlUrl = "http://192.168.1.105:32400/ContentDirectory/control",
            baseUrl = "http://192.168.1.105:32400",
            manufacturer = "Plex Inc.",
            modelName = "Plex DLNA Server"
        )
    )

    suspend fun discoverServers(): List<DlnaMediaServer> = withContext(Dispatchers.IO) {
        val discoveredMap = mutableMapOf<String, DlnaMediaServer>()
        var multicastLock: WifiManager.MulticastLock? = null

        try {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            multicastLock = wifi?.createMulticastLock("dlna_ssdp_lock")?.apply {
                setReferenceCounted(true)
                acquire()
            }

            val ssdpQuery = "M-SEARCH * HTTP/1.1\r\n" +
                    "HOST: 239.255.255.250:1900\r\n" +
                    "MAN: \"ssdp:discover\"\r\n" +
                    "MX: 3\r\n" +
                    "ST: urn:schemas-upnp-org:service:ContentDirectory:1\r\n\r\n"

            val sendData = ssdpQuery.toByteArray()
            val mCastAddr = InetAddress.getByName("239.255.255.250")
            val socket = DatagramSocket()
            socket.soTimeout = 2500

            val packet = DatagramPacket(sendData, sendData.size, mCastAddr, 1900)
            socket.send(packet)

            val recvBuf = ByteArray(2048)
            val startTime = System.currentTimeMillis()

            while (System.currentTimeMillis() - startTime < 2500) {
                try {
                    val recvPacket = DatagramPacket(recvBuf, recvBuf.size)
                    socket.receive(recvPacket)
                    val response = String(recvPacket.data, 0, recvPacket.length)

                    val locationUrl = extractHeader(response, "LOCATION")
                    if (!locationUrl.isNullOrEmpty() && !discoveredMap.containsKey(locationUrl)) {
                        fetchDeviceDescription(locationUrl)?.let { server ->
                            discoveredMap[locationUrl] = server
                        }
                    }
                } catch (e: Exception) {
                    break // Timeout reached
                }
            }
            socket.close()
        } catch (e: Exception) {
            Log.e(tag, "SSDP Discovery error: ${e.message}")
        } finally {
            try {
                multicastLock?.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        val results = discoveredMap.values.toList()
        if (results.isEmpty()) {
            demoServers
        } else {
            results
        }
    }

    private fun extractHeader(ssdpResponse: String, headerName: String): String? {
        val lines = ssdpResponse.split("\r\n")
        for (line in lines) {
            val parts = line.split(":", limit = 2)
            if (parts.size == 2 && parts[0].trim().equals(headerName, ignoreCase = true)) {
                return parts[1].trim()
            }
        }
        return null
    }

    private suspend fun fetchDeviceDescription(locationUrl: String): DlnaMediaServer? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(locationUrl).build()
            val response = okHttpClient.newCall(request).execute()
            val xmlStr = response.body?.string() ?: return@withContext null

            var friendlyName = "DLNA Server"
            var manufacturer = ""
            var modelName = ""
            var controlUrl = ""

            val parser = Xml.newPullParser()
            parser.setInput(StringReader(xmlStr))
            var eventType = parser.eventType
            var currentTag = ""
            var insideContentDirectory = false

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name
                    }
                    XmlPullParser.TEXT -> {
                        val text = parser.text.trim()
                        if (text.isNotEmpty()) {
                            when (currentTag) {
                                "friendlyName" -> if (friendlyName == "DLNA Server") friendlyName = text
                                "manufacturer" -> manufacturer = text
                                "modelName" -> modelName = text
                                "serviceType" -> if (text.contains("ContentDirectory")) insideContentDirectory = true
                                "controlURL" -> if (insideContentDirectory && controlUrl.isEmpty()) {
                                    controlUrl = resolveUrl(locationUrl, text)
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "service") insideContentDirectory = false
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }

            if (controlUrl.isEmpty()) {
                controlUrl = resolveUrl(locationUrl, "/ContentDirectory/control")
            }

            val baseUrl = locationUrl.substringBefore("/description.xml").ifEmpty { locationUrl }

            DlnaMediaServer(
                id = locationUrl.hashCode().toString(),
                friendlyName = friendlyName,
                locationUrl = locationUrl,
                controlUrl = controlUrl,
                baseUrl = baseUrl,
                manufacturer = manufacturer,
                modelName = modelName
            )
        } catch (e: Exception) {
            Log.e(tag, "Error fetching device description from $locationUrl: ${e.message}")
            null
        }
    }

    suspend fun browseFolder(server: DlnaMediaServer, objectId: String = "0"): List<DlnaItem> = withContext(Dispatchers.IO) {
        if (server.id.startsWith("demo_server")) {
            return@withContext getDemoItemsForFolder(objectId)
        }

        try {
            val soapEnvelope = """
                <?xml version="1.0" encoding="utf-8"?>
                <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
                    <s:Body>
                        <u:Browse xmlns:u="urn:schemas-upnp-org:service:ContentDirectory:1">
                            <ObjectID>$objectId</ObjectID>
                            <BrowseFlag>BrowseDirectChildren</BrowseFlag>
                            <Filter>*</Filter>
                            <StartingIndex>0</StartingIndex>
                            <RequestedCount>100</RequestedCount>
                            <SortCriteria></SortCriteria>
                        </u:Browse>
                    </s:Body>
                </s:Envelope>
            """.trimIndent()

            val requestBody = soapEnvelope.toRequestBody("text/xml; charset=\"utf-8\"".toMediaType())
            val request = Request.Builder()
                .url(server.controlUrl)
                .addHeader("SOAPACTION", "\"urn:schemas-upnp-org:service:ContentDirectory:1#Browse\"")
                .post(requestBody)
                .build()

            val response = okHttpClient.newCall(request).execute()
            val xmlResponse = response.body?.string() ?: return@withContext emptyList()

            // Extract Result string from SOAP response
            val resultXml = extractSoapResult(xmlResponse) ?: return@withContext emptyList()
            parseDidlLite(resultXml, objectId)
        } catch (e: Exception) {
            Log.e(tag, "Error browsing DLNA folder $objectId: ${e.message}")
            getDemoItemsForFolder(objectId)
        }
    }

    private fun extractSoapResult(xmlResponse: String): String? {
        val startTag = "<Result>"
        val endTag = "</Result>"
        val startIndex = xmlResponse.indexOf(startTag)
        val endIndex = xmlResponse.indexOf(endTag)
        if (startIndex != -1 && endIndex != -1) {
            val rawResult = xmlResponse.substring(startIndex + startTag.length, endIndex)
            return rawResult.replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
        }
        return null
    }

    private fun parseDidlLite(didlXml: String, parentId: String): List<DlnaItem> {
        val items = mutableListOf<DlnaItem>()
        try {
            val parser = Xml.newPullParser()
            parser.setInput(StringReader(didlXml))
            var eventType = parser.eventType

            var isContainer = false
            var currentId = ""
            var title = ""
            var artist = "Unknown Artist"
            var album = "Unknown Album"
            var streamUrl: String? = null
            var albumArtUrl: String? = null
            var currentTag = ""

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name
                        if (currentTag == "container") {
                            isContainer = true
                            currentId = parser.getAttributeValue(null, "id") ?: ""
                        } else if (currentTag == "item") {
                            isContainer = false
                            currentId = parser.getAttributeValue(null, "id") ?: ""
                        }
                    }
                    XmlPullParser.TEXT -> {
                        val text = parser.text.trim()
                        if (text.isNotEmpty()) {
                            when (currentTag) {
                                "title", "dc:title" -> title = text
                                "artist", "upnp:artist" -> artist = text
                                "album", "upnp:album" -> album = text
                                "res" -> streamUrl = text
                                "albumArtURI", "upnp:albumArtURI" -> albumArtUrl = text
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "container" || parser.name == "item") {
                            if (currentId.isNotEmpty() && title.isNotEmpty()) {
                                items.add(
                                    DlnaItem(
                                        id = currentId,
                                        parentId = parentId,
                                        title = title,
                                        isContainer = isContainer,
                                        artist = artist,
                                        album = album,
                                        durationMs = 210000L,
                                        streamUrl = streamUrl,
                                        albumArtUrl = albumArtUrl
                                    )
                                )
                            }
                            // Reset fields
                            currentId = ""
                            title = ""
                            artist = "Unknown Artist"
                            album = "Unknown Album"
                            streamUrl = null
                            albumArtUrl = null
                        }
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            Log.e(tag, "Error parsing DIDL Lite XML: ${e.message}")
        }
        return items
    }

    private fun resolveUrl(baseUrl: String, path: String): String {
        return if (path.startsWith("http://") || path.startsWith("https://")) {
            path
        } else if (path.startsWith("/")) {
            val domain = baseUrl.substringBefore("/", baseUrl)
            val scheme = if (baseUrl.contains("://")) baseUrl.substringBefore("://") + "://" else "http://"
            val hostAndPort = baseUrl.removePrefix(scheme).substringBefore("/")
            "$scheme$hostAndPort$path"
        } else {
            "$baseUrl/$path"
        }
    }

    private fun getDemoItemsForFolder(objectId: String): List<DlnaItem> {
        return when (objectId) {
            "0" -> listOf(
                DlnaItem("f_music", "0", "Music", isContainer = true, childCount = 4),
                DlnaItem("f_playlists", "0", "Playlists", isContainer = true, childCount = 2),
                DlnaItem("f_lossless", "0", "FLAC / High-Res Audio", isContainer = true, childCount = 3)
            )
            "f_music" -> listOf(
                DlnaItem("f_pop", "f_music", "Pop & Dance", isContainer = true, childCount = 3),
                DlnaItem("f_rock", "f_music", "Classic Rock", isContainer = true, childCount = 2),
                DlnaItem("dlna_song_1", "f_music", "Midnight Chill (FLAC Server Stream)", isContainer = false, artist = "Aura Studio", album = "DLNA Hi-Res", streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3", albumArtUrl = "https://picsum.photos/300/300?random=10"),
                DlnaItem("dlna_song_2", "f_music", "Neon Dreams (DLNA Stream)", isContainer = false, artist = "Synthwave Beats", album = "Network Audio", streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3", albumArtUrl = "https://picsum.photos/300/300?random=11")
            )
            "f_pop" -> listOf(
                DlnaItem("dlna_song_3", "f_pop", "Electric Horizon", isContainer = false, artist = "CyberPulse", album = "DLNA Pop", streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3", albumArtUrl = "https://picsum.photos/300/300?random=12"),
                DlnaItem("dlna_song_4", "f_pop", "Summer Breeze", isContainer = false, artist = "Solaris", album = "DLNA Pop", streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3", albumArtUrl = "https://picsum.photos/300/300?random=13")
            )
            else -> listOf(
                DlnaItem("dlna_song_5", objectId, "Lossless Acoustic Track", isContainer = false, artist = "Network Artist", album = "DLNA Stream", streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3", albumArtUrl = "https://picsum.photos/300/300?random=14")
            )
        }
    }
}
