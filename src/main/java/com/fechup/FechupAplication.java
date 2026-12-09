package com.fechup;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication


public class FechupAplication {

	public static void main(String[] args) {

        System.out.println("Upholstery API - V 0.0.3");
        SpringApplication.run(FechupAplication.class, args);
	}

}
