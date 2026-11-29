package dev.fasttool

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

data class StoredProfile(
    val id: String,
    val title: String,
    val subtitle: String,
    val tags: List<String>,
    val badge: String?,
    val partitions: List<String>,
    val imageUris: Map<String, String>
)

class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("fasttool_profiles", Context.MODE_PRIVATE)
    private val key = "profiles_json"

    fun list(): List<StoredProfile> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val tagsArr = o.optJSONArray("tags") ?: JSONArray()
                    val tags = buildList {
                        for (t in 0 until tagsArr.length()) add(tagsArr.getString(t))
                    }
                    val partsArr = o.optJSONArray("partitions") ?: JSONArray()
                    val partitions = buildList {
                        for (p in 0 until partsArr.length()) add(partsArr.getString(p))
                    }
                    val uriObj = o.optJSONObject("imageUris") ?: JSONObject()
                    val imageUris = buildMap {
                        uriObj.keys().forEach { k -> put(k, uriObj.getString(k)) }
                    }
                    add(
                        StoredProfile(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            subtitle = o.optString("subtitle", ""),
                            tags = tags,
                            badge = o.optString("badge", null).takeIf { !it.isNullOrBlank() },
                            partitions = partitions,
                            imageUris = imageUris
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(profile: StoredProfile) {
        val current = list().filterNot { it.id == profile.id } + profile
        writeAll(current)
    }

    fun delete(id: String) {
        writeAll(list().filterNot { it.id == id })
    }

    private fun writeAll(profiles: List<StoredProfile>) {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("subtitle", p.subtitle)
                    put("badge", p.badge ?: "")
                    put("tags", JSONArray(p.tags))
                    put("partitions", JSONArray(p.partitions))
                    put("imageUris", JSONObject().apply {
                        p.imageUris.forEach { (k, v) -> put(k, v) }
                    })
                }
            )
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }
}
