package com.example.talentbridge.data.model

data class EstimateLineItem(
    val section: String, // "Material", "Equipment Rentals", "Installation", "Misc"
    val description: String,
    val quantityOrHours: Double,
    val unitPriceOrRate: Double
) {
    val total: Double get() = quantityOrHours * unitPriceOrRate
}

data class EstimateDocumentData(
    val templateType: EstimateTemplateType, // FENCE_ESTIMATE or PROJECT_ESTIMATE
    val propertyId: String,
    val clientName: String,
    val street: String,
    val cityStateZip: String,
    val phone: String,
    val email: String,
    val jobName: String,
    val descriptionOfWork: String,
    val lineItems: List<EstimateLineItem>,
    val technicianSignaturePath: String? = null,
    val clientSignaturePath: String? = null
)

enum class EstimateTemplateType {
    FENCE_ESTIMATE,
    PROJECT_ESTIMATE
}
