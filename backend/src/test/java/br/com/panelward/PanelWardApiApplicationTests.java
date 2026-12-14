package br.com.panelward;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
@SpringBootTest
class PanelWardApiApplicationTests {

	@Test
	void contextLoads() {
	}

}
