package io.kotest.provided

import io.kotest.core.config.AbstractProjectConfig
import io.kotest.core.extensions.Extension
import io.kotest.core.test.TestCaseOrder
import io.kotest.extensions.spring.SpringExtension

class ProjectConfig : AbstractProjectConfig() {
    override val testCaseOrder = TestCaseOrder.Sequential

    override val extensions: List<Extension> = listOf(SpringExtension())
}
