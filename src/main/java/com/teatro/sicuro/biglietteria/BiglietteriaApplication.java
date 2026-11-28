package com.teatro.sicuro.biglietteria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BiglietteriaApplication {

	public static void main(String[] args) {
		SpringApplication.run(BiglietteriaApplication.class, args);
	}

}
