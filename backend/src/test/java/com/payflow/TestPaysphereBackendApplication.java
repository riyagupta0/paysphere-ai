package com.payflow;

import org.springframework.boot.SpringApplication;

public class TestPaysphereBackendApplication {

	public static void main(String[] args) {
		SpringApplication.from(PaysphereBackendApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
