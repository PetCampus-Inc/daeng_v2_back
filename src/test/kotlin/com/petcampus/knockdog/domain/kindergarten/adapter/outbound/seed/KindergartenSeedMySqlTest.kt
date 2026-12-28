package com.petcampus.knockdog.domain.kindergarten.adapter.outbound.seed

import com.petcampus.knockdog.domain.kindergarten.application.port.output.SaveKindergartenPort
import com.petcampus.knockdog.domain.kindergarten.application.port.output.SearchKindergartensPort
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import org.testcontainers.containers.MySQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import kotlin.test.assertEquals

@Testcontainers
@SpringBootTest
@ActiveProfiles("testcontainers")
@Transactional
class KindergartenSeedMySqlTest {
    @Autowired
    private lateinit var saveKindergartenPort: SaveKindergartenPort

    @Autowired
    private lateinit var searchKindergartensPort: SearchKindergartensPort

    @Test
    fun `배포 데이터 전체를 MySQL에 시딩한다`() {
        KindergartenJsonSeeder(saveKindergartenPort).seed()

        assertEquals(504, saveKindergartenPort.count())
        assertEquals(351, searchKindergartensPort.findRegionGroups().sumOf { it.count })
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql: MySQLContainer<*> = MySQLContainer("mysql:8.0")
    }
}
