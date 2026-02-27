package com.reelsup.api

import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.extensions.spring.SpringExtension
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
@org.springframework.test.context.ActiveProfiles("test")
class ReelsUpApplicationTest :
    BehaviorSpec({
        extensions(SpringExtension())

        given("애플리케이션") {
            `when`("컨텍스트를 로드하면") {
                then("정상적으로 기동된다") {
                    // 컨텍스트 로드 성공 자체가 테스트
                }
            }
        }
    })
