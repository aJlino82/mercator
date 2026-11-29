# SnackFlow — orquestrador

Sistema de gestão de lanchonete. Java 25 + Spring Boot 4 + Spring Modulith (monolito modular). Pagamentos via Mercado Pago (Fase 6).

## Cérebros (vault Obsidian)

Conhecimento fica fora do repo, em `d:\devprojects\java\lanches\brains\`. Leia o `_index.md` do cérebro antes de abrir notas; não varra o vault.

- `brains/development/`: tecnologias (Spring, Modulith, JPA, Mercado Pago).
- `brains/snackflow/`: o projeto (escopo, módulos, eventos, estados, ADRs, roadmap).

## Delegação por custo (economizar ao máximo)

Escolha sempre o agente mais barato capaz de fazer a tarefa:

| Agente | Custo | Quando |
|---|---|---|
| `builder-haiku` | muito baixo | Mecânico e especificado: arquivos, notas, boilerplate, configs, buscas |
| `dev-sonnet` | médio | Código, testes, revisão do código do usuário, integração |
| `architect-opus` | alto | Só decisões de arquitetura, ADRs, bugs difíceis |

Regras de economia:
- Dê ao agente a tarefa completa e os caminhos exatos dos arquivos; peça resposta curta.
- Não repasse contexto que o agente pode ler sozinho num arquivo.
- Tarefas independentes em paralelo; nunca dois agentes no mesmo arquivo.
- Se o haiku devolver dúvida, decida e devolva; só suba de nível se falhar.
- Continuação do mesmo assunto: continue a execução anterior do agente (já tem o contexto). Assunto novo: execução nova.
- Edição trivial (status de ADR, linha de índice): o orquestrador faz direto; abrir agente custa mais que a tarefa.
- Ao mudar a estratégia, avise o usuário em uma ou duas linhas (ele quer aprender para os próximos projetos).

## Regras do projeto

- Agentes escrevem o código; o usuário revisa (ADR-009). Entregas pequenas e didáticas, com resumo do que foi feito e por quê.
- Princípios: SOLID, design patterns, clean code, Clean Architecture por módulo (ADR-006), REST nível 2 (ADR-007).
- Uma coisa de cada vez: não adicionar dependências ao `pom.xml` sem pedido.
- Persistência: JPA + Flyway + Postgres local, sem Docker/Testcontainers (ADR-008). Banco via `DB_URL`/`DB_USERNAME`/`DB_PASSWORD`.
- Fronteiras do Modulith: módulo não acessa internos/repositórios de outro; comunicação por eventos ou API pública do módulo.
- Dinheiro em `BigDecimal`; total calculado no backend; status do pedido separado do status do pagamento.
- Segredos só por variável de ambiente.
- Decisão nova vira ADR em `brains/snackflow/decisions/` (proposta até o usuário aceitar).

## Ambiente

- Windows. Único JDK: `C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot` (JAVA_HOME de usuário e `.vscode/settings.json` apontam para ele).
- Build: `./mvnw clean test`. Se um shell antigo ainda tiver JAVA_HOME do Corretto 21, prefixe `JAVA_HOME="C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot"`.
- Config em `application.yml` (UTF-8). Não usar `.properties` (ISO-8859-1 quebra acentos).
