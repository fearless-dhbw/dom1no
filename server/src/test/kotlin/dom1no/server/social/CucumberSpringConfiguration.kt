package dom1no.server.social

import dom1no.server.PostgresTestcontainer
import io.cucumber.spring.CucumberContextConfiguration
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import

@CucumberContextConfiguration
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainer::class)
class CucumberSpringConfiguration
