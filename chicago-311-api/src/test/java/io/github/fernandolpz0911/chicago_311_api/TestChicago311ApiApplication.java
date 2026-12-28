package io.github.fernandolpz0911.chicago_311_api;

import org.springframework.boot.SpringApplication;

public class TestChicago311ApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(Chicago311ApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
