package com.careerpilot;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named="RUN_DB_TESTS", matches="true")
@SpringBootTest
class CareerpilotBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
