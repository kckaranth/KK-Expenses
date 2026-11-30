package org.totschnig.myexpenses.model

/** Local capabilities of the independently maintained Arthvexa build.
 * Does not change purchased licence status or authorize external services.
 */
internal object ArthvexaLocalFeaturePolicy {
    fun includes(feature: ContribFeature): Boolean = when (feature) {
        ContribFeature.ACCOUNTS_UNLIMITED,
        ContribFeature.PLANS_UNLIMITED,
        ContribFeature.SPLIT_TRANSACTION,
        ContribFeature.SPLIT_TEMPLATE,
        ContribFeature.DISTRIBUTION,
        ContribFeature.HISTORY,
        ContribFeature.CSV_IMPORT,
        ContribFeature.PRINT -> true
        else -> false
    }
}
