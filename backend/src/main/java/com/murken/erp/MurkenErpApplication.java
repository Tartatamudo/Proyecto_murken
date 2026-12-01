package com.murken.erp;

import com.murken.erp.shared.auth.AuthProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AuthProperties.class)
public class MurkenErpApplication {

	public static void main(String[] args) {
		SpringApplication.run(MurkenErpApplication.class, args);
	}

}
