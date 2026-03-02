package com.reelsup.batch.content.scheduler

import com.reelsup.batch.content.facade.ScheduledPublishFacade
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.mockk.mockk
import io.mockk.verify

class ScheduledPublishSchedulerTest :
    BehaviorSpec({
        isolationMode = IsolationMode.InstancePerLeaf

        val scheduledPublishFacade = mockk<ScheduledPublishFacade>(relaxed = true)
        val scheduler = ScheduledPublishScheduler(scheduledPublishFacade)

        given("스케줄러가 트리거될 때") {
            `when`("publishScheduledContents가 실행되면") {
                scheduler.publishScheduledContents()

                then("Facade에 위임한다") {
                    verify { scheduledPublishFacade.publishScheduledContents() }
                }
            }
        }
    })
