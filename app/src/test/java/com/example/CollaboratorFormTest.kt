package com.example

import com.example.feature.collaborator.ApplicationField
import com.example.feature.collaborator.validateApplication
import org.junit.Assert.assertEquals
import org.junit.Test

class CollaboratorFormTest {
    @Test
    fun needsOneFullLinkAndAValidCode() {
        assertEquals(setOf(ApplicationField.INSTAGRAM), validateApplication(emptyMap()).keys)
        assertEquals(
            setOf(ApplicationField.TIKTOK, ApplicationField.CODE),
            validateApplication(mapOf(ApplicationField.TIKTOK to "tiktok.com/x", ApplicationField.CODE to "a b")).keys
        )
        assertEquals(
            emptySet<ApplicationField>(),
            validateApplication(mapOf(ApplicationField.YOUTUBE to "https://youtube.com/@x", ApplicationField.CODE to "NOUR10")).keys
        )
    }
}
