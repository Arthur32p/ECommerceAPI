# 🛒 E-Commerce API

API RESTful completa para gerenciamento de e-commerce, desenvolvida com **Java 21** e **Spring Boot 3**. O sistema contempla todo o fluxo de compras: gerenciamento de catálogo de produtos, controle de estoque, carrinho de compras, checkout transacional com **Stripe** (suporte a Webhooks) e segurança via **Spring Security** com **JWT**.

## 🛠️ Tecnologias Utilizadas

- **Linguagem:** Java 21
- **Framework:** Spring Boot 3
- **Persistência & Dados:** Spring Data JPA, Hibernate, PostgreSQL
- **Segurança:** Spring Security, JSON Web Token (JWT)
- **Integração de Pagamentos:** Stripe API (Checkout & Webhooks)
- **Validação & Utilitários:** Bean Validation (`@Valid`), Lombok
- **DevOps & Infraestrutura:** Docker, Docker Compose, Git

## 🚀 Arquitetura e Recursos da API

### 🛡️ Segurança & Autenticação

- Autenticação stateless via JWT.
- Controle de acesso baseado em perfis/roles (ex: `ROLE_CLIENTE`, `ROLE_ADMIN`).
- Criptografia de senhas com `BCryptPasswordEncoder`.

### 🛍️ Regras de Negócio & Checkout

- **Catálogo de Produtos:** Operações de CRUD com controle automático de status (inativação automática ao zerar o estoque).
- **Carrinho de Compras:** Adição, remoção e cálculo dinâmico do valor total do carrinho.
- **Processamento de Checkout:**
  - Garantia de snapshot do preço dos produtos no momento da compra.
  - Baixa de estoque transacional e esvaziamento do carrinho após a criação do pedido.
  - Geração de sessão de pagamento via Stripe API.

### 🔄 Webhooks (Stripe)

- Endpoint dedicado para recepção de notificações assíncronas do Stripe.
- Validação do cabeçalho de assinatura (`Stripe-Signature`).
- Atualização automática do status do pedido (de `PENDENTE` para `PAGO`) na confirmação de pagamento.

### ⚠️ Tratamento Global de Exceções

- Tratamento centralizado via `@RestControllerAdvice`.
- Padronização de respostas de erro utilizando DTO `ErrorResponse` com suporte a `FieldErrorDto` para falhas de validação.
- Mapeamento de códigos de status HTTP apropriados (`400`, `401`, `403`, `404`, `409`, `402`, `500`).

## 📑 Principais Endpoints

| Módulo    | Método | Endpoint          | Descrição                                   | Acesso           |
|-----------|--------|-------------------|----------------------------------------------|------------------|
| Auth      | POST   | `/auth/login`     | Autenticação e geração de token JWT           | Público          |
| Auth      | POST   | `/auth/register`  | Cadastro de novo usuário                      | Público          |
| Produtos  | GET    | `/produtos`       | Listagem de produtos ativos                   | Público          |
| Produtos  | POST   | `/produtos`       | Cadastro de produto                           | Admin            |
| Carrinho  | GET    | `/carrinho`       | Visualizar carrinho do usuário autenticado    | Cliente          |
| Carrinho  | POST   | `/carrinho/itens` | Adicionar produto ao carrinho                 | Cliente          |
| Carrinho  | DELETE | `/carrinho`       | Limpar itens do carrinho                      | Cliente          |
| Checkout  | POST   | `/checkout`       | Processar pedido e gerar link de pagamento Stripe | Cliente      |
| Webhook   | POST   | `/webhooks/stripe`| Processar eventos assíncronos do Stripe       | Público (Stripe) |

## ⚙️ Como Executar o Projeto

### Pré-requisitos

- Java 21 instalado.
- Docker e Docker Compose configurados.
- Chaves de API do Stripe (Chave Secreta e Segredo do Webhook).

### Passo a Passo

**1. Clonar o repositório:**

```bash
git clone https://github.com/arthur32p/ECommerceAPI.git
cd ECommerceAPI
```

**2. Configurar as Variáveis de Ambiente:**

Crie ou ajuste o arquivo `application.yaml` (ou variáveis de sistema) com suas credenciais:

```yaml
# Banco de Dados
  spring:
    datasource:
      url: jdbc:postgresql://localhost:5432/ecommerce_db
      username: postgres
      password: postgres

# JWT
  api:
    security:
      token:
        secret: ${JWT_SECRET:my-secret-key}

# Stripe
  stripe:
    api-key: ${STRIPE_SECRET_KEY}
    webhook-secret: ${STRIPE_WEBHOOK_SECRET}
```
```env
# .env
STRIPE_SECRET_KEY=sk_test_...
STRIPE_WEBHOOK_SECRET=whsec_...
```

**3. Subir o Banco de Dados com Docker:**

```bash
docker-compose up -d
```

**4. Executar a Aplicação:**

```bash
./mvnw spring-boot:run
```

A API estará acessível em **http://localhost:8080**.
