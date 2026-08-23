<div align="center">

# AiSpringApi

**API para registrar e consultar transações financeiras por JSON ou por voz.**

[![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.0.5-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring_AI-2.0.0--M4-6DB33F?logo=spring&logoColor=white)](https://spring.io/projects/spring-ai)
[![Gradle](https://img.shields.io/badge/Gradle-9.4.1-02303A?logo=gradle&logoColor=white)](https://gradle.org/)
[![MySQL](https://img.shields.io/badge/MySQL-9.6-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)

</div>

## Visão geral

O AiSpringApi é uma API REST construída com Spring Boot e Spring AI para simplificar o controle de gastos. Além das operações convencionais em JSON, a aplicação recebe uma gravação em português, transcreve o áudio, interpreta a intenção com um modelo da OpenAI e utiliza *tool calling* para registrar ou consultar transações. A resposta desse fluxo é sintetizada em áudio MP3.

O projeto também demonstra uma separação clara entre domínio, casos de uso e infraestrutura, mantendo as regras centrais independentes dos detalhes HTTP e de persistência.

## Sumário

- [Funcionalidades](#funcionalidades)
- [Tecnologias](#tecnologias)
- [Arquitetura](#arquitetura)
- [Como executar](#como-executar)
- [Referência da API](#referência-da-api)
- [Testes](#testes)
- [Estrutura do projeto](#estrutura-do-projeto)
- [Limitações atuais](#limitações-atuais)
- [Como contribuir](#como-contribuir)
- [Autor](#autor)

## Funcionalidades

- Cadastro de transações financeiras por JSON.
- Consulta de transações por categoria.
- Transcrição de áudios em português com OpenAI Whisper.
- Interpretação da solicitação e execução de casos de uso com Spring AI Tools.
- Persistência das transações em MySQL com Spring Data JPA.
- Síntese da resposta em áudio MP3.

## Tecnologias

| Tecnologia | Versão | Responsabilidade |
| --- | --- | --- |
| Java | 25 | Linguagem e toolchain do projeto |
| Spring Boot | 4.0.5 | Aplicação web, configuração e integração com Docker Compose |
| Spring AI | 2.0.0-M4 | Chat, transcrição, síntese de voz e tool calling |
| Gradle | 9.4.1 | Build e gerenciamento de dependências |
| MySQL | 9.6 | Persistência relacional |
| Docker Compose | — | Banco de dados para desenvolvimento local |
| Lombok | 9.2.0 (plugin) | Redução de código repetitivo nos modelos |

## Arquitetura

O código segue uma organização inspirada em arquitetura em camadas:

- **Domain:** representa transações, categorias, identificadores e o contrato do repositório, sem conhecer HTTP ou JPA.
- **Application:** contém os casos de uso para persistir e listar transações, além dos modelos de entrada e saída.
- **Infrastructure:** implementa o acesso ao MySQL com JPA e expõe os casos de uso por meio do controller REST.

### Fluxo da operação por áudio

1. O cliente envia um arquivo para `POST /transactions/ai` como `multipart/form-data`.
2. O modelo Whisper transcreve o áudio em português.
3. O `ChatClient` interpreta a solicitação com base no prompt do sistema.
4. O modelo chama a tool apropriada para registrar ou consultar transações.
5. A operação acessa o MySQL por meio do repositório JPA quando necessário.
6. A resposta textual é convertida em voz pelo modelo TTS da OpenAI.
7. A API devolve o resultado como arquivo MP3.

## Como executar

### Pré-requisitos

- [Git](https://git-scm.com/)
- JDK 25
- Docker com Docker Compose
- uma chave válida da OpenAI com acesso aos modelos configurados

O projeto inclui o Gradle Wrapper, portanto não é necessário instalar o Gradle globalmente.

### 1. Clone o repositório

```bash
git clone git@github.com:devpedropavanello/AiSpringApi.git
cd AiSpringApi
```

### 2. Configure a OpenAI API

No Linux ou macOS:

```bash
export OPENAI_API_KEY="sua-chave-aqui"
```

No PowerShell:

```powershell
$env:OPENAI_API_KEY="sua-chave-aqui"
```

> Nunca versione sua chave da OpenAI. A aplicação lê o valor exclusivamente da variável de ambiente `OPENAI_API_KEY`.

### 3. Inicie o banco de dados

```bash
docker compose up -d
```

O Compose disponibiliza o MySQL em `localhost:3307` e mantém os dados no volume `transaction_data`.

> As credenciais presentes em `compose.yml` são simples e destinadas somente ao desenvolvimento local. Substitua-as por segredos gerenciados antes de usar a aplicação em outro ambiente.

### 4. Inicie a aplicação

No Linux ou macOS:

```bash
./gradlew bootRun
```

A API ficará disponível em `http://localhost:8080`.

Para encerrar o banco local:

```bash
docker compose down
```

Esse comando preserva o volume com os dados. Para evitar perda acidental, a remoção do volume não faz parte do procedimento padrão.

## Referência da API

### Criar uma transação

```http
POST /transactions
Content-Type: application/json
```

O campo `amount` representa o valor em centavos.

Regras de validação:

- `description` é obrigatória e não pode conter apenas espaços;
- `category` é obrigatória e deve ser uma das categorias aceitas;
- `amount` deve ser um número inteiro maior que zero.

```bash
curl -X POST http://localhost:8080/transactions \
  -H "Content-Type: application/json" \
  -d '{"description":"Compra no mercado","category":"GROCERIES","amount":8050}'
```

Resposta: `201 Created`

```json
{
  "id": "73c348f7-b47d-4e70-b721-56f73a65d83c",
  "category": "GROCERIES",
  "description": "Compra no mercado",
  "amount": 8050.0
}
```

> O UUID acima é apenas ilustrativo. Atualmente, o campo `amount` da resposta mantém o valor numérico recebido em centavos.

Quando algum campo é inválido, a API responde com `400 Bad Request` no formato `application/problem+json`:

```json
{
  "type": "about:blank",
  "title": "Invalid request",
  "status": 400,
  "detail": "One or more fields are invalid",
  "instance": "/transactions",
  "errors": {
    "amount": "must be greater than zero"
  }
}
```

### Consultar transações por categoria

```http
GET /transactions/{category}
```

```bash
curl http://localhost:8080/transactions/GROCERIES
```

Resposta: `200 OK`

```json
[
  {
    "id": "73c348f7-b47d-4e70-b721-56f73a65d83c",
    "category": "GROCERIES",
    "description": "Compra no mercado",
    "amount": 8050.0
  }
]
```

Categorias aceitas atualmente:

| Categoria | Uso esperado |
| --- | --- |
| `GROCERIES` | Mercado e mantimentos |
| `PHARMA` | Farmácia e medicamentos |
| `AUTO` | Gastos automotivos |

### Processar uma solicitação por áudio

```http
POST /transactions/ai
Content-Type: multipart/form-data
```

```bash
curl -X POST http://localhost:8080/transactions/ai \
  -F "file=@gravacao.m4a" \
  --output audio.mp3
```

Resposta: `200 OK`, com o conteúdo em áudio MP3 e o cabeçalho de download para `audio.mp3`.

O áudio pode solicitar, por exemplo, o registro de um gasto ou a consulta de transações de uma categoria reconhecida pela aplicação.

## Testes

Com o MySQL local disponível, execute:

```bash
./gradlew test
```

Os testes de integração com chat, transcrição e síntese de voz somente são habilitados quando `OPENAI_API_KEY` possui um valor. Esses testes:

- fazem chamadas reais à API da OpenAI;
- podem consumir créditos da conta;
- dependem da rede e da disponibilidade do serviço externo.

Sem um banco de dados disponível, o teste `BudgetingApplicationTests.contextLoads()` pode falhar durante a criação do contexto Spring.

## Estrutura do projeto

```text
.
├── gradle/wrapper/                    # Gradle Wrapper
├── src/main/java/pavanellodev/AiApi/
│   ├── application/                   # Casos de uso e DTOs da aplicação
│   ├── domain/                        # Modelo e contratos do domínio
│   ├── infrastructure/
│   │   ├── http/                      # Controller e contratos REST
│   │   └── persistence/               # Entidade e repositórios JPA
│   └── AiApiApplication.java          # Ponto de entrada
├── src/main/resources/
│   ├── prompts/system-message.st      # Instruções do assistente financeiro
│   └── application.properties         # Configuração da aplicação e dos modelos
├── src/test/                           # Testes e áudios de integração
├── build.gradle
└── compose.yml
```

## Limitações atuais

- As categorias são fixas em `GROCERIES`, `PHARMA` e `AUTO`.
- A API ainda não possui autenticação nem autorização.
- O schema é atualizado automaticamente com `spring.jpa.hibernate.ddl-auto=update`, abordagem adequada apenas para desenvolvimento.
- O fluxo de voz depende da disponibilidade e dos custos da OpenAI API.
- Não há paginação na consulta de transações.

## Como contribuir

1. Faça um *fork* do repositório.
2. Crie uma branch descritiva: `git switch -c feat/minha-melhoria`.
3. Implemente a alteração preservando a arquitetura existente.
4. Execute `./gradlew test` com as dependências necessárias disponíveis.
5. Envie um pull request explicando o problema resolvido, a solução e as validações realizadas.

Commits no padrão [Conventional Commits](https://www.conventionalcommits.org/) são recomendados, por exemplo:

```text
feat(transaction): adiciona nova categoria
```

## Autor

Desenvolvido por [Pedro Pavanello](https://github.com/devpedropavanello).
