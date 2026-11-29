# Mercator — orquestrador

Sistema de vendas genérico para pequenos negócios; esta instância é a lanchonete (nome/labels configuráveis em `app.branding`). Java 25 + Spring Boot 4 + Spring Modulith, pacote `br.com.mercator`. Pagamentos via Mercado Pago (fase de payments).

## Comece por aqui (qualquer PC)

1. Leia `brains/snackflow/status.md`: o que está em andamento, pronto para revisar, commitado e as decisões pendentes.
2. Rode `git status` e `git log --oneline -5` para confirmar que o status bate com o repositório.
3. Só então continue. Detalhes de fases em `brains/snackflow/roadmap.md`.

## Cérebros (vault Obsidian)

Conhecimento fica fora do repo, em `d:\devprojects\java\lanches\brains\` (pasta irmã de `lanches\`). Leia o `_index.md` do cérebro antes de abrir notas; não varra o vault.

- `brains/development/`: tecnologias (Spring, Modulith, JPA, Mercado Pago).
- `brains/snackflow/`: o projeto (status, escopo, módulos, eventos, estados, ADRs, roadmap).

A memória automática do Claude fica no perfil de cada PC e **não** é fonte de verdade. Tudo que precisa sobreviver vai para este arquivo ou para o vault.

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
- O orquestrador confere todo resultado de agente rodando o build ele mesmo antes de reportar.

## Status e passagem de bastão

- **Só o orquestrador edita `brains/snackflow/status.md`** (agentes não, para evitar conflito). Atualize ao delegar (`em andamento`), ao receber o resultado (`pronto para revisar`), no commit (`commitado`) e ao fim da sessão.
- Cada entrada do log: data, PC, quem (orquestrador / agente), o quê, estado, resultado do build.
- Se o status disser `em andamento` mas nenhuma sessão estiver rodando, o agente morreu com a sessão: confira `git status`, rode o build e decida se refaz ou conclui.

## Vários PCs (2 desktops + notebook, mesma rede)

- A pasta `d:\devprojects\java\lanches\` (com `lanches\` e `brains\`) é compartilhada. **Trabalhe em um PC por vez**: dois VS Code/Claude na mesma pasta brigam por `target/`, lock do Git e arquivos editados.
- Antes de trocar de PC: deixe nada `em andamento`, atualize o `status.md` e, se possível, commite.
- Cada PC precisa do mesmo JDK no mesmo caminho (abaixo) e de acesso a um Postgres com `commerce_db` (local em cada PC, ou `DB_HOST` apontando para o PC que tem o banco). O `.env` vale para todos os PCs que leem a pasta; se um PC usar outro banco, defina `DB_*` como variável de ambiente nele (tem prioridade sobre o `.env`).
- Se o caminho da pasta mudar num PC (outro drive ou caminho de rede), ajuste o caminho do vault acima.

## Regras do projeto

- Agentes escrevem o código; o usuário revisa (ADR-009). Entregas pequenas e didáticas, com resumo do que foi feito e por quê.
- Design: Spring Modulith idiomático (ADR-012): módulo plano, `public` só a API, resto package-private; eventos em `events/` (`@NamedInterface`); um repositório Spring Data por agregado.
- Princípios: SOLID, design patterns, clean code, REST nível 2 (ADR-007), ProblemDetail com código de erro.
- Soft delete com `@SoftDelete` (`deleted_at`) em toda entidade, índices únicos parciais (ADR-011). Exceção: razões imutáveis (ex.: `StockMovement`, ADR-013).
- Toda venda aponta para uma variação (SKU) (ADR-010).
- Uma coisa de cada vez: não adicionar dependências ao `pom.xml` sem pedido.
- Persistência: JPA + Flyway + Postgres, sem Docker/Testcontainers (ADR-008). Nunca editar migration já aplicada; sempre criar a próxima `Vn`.
- Fronteiras do Modulith: módulo não acessa internos/repositórios de outro; comunicação por eventos ou API pública do módulo.
- Dinheiro em `BigDecimal`; total calculado no backend; status do pedido separado do status do pagamento.
- Segredos só por variável de ambiente ou `.env` (fora do Git). Nunca ler nem imprimir o `.env`; nunca adivinhar credenciais.
- Commits só quando o usuário pedir e só no nome dele: sem linhas `Co-Authored-By` ou atribuição ao Claude.
- Decisão nova vira ADR em `brains/snackflow/decisions/` (proposta até o usuário aceitar).

## Ambiente

- Windows. JDK: `C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot` (JAVA_HOME de usuário e `.vscode/settings.json` apontam para ele; instalar igual em cada PC).
- Build: `./mvnw clean test`. Se o shell tiver outro JAVA_HOME, prefixe `JAVA_HOME="C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot"`.
- Banco: PostgreSQL 16 (serviço `postgresql-x64-16`), banco `commerce_db`, configurado por `.env` na raiz (modelo `.env.example`). Testes com banco rodam só se houver `.env` ou `DB_HOST`/`DB_URL` (`@EnabledIfDatabaseConfigured`); sem banco ficam pulados.
- Config em `application.yml` (UTF-8). Não usar `.properties` (ISO-8859-1 quebra acentos).
- Não deixe o shell parado dentro de uma pasta que será movida/apagada (trava a operação no Windows).
