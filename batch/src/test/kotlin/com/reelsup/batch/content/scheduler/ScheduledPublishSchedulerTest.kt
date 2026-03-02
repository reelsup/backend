package com.reelsup.batch.content.scheduler

import com.reelsup.batch.content.facade.ScheduledPublishFacade
import io.kotest.core.spec.style.BehaviorSpec
import io.mockk.mockk
import io.mockk.verify

class ScheduledPublishSchedulerTest :
    BehaviorSpec({
        given("스케줄러가 트리거될 때") {
            val scheduledPublishFacade = mockk<ScheduledPublishFacade>(relaxed = true)
            val scheduler = ScheduledPublishScheduler(scheduledPublishFacade)

            `when`("publishScheduledContents가 실행되면") {
                scheduler.publishScheduledContents()

                then("Facade에 위임한다") {
                    verify { scheduledPublishFacade.publishScheduledContents() }
                }
            }
        }
    })
