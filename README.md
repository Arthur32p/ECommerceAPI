# 🛒 E-Commerce API

API RESTful para gerenciamento de e-commerce, desenvolvida com **Java 21** e **Spring Boot 3**, estruturada como um **Monólito Modular** com fronteiras arquiteturais validadas automaticamente via **ArchUnit**.

O sistema contempla todo o fluxo de compras: gerenciamento de catálogo de produtos, controle de estoque, carrinho de compras, checkout transacional com **Stripe** (com suporte a Webhooks) e segurança via **Spring Security** com **JWT**.

## 🛠️ Tecnologias Utilizadas

- **Linguagem:** Java 21
- **Framework:** Spring Boot 3
- **Persistência e Dados:** Spring Data JPA, Hibernate, PostgreSQL
- **Segurança:** Spring Security, JSON Web Token (JWT)
- **Integração de Pagamentos:** Stripe API (Checkout e Webhooks)
- **Qualidade e Arquitetura:** ArchUnit (JUnit 5)
- **Validação e Utilitários:** Bean Validation (`@Valid`), Lombok
- **DevOps e Infraestrutura:** Docker, Docker Compose, Git

## 🏗️ Arquitetura (Monólito Modular)

O projeto é organizado em módulos isolados por domínio de negócio (`auth`, `produto`, `carrinho`, `pedido`, `pagamento` e `shared`), preparados para uma eventual extração física para microsserviços:

- **Isolamento de Repositórios:** cada módulo é o único responsável por acessar seu próprio repositório. A comunicação entre domínios ocorre exclusivamente via contratos de serviço e DTOs (ex.: `ProdutoResumoDto`).
- **Desacoplamento de Entidades JPA e Padrão Snapshot:** relacionamentos `@ManyToOne` entre domínios distintos foram substituídos por identificadores lógicos (`UUID userId`, `UUID produtoId`). `ItemCarrinho` e `ItemPedido` armazenam snapshots dos dados no momento da ação (`nomeProduto` e `precoUnitario`), preservando a integridade histórica independentemente de alterações futuras no catálogo.
- **Inversão de Dependência no Tratamento de Erros:** exceções de domínio (`CarrinhoVazioException`, `EstoqueInsuficienteException`) estendem uma `BusinessException` localizada em `shared`, evitando ciclos de dependência no `GlobalExceptionHandler`.
- **Governança Automatizada (ArchUnit):** a classe `ArchitectureTest` executa verificações no build (`./mvnw test`) para garantir:
  - Ausência de ciclos de dependência entre módulos.
  - Bloqueio de acesso direto a repositórios externos por `pedido` e `carrinho`.
  - Bloqueio de dependência direta de entidades JPA externas (`produto.model`, `auth.model`).

## 🚀 Recursos da API

### 🛡️ Segurança e Autenticação

- Autenticação stateless via JWT.
- Controle de acesso baseado em perfis/roles (ex.: `ROLE_CLIENTE`, `ROLE_ADMIN`).
- Criptografia de senhas com `BCryptPasswordEncoder`.

### 🛍️ Regras de Negócio e Checkout

- **Catálogo de Produtos:** operações de CRUD com controle automático de status (inativação automática ao zerar o estoque).
- **Carrinho de Compras:** adição, remoção, atualização de quantidade e cálculo dinâmico do valor total.
- **Processamento de Checkout:**
  - Validação de estoque centralizada no módulo `produto`.
  - Snapshot de nome e preço dos produtos no momento da compra.
  - Baixa de estoque transacional e limpeza do carrinho via contrato de serviço.
  - Geração de sessão de pagamento via Stripe API.

### 🔄 Webhooks (Stripe)

- Endpoint dedicado para recepção de notificações assíncronas do Stripe.
- Validação do cabeçalho de assinatura (`Stripe-Signature`).
- Atualização automática do status do pedido (de `PENDENTE` para `PAGO`) na confirmação do pagamento.

### ⚠️ Tratamento Global de Exceções

- Tratamento centralizado via `@RestControllerAdvice` (`GlobalExceptionHandler`), utilizando a `BusinessException` base.
- Padronização das respostas de erro com o DTO `ErrorResponse`, com suporte a `FieldErrorDto` para falhas de validação.
- Mapeamento dos códigos de status HTTP apropriados (`400`, `401`, `402`, `403`, `404`, `409`, `500`).

## 📑 Principais Endpoints

| Módulo   | Método | Endpoint           | Descrição                                          | Acesso           |
|----------|--------|--------------------|----------------------------------------------------|------------------|
| Auth     | POST   | `/auth/login`      | Autenticação e geração de token JWT                | Público          |
| Auth     | POST   | `/auth/register`   | Cadastro de novo usuário                           | Público          |
| Produtos | GET    | `/produtos`        | Listagem de produtos ativos                        | Público          |
| Produtos | POST   | `/produtos`        | Cadastro de produto                                | Admin            |
| Carrinho | GET    | `/carrinho`        | Visualizar carrinho do usuário autenticado         | Cliente          |
| Carrinho | POST   | `/carrinho/itens`  | Adicionar produto ao carrinho                      | Cliente          |
| Carrinho | DELETE | `/carrinho`        | Limpar itens do carrinho                           | Cliente          |
| Checkout | POST   | `/checkout`        | Processar pedido e gerar link de pagamento Stripe  | Cliente          |
| Webhook  | POST   | `/webhooks/stripe` | Processar eventos assíncronos do Stripe            | Público (Stripe) |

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

**2. Configurar as variáveis de ambiente:**

Crie ou ajuste o arquivo `application.yaml` (ou as variáveis de sistema) com suas credenciais:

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

Exemplo de arquivo `.env`:

```env
STRIPE_SECRET_KEY=sk_test_...
STRIPE_WEBHOOK_SECRET=whsec_...
```

**3. Subir o banco de dados com Docker:**

```bash
docker-compose up -d
```

**4. Executar os testes (incluindo ArchUnit):**

```bash
./mvnw test
```

**5. Executar a aplicação:**

```bash
./mvnw spring-boot:run
```

A API estará acessível em `http://localhost:8080`.
