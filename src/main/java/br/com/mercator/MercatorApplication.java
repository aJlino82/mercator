package br.com.mercator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MercatorApplication {

	public static void main(String[] args) {
		SpringApplication.run(MercatorApplication.class, args);
	}

}
