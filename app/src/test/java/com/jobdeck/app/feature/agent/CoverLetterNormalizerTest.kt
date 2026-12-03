package com.jobdeck.app.feature.agent

import com.jobdeck.app.core.database.QuickCopyEntity
import com.jobdeck.app.core.database.ResumeEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun portfolioLinkOnlyUsesEntryTitledPortfolio() {
        val portfolio = QuickCopyEntity(id = 2, title = "Portfolio", content = "https://portfolio.example")
        val state = AiAgentUiState(
            links = listOf(
                QuickCopyEntity(id = 1, title = "LinkedIn", content = "https://linkedin.example"),
                portfolio,
            ),
        )

        assertEquals(portfolio, state.portfolioLink)
    }

    @Test
    fun portfolioLinkIgnoresOtherSavedLinks() {
        val state = AiAgentUiState(
            links = listOf(QuickCopyEntity(title = "Personal website", content = "https://example.com")),
        )

        assertNull(state.portfolioLink)
    }

    @Test
    fun generationSourcesRequireReadingPostingBeforeResumeMatching() {
        val sections = buildCoverLetterSourceSections(
            jobPosting = "Required: Kotlin and accessibility. Preferred: GraphQL.",
            resume = ResumeEntity(
                name = "Mobile résumé",
                extractedText = "Alex Morgan\nBuilt Android apps with Kotlin.",
            ),
        )

        assertTrue(sections.contains("read the full description and requirements before drafting"))
        assertTrue(
            sections.contains(
                "<job_posting>\nRequired: Kotlin and accessibility. Preferred: GraphQL.\n</job_posting>",
            ),
        )
        assertTrue(
            sections.contains(
                "<candidate_resume>\nAlex Morgan\nBuilt Android apps with Kotlin.\n</candidate_resume>",
            ),
        )
    }

    @Test
    fun newCoverLetterClearsJobDraftButKeepsReusableSelections() {
        val state = AiAgentUiState(
            selectedModel = "gpt-example",
            reasoningByModel = mapOf("gpt-example" to com.jobdeck.app.core.ai.ReasoningLevel.HIGH),
            jobTitle = "Android Engineer",
            companyName = "Example Co",
            candidateName = "Alex Morgan",
            jobPosting = "A complete posting",
            includePortfolio = true,
            output = "Generated letter",
            generationStage = GenerationStage.WRITING,
            analysis = JobAnalysis(summary = "Old analysis"),
            error = "Old error",
            savedMessage = "Old message",
        )

        val fresh = state.forNewCoverLetter()

        assertEquals("", fresh.jobTitle)
        assertEquals("", fresh.companyName)
        assertEquals("", fresh.jobPosting)
        assertEquals("", fresh.output)
        assertEquals("Alex Morgan", fresh.candidateName)
        assertEquals("gpt-example", fresh.selectedModel)
        assertEquals(com.jobdeck.app.core.ai.ReasoningLevel.HIGH, fresh.selectedReasoningLevel)
        assertFalse(fresh.includePortfolio)
        assertFalse(fresh.isGenerating)
        assertNull(fresh.analysis)
        assertNull(fresh.error)
        assertNull(fresh.savedMessage)
    }

    @Test
    fun detectsJobPostingLinksThatRequireWebAccess() {
        assertTrue("https://jobs.example.com/roles/123".containsJobPostingLink())
        assertTrue("See www.example.com/job?id=123 for details".containsJobPostingLink())
        assertFalse("Kotlin experience and strong communication required.".containsJobPostingLink())
    }
}
