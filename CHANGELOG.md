# Changelog

Todas as mudanças notáveis deste projeto serão documentadas neste arquivo.

O formato é baseado em [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/)
e este projeto adere ao [Versionamento Semântico](https://semver.org/lang/pt-BR/).

## [Unreleased]

### Added
- Arquivo `LICENSE` (MIT), `CHANGELOG.md`, `CONTRIBUTING.md`, `SECURITY.md` e templates de PR/issue.
- Dependabot para atualizações automáticas de dependências Maven e GitHub Actions.
- Teste de integração com Testcontainers (PostgreSQL real) validando as migrations Flyway.
- Gate mínimo de cobertura de código (JaCoCo) na build.
- Healthcheck e usuário não-root no container da aplicação.

### Changed
- Pacote base renomeado de `com.example.donation` para `com.donation` (alinhado ao `groupId`).
- Endpoints de teste (`/api/test-email`) restritos ao profile `dev`.
- GitHub Actions atualizadas para versões com Node.js 24.
- Log do Flyway em nível DEBUG movido para o profile `dev`.

### Fixed
- `mvnw` sem permissão de execução no repositório (CI falhava com exit code 126).

## [0.1.0] - 2026-07-07

### Added
- API REST para usuários (DOADOR, INSTITUICAO, ADMIN), itens solicitados e doações.
- Autenticação JWT com Spring Security e recuperação de senha por e-mail.
- Migrations versionadas com Flyway (V1–V7).
- Documentação OpenAPI/Swagger, Actuator, profiles `dev`/`prod`.
- Pipeline de CI no GitHub Actions com testes e relatório de cobertura JaCoCo.
- Docker multi-stage e docker-compose com PostgreSQL.
