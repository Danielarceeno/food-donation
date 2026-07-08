# Guia de Contribuição

Obrigado pelo interesse em contribuir com o DonationApp!

## Como contribuir

1. Faça um _fork_ deste repositório.
2. Crie uma branch a partir de `master`: `git checkout -b feature/nome-da-feature`.
3. Faça suas alterações seguindo os padrões abaixo.
4. Garanta que a build passa localmente: `./mvnw verify`.
5. Abra um _Pull Request_ descrevendo o que mudou e por quê.

## Padrões de commit

Usamos [Conventional Commits](https://www.conventionalcommits.org/pt-br/):

- `feat:` nova funcionalidade
- `fix:` correção de bug
- `test:` adição ou ajuste de testes
- `docs:` mudanças de documentação
- `ci:` mudanças de pipeline
- `refactor:` refatoração sem mudança de comportamento
- `chore:` tarefas de manutenção

## Padrões de código

- Java 17, Spring Boot 3.
- Camadas: `controller` → `service` → `repository`; DTOs mapeados com MapStruct.
- Toda mudança de esquema de banco deve vir em uma nova migration Flyway (`src/main/resources/db/migration`), nunca editando migrations já aplicadas.
- Novas funcionalidades devem vir acompanhadas de testes (`./mvnw verify` roda testes unitários e de integração).

## Reportando problemas

Use os templates de issue do repositório. Para vulnerabilidades de segurança, veja [SECURITY.md](SECURITY.md) — não abra issue pública.
