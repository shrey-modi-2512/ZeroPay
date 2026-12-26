package com.zeropay.app.domain

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll

class InputValidatorPropertyTest : FunSpec({
    test("Composite validates exactly recipient and amount; no PIN field") {
        checkAll(100, Arb.string(0..60), Arb.string(0..20)) { vpa, amount ->
            val result = InputValidator.validatePaymentForm(vpa, amount)
            result.errors.containsKey(FormField.VPA) shouldBe !InputValidator.validateVpa(vpa).isValid
            result.errors.containsKey(FormField.AMOUNT) shouldBe !InputValidator.validateAmount(amount).isValid
        }
    }
    test("Accept valid form and reject malformed inputs") {
        InputValidator.validatePaymentForm("test@bank", "1.00").errors.isEmpty() shouldBe true
        InputValidator.validatePaymentForm("bad", "-1").errors.keys shouldBe setOf(FormField.VPA, FormField.AMOUNT)
    }
    test("Existing automatic preferences migrate to manual without automation") {
        listOf("AUTO", "ADVANCED", "OVERLAY", "MINIMAL", "GUIDED").forEach {
            parseOperationMode(it) shouldBe OperationMode.MANUAL
        }
        parseOperationMode(null) shouldBe OperationMode.MANUAL
        parseOperationMode("MANUAL") shouldBe OperationMode.MANUAL
    }
})
