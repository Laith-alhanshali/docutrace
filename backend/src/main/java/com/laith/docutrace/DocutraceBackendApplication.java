package com.laith.docutrace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DocutraceBackendApplication {

	public static void main(String[] args) {
		SpringApplication app = new SpringApplication(DocutraceBackendApplication.class);
		app.setHeadless(false);   // allow the JADE GUI window (Spring blocks windows by default)
		app.run(args);
	}

}
