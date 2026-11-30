package org.totschnig.myexpenses.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ArthvexaLocalFeaturePolicyTest {
    @Test fun localFeaturesOnly() {
        val expected = setOf(
            ContribFeature.ACCOUNTS_UNLIMITED, ContribFeature.PLANS_UNLIMITED,
            ContribFeature.SPLIT_TRANSACTION, ContribFeature.SPLIT_TEMPLATE,
            ContribFeature.DISTRIBUTION, ContribFeature.HISTORY,
            ContribFeature.CSV_IMPORT, ContribFeature.PRINT
        )
        assertThat(ContribFeature.values().filter { ArthvexaLocalFeaturePolicy.includes(it) })
            .containsExactlyElementsIn(expected)
    }
}
