package br.com.mercator.support;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Habilita o teste só quando há banco configurado: arquivo .env na raiz do projeto
 * ou variável de ambiente DB_HOST/DB_URL. Sem isso o teste é ignorado (não falha).
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.TYPE, ElementType.METHOD })
@ExtendWith(DatabaseConfiguredCondition.class)
public @interface EnabledIfDatabaseConfigured {
}
