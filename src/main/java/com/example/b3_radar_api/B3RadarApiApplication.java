package com.example.b3_radar_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class B3RadarApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(B3RadarApiApplication.class, args);
	}

}
