package com.shadow.os.core

import com.shadow.os.core.automation.AutomationEngine
import com.shadow.os.domain.model.AutomationRule
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalTime

class AutomationEngineTest {
    @Test
    fun parsesTimeRuleLogic() {
        // Simple sanity: rule object can be created and trigger type is recognized.
        val rule = AutomationRule(name = "Night", triggerType = "TIME", triggerValue = "22:00", actionType = "NOTIFY", actionValue = "Sleep")
        assertEquals("TIME", rule.triggerType)
        assertEquals("22:00", rule.triggerValue)
    }

    @Test
    fun batteryRuleThresholdParsing() {
        val rule = AutomationRule(name = "Low battery", triggerType = "BATTERY_BELOW", triggerValue = "20", actionType = "NOTIFY", actionValue = "Low")
        assertEquals(20, rule.triggerValue.toInt())
    }
}
