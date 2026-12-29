package com.hos.games.fundmanager.data.repository

import android.content.Context
import com.hos.games.fundmanager.data.local.JobOfferDao
import com.hos.games.fundmanager.data.local.JobOfferEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

class JobOfferRepository(
    private val context: Context,
    private val jobOfferDao: JobOfferDao
) {
    suspend fun getOffers(): List<JobOfferEntity> = withContext(Dispatchers.IO) {
        val seeded = loadFromAssets()
        jobOfferDao.insertAll(seeded)
        jobOfferDao.getAll()
    }

    suspend fun getOfferById(id: String): JobOfferEntity? = withContext(Dispatchers.IO) {
        jobOfferDao.getById(id)
    }

    private fun loadFromAssets(): List<JobOfferEntity> {
        val raw = context.assets.open("job_offers.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(raw)
        val list = mutableListOf<JobOfferEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val limits = obj.getJSONObject("limits")
            list.add(
                JobOfferEntity(
                    id = obj.getString("id"),
                    officeName = obj.getString("officeName"),
                    shortName = obj.getString("shortName"),
                    city = obj.getString("city"),
                    country = obj.getString("country"),
                    chairName = obj.getString("chairName"),
                    chairInitials = obj.getString("chairInitials"),
                    fundSizeUsd = obj.getLong("fundSizeUsd"),
                    targetAnnualReturnPct = obj.getDouble("targetAnnualReturnPct"),
                    termYears = obj.getInt("termYears"),
                    riskAppetite = obj.getString("riskAppetite"),
                    difficulty = obj.optString("difficulty", "EASY"),
                    salaryAnnualUsd = obj.getLong("salaryAnnualUsd"),
                    bonusRatePct = obj.getDouble("bonusRatePct"),
                    unlockStarsRequired = obj.getInt("unlockStarsRequired"),
                    maxFall6mPct = limits.getDouble("maxFall6mPct"),
                    maxSingleHoldingPct = limits.getDouble("maxSingleHoldingPct"),
                    maxCryptoPct = limits.getDouble("maxCryptoPct"),
                    maxStartupsPct = limits.getDouble("maxStartupsPct"),
                    minSafeAssetsPct = limits.getDouble("minSafeAssetsPct"),
                    inviteNote = obj.getString("inviteNote"),
                    firstMeetingWelcome = obj.getString("firstMeetingWelcome")
                )
            )
        }
        return list
    }
}
