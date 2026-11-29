package app.commerce;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import app.commerce.shared.BrandingProperties;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
class CommerceApplicationTests {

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
