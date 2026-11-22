package com.laith.docutrace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DocutraceBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(DocutraceBackendApplication.class, args);
	}

}
