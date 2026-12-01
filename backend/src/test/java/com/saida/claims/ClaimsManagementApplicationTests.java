package com.saida.claims;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:application-context-test",
		"spring.jpa.hibernate.ddl-auto=create-drop"
})
class ClaimsManagementApplicationTests {

	@Test
	void contextLoads() {
	}

}
