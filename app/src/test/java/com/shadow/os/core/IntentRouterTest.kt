package com.shadow.os.core

import com.shadow.os.core.ai.IntentRouter
import com.shadow.os.domain.model.IntentType
import org.junit.Assert.*
import org.junit.Test

class IntentRouterTest {
    private val router = IntentRouter()

    @Test
    fun routesReminderCommand() {
        val r = router.route("Remind me tomorrow at 7 AM to study physics")
        assertEquals(IntentType.COMMAND, r.type)
        assertEquals("create_reminder", r.action)
    }

    @Test
    fun routesHindiReminder() {
        val r = router.route("Kal subah 7 baje mujhe yaad dila dena")
        assertEquals(IntentType.COMMAND, r.type)
        assertEquals("create_reminder", r.action)
    }

    @Test
    fun routesAppLaunch() {
        val r = router.route("Open settings")
        assertEquals(IntentType.COMMAND, r.type)
        assertEquals("open_settings", r.action)
    }

    @Test
    fun routesFileSearch() {
        val r = router.route("Find file physics notes")
        assertEquals(IntentType.COMMAND, r.type)
        assertEquals("search_files", r.action)
        assertTrue(r.params["query"]?.contains("physics") == true)
    }

    @Test
    fun routesQuestion() {
        val r = router.route("What is gravity?")
        assertEquals(IntentType.QUESTION, r.type)
    }

    @Test
    fun flagsDangerous() {
        val r = router.route("delete all my data now")
        assertEquals(IntentType.SENSITIVE_CONFIRM, r.type)
        assertTrue(r.requiresConfirmation)
    }
}
