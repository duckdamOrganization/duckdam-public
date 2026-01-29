package com.yh2.duckdam;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DuckdamApplication {

	public static void main(String[] args) {
		SpringApplication.run(DuckdamApplication.class, args);
	}

}
