package br.com.mercator.support;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;

/** Condição JUnit 5 por trás de {@link EnabledIfDatabaseConfigured}. */
class DatabaseConfiguredCondition implements ExecutionCondition {

	@Override
	public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
		if (Files.isRegularFile(Path.of(".env"))) {
			return ConditionEvaluationResult.enabled("Arquivo .env encontrado");
		}
		if (Stream.of("DB_HOST", "DB_URL").anyMatch(DatabaseConfiguredCondition::isSet)) {
			return ConditionEvaluationResult.enabled("DB_HOST/DB_URL definida no ambiente");
		}
		return ConditionEvaluationResult.disabled("Sem .env nem DB_HOST/DB_URL: banco não configurado");
	}

	private static boolean isSet(String name) {
		String value = System.getenv(name);
		return value != null && !value.isBlank();
	}

}
