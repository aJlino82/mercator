package br.com.mercator.shared;

import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.branding")
public record BrandingProperties(
		String name,
		String businessName,
		String logoUrl,
		Map<String, String> labels) {

	public BrandingProperties {
		labels = labels == null ? Map.of() : Map.copyOf(labels);
	}

	public String label(String key) {
		return labels.getOrDefault(key, key);
	}

}
