package com.example.domain.model

enum class PlantCategory(
    val labelEn: String,
    val labelBn: String
) {
    VEGETABLE("Vegetables", "শাকসবজি"),
    HERB("Herbs", "ভেষজ ও মসলা"),
    FRUIT("Fruits", "ফল"),
    FLOWER("Flowers", "ফুল"),
    TREE("Trees", "গাছপালা"),
    CONTAINER("Container Plants", "টবের গাছ"),
    DECORATION("Decoration & Indoor", "সৌন্দর্যবর্ধক ও ইনডোর")
}

enum class PlantRegion(
    val labelEn: String,
    val labelBn: String
) {
    ALL("All Regions", "সব অঞ্চল"),
    BANGLADESH_LOCAL("BD & Bengal", "বাংলাদেশ ও বাংলা"),
    INDIAN("Indian", "ভারতীয়"),
    WESTERN("Western", "পাশ্চাত্য"),
    AMERICAN("American", "আমেরিকান"),
    JAPANESE("Japanese", "জাপানি"),
    SOUTH_AFRICAN("South African", "দক্ষিণ আফ্রিকান"),
    SOUTH_AMERICAN("South American", "দক্ষিণ আমেরিকান")
}

enum class ClimateBand(
    val labelEn: String,
    val labelBn: String
) {
    TROPICAL_MONSOON("Tropical / Monsoon", "গ্রীষ্মমণ্ডলীয় / মৌসুমি"),
    SUBTROPICAL("Subtropical", "উপ-গ্রীষ্মমণ্ডলীয়"),
    TEMPERATE_NORTH("Temperate (Northern)", "নাতিশীতোষ্ণ (উত্তর)"),
    TEMPERATE_SOUTH("Temperate (Southern)", "নাতিশীতোষ্ণ (দক্ষিণ)")
}

data class PlantProfile(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val category: PlantCategory,
    val idealMinTempC: Double,
    val idealMaxTempC: Double,
    val frostTolerant: Boolean = false,
    val heatTolerant: Boolean = true,
    val sunlightEn: String,
    val sunlightBn: String,
    val waterNeedsEn: String,
    val waterNeedsBn: String,
    val plantingPeriodEn: String,
    val plantingPeriodBn: String,
    val germinationTipEn: String,
    val germinationTipBn: String,
    val transplantTipEn: String,
    val transplantTipBn: String,
    val basicCareEn: String,
    val basicCareBn: String,
    val tropicalMonths: Set<Int>,
    val temperateNorthMonths: Set<Int>,
    val temperateSouthMonths: Set<Int>,
    val containerFriendly: Boolean = false,
    val regions: Set<PlantRegion> = setOf(PlantRegion.BANGLADESH_LOCAL)
)

data class PlantRecommendation(
    val profile: PlantProfile,
    val suitabilityScore: Int,
    val isPeakSeason: Boolean,
    val matchReasonEn: String,
    val matchReasonBn: String
)

data class GardenWeatherAdvice(
    val locationName: String,
    val monthNumber: Int,
    val climateBand: ClimateBand,
    val skipWateringForRain: Boolean,
    val rainNext48hMm: Double,
    val wateringSummaryEn: String,
    val wateringSummaryBn: String,
    val sunlightSummaryEn: String,
    val sunlightSummaryBn: String,
    val heatColdWarningEn: String?,
    val heatColdWarningBn: String?,
    val germinationNoteEn: String,
    val germinationNoteBn: String,
    val transplantingNoteEn: String,
    val transplantingNoteBn: String,
    val recommendedPlants: List<PlantRecommendation>
)
