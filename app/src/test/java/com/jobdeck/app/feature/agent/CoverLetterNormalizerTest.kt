package com.jobdeck.app.feature.agent

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverLetterNormalizerTest {
    @Test
    fun removesHeaderAndUsesSuppliedNameAfterClosing() {
        val result = normalizeCoverLetter(
            """Sender Name
                |Sender Address
                |
                |Dear Hiring Manager,
                |
                |I am applying for the role.
                |
                |Sincerely,
                |Wrong Name""".trimMargin(),
            candidateName = "Alex Morgan",
        )

        assertEquals(
            """Dear Hiring Manager,
                |
                |I am applying for the role.
                |
                |Sincerely,
                |Alex Morgan""".trimMargin(),
            result,
        )
    }

    @Test
    fun addsRequiredGreetingAndClosingWhenMissing() {
        assertEquals(
            "Dear Hiring Manager,\n\nI am applying.\n\nSincerely,\nAlex Morgan",
            normalizeCoverLetter("I am applying.", "Alex Morgan"),
        )
    }

    @Test
    fun extractsCandidateNameFromResumeHeader() {
        val resume = """Alex Morgan
            |alex@example.com · portfolio.example
            |Professional Experience""".trimMargin()

        assertEquals("Alex Morgan", resume.extractCandidateName())
    }
}
