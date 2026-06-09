# Hukopets Manager

Aplicação web para gestão de produtos e fornecedores da loja Hukopets.

## Funcionalidades

- 📊 **Dashboard** — visão geral de produtos, importações e loja Shopify
- 📦 **Produtos** — lista, pesquisa e filtros por fornecedor e estado
- ⬇️ **Importação** — importar produtos da Hofman e BigBuy com tradução automática PT-PT
- 🏭 **Fornecedores** — gestão de fornecedores (Hofman, BigBuy, Prodac)

## Tecnologias

- Java 21 + Spring Boot 3
- Thymeleaf (templates server-side)
- PostgreSQL
- Docker + Docker Compose

## Arrancar

```bash
docker compose up --build
```

A aplicação fica disponível em http://localhost:8080

## Configuração

As credenciais estão no `docker-compose.yml`. Para alterar:

| Variável | Descrição |
|---|---|
| `HOFMAN_API_KEY` | API key da Hofman Animal Care |
| `SHOPIFY_STORE` | Domínio myshopify da loja |
| `SHOPIFY_TOKEN` | Access token Shopify |
| `BIGBUY_API_KEY` | API key BigBuy |

## Estrutura

```
src/main/java/com/hukopets/
├── controller/     — Controllers Spring MVC
├── service/        — Lógica de negócio (Hofman, Shopify, Tradução)
├── model/          — Entidades JPA
├── repository/     — Spring Data repositories
└── scheduler/      — Tarefas agendadas
```
