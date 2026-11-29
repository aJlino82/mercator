package br.com.mercator;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import br.com.mercator.shared.BrandingProperties;
import br.com.mercator.support.EnabledIfDatabaseConfigured;

@SpringBootTest
@EnabledIfDatabaseConfigured
class MercatorApplicationTests {

	@Autowired
	BrandingProperties branding;

	@Test
	void contextLoads() {
	}

	@Test
	void bindsDefaultBranding() {
		assertEquals("Lanchonete", branding.name());
		assertEquals("Cardápio", branding.label("catalog"));
		assertEquals("unknown", branding.label("unknown"));
	}

}
