package io.github.fernandolpz0911.chicago_311_api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class Chicago311ApiApplicationTests {

	@Test
	void contextLoads() {
	}

}
