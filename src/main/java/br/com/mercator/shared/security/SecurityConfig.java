package br.com.mercator.shared.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SecurityConfig {

	// TODO (fase futura): autenticação e autorização por perfil (ex.: ADMIN gerencia o catálogo,
	// ATENDENTE vende). Por enquanto a API está aberta; NÃO usar assim em produção.
	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) {
		http
				.csrf(AbstractHttpConfigurer::disable) // API stateless, sem cookie de sessão
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/api/**", "/actuator/health", "/actuator/health/**").permitAll()
						.anyRequest().authenticated());
		return http.build();
	}

}
