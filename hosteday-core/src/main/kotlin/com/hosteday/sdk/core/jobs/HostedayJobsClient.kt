package com.hosteday.sdk.core.jobs

import com.hosteday.sdk.core.http.HostedayHttpClient
import com.hosteday.sdk.core.models.HostedayPage
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class HostedayJobsClient(
    private val httpClient: HostedayHttpClient
) {
    suspend fun dispatch(jobName: String, payload: Map<String, Any?> = emptyMap()): HostedayJob {
        val body = mapOf(
            "name" to jobName,
            "payload" to payload
        )
        val rawJson = httpClient.post("/api/jobs", body = body, withAuth = true)
        val dataObj = if (rawJson.containsKey("data") && rawJson["data"] is JsonObject) {
            rawJson["data"]!!.jsonObject
        } else {
            rawJson
        }
        return HostedayJob.fromJsonObject(dataObj)
    }

    suspend fun getStatus(jobId: String): HostedayJob {
        val rawJson = httpClient.get("/api/jobs/$jobId", withAuth = true)
        val dataObj = if (rawJson.containsKey("data") && rawJson["data"] is JsonObject) {
            rawJson["data"]!!.jsonObject
        } else {
            rawJson
        }
        return HostedayJob.fromJsonObject(dataObj)
    }

    suspend fun listJobs(page: Int = 1): HostedayPage<HostedayJob> {
        return httpClient.getPage("/api/jobs?page=$page", withAuth = true) { itemObj ->
            HostedayJob.fromJsonObject(itemObj)
        }
    }

    fun dispose() {
        // Cleanup if necessary
    }
}
