# Proposal Management

Aplicação de estudo para praticar **Spring Security** em uma API REST com autenticação, autorização por perfil e persistência de propostas. O projeto também exercita Spring Boot, Spring Data JPA, MySQL e separação de responsabilidades entre domínio, aplicação e infraestrutura.

> **Finalidade:** este projeto é didático. As credenciais de demonstração, a configuração de segurança e o gerenciamento do banco não devem ser usados como estão em produção.

## O que a aplicação faz

- Autentica usuários por nome de usuário e senha usando o endpoint `POST /api/auth/login`.
- Armazena as senhas dos usuários de demonstração com BCrypt.
- Mantém a autenticação em uma sessão HTTP (cookie `JSESSIONID`); **não** emite JWT.
- Permite que usuários com perfil `ROLE_INFLUENCER` criem propostas e vejam apenas as próprias propostas.
- Permite que usuários com perfil `ROLE_BRAND` vejam todas as propostas, mas não criem propostas.
- Persiste usuários e propostas em MySQL.

### Perfis de demonstração

Os usuários são inseridos automaticamente na inicialização somente quando a tabela de usuários está vazia:

| Usuário | Senha | Perfil |
|---|---|---|
| `fitness+_vibe` | `password` | `ROLE_INFLUENCER` |
| `tech_influencer` | `password` | `ROLE_INFLUENCER` |
| `brand` | `password` | `ROLE_BRAND` |

Não há endpoint de cadastro de usuários. Esses dados são exclusivamente para facilitar testes locais.

## Tecnologias e requisitos

- JDK 25
- Docker com Docker Compose v2
- Gradle Wrapper incluído no projeto (Gradle 9.9.2)
- Spring Boot 4.2.0, Spring Security, Spring Web e Spring Data JPA
- MySQL 9.6

Confira as instalações:

```shell
java -version
docker --version
docker compose version
```

## Executar localmente

Abra um terminal na raiz do projeto, onde estão `build.gradle` e `docker-compose.yaml`.

1. Inicie o banco:

   ```shell
   docker compose up -d database
   ```

   O serviço publica o MySQL em `localhost:3307`, cria o banco `proposals` e aguarda ficar saudável. Para o ambiente local, o Compose configura o usuário `app` e a senha `app`.

2. Configure a conexão e inicie a aplicação.

   **PowerShell (Windows):**

   ```powershell
   $env:SPRING_DATASOURCE_URL = "jdbc:mysql://localhost:3307/proposals"
   $env:SPRING_DATASOURCE_USERNAME = "app"
   $env:SPRING_DATASOURCE_PASSWORD = "app"
   .\gradlew.bat bootRun
   ```

   **Linux/macOS:**

   ```shell
   export SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3307/proposals
   export SPRING_DATASOURCE_USERNAME=app
   export SPRING_DATASOURCE_PASSWORD=app
   ./gradlew bootRun
   ```

   A API ficará disponível em `http://localhost:8080`. O Spring Boot também inclui integração com Docker Compose no ambiente de desenvolvimento; subir o banco manualmente e informar a conexão explicitamente, como acima, deixa claro o pré-requisito do banco.

Para encerrar o banco, use `docker compose down`. O Compose mantém o volume de dados, mas isso **não** significa que os dados da aplicação serão preservados: o Hibernate está configurado com `spring.jpa.hibernate.ddl-auto=create` e recria as tabelas ao iniciar a aplicação. Essa configuração é conveniente para estudo, mas apaga os dados das tabelas gerenciadas pelo Hibernate a cada inicialização. Não use `docker compose down -v` a menos que queira remover também o volume do banco.

## Como a segurança funciona

1. `RestUsernamePasswordAuthenticationFilter` intercepta `POST /api/auth/login`, lê `username` e `password` do JSON e cria um token de autenticação não autenticado.
2. O `AuthenticationManager` delega a busca do usuário a `JpaUserDetailsService`, que consulta o repositório JPA.
3. O Spring Security compara a senha enviada com o hash BCrypt armazenado.
4. Após autenticar, a aplicação responde com HTTP 200 e mantém o contexto de segurança na sessão HTTP. Use o cookie recebido nas próximas chamadas.
5. A configuração permite acesso sem autenticação a `/api/auth/**` e exige autenticação para as demais rotas. A autorização por perfil é aplicada nos métodos dos controllers com `@PreAuthorize`.

O nome dos perfis no enum inclui o prefixo `ROLE_`. Por isso, as regras `hasRole('INFLUENCER')` e `hasRole('BRAND')` correspondem a `ROLE_INFLUENCER` e `ROLE_BRAND`.

## Endpoints

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/api/auth/login` | Público | Autentica e inicia uma sessão |
| `GET` | `/` | Autenticado | Retorna uma mensagem com o ID do usuário |
| `GET` | `/influencer` | `ROLE_INFLUENCER` | Rota de demonstração para influenciadores |
| `GET` | `/brand` | `ROLE_BRAND` | Rota de demonstração para marcas |
| `POST` | `/proposals` | `ROLE_INFLUENCER` | Cria uma proposta para o usuário autenticado |
| `GET` | `/proposals` | `ROLE_INFLUENCER` ou `ROLE_BRAND` | Lista as propostas permitidas para o perfil |

### Exemplos com `curl`

Os exemplos abaixo funcionam em uma única linha no PowerShell e em shells Unix. No Windows, use `curl.exe`; no Linux/macOS, substitua por `curl`.

Autentique um influenciador e guarde o cookie da sessão:

```shell
curl.exe -i -c influencer-cookies.txt -H "Content-Type: application/json" -d '{"username":"fitness+_vibe","password":"password"}' http://localhost:8080/api/auth/login
```

Crie uma proposta e liste as propostas visíveis para esse influenciador:

```shell
curl.exe -i -b influencer-cookies.txt -H "Content-Type: application/json" -d '{"title":"Campanha de demonstração","description":"Proposta criada para testar a API"}' http://localhost:8080/proposals
curl.exe -i -b influencer-cookies.txt http://localhost:8080/proposals
```

Autentique uma marca com outro arquivo de cookies e liste todas as propostas:

```shell
curl.exe -i -c brand-cookies.txt -H "Content-Type: application/json" -d '{"username":"brand","password":"password"}' http://localhost:8080/api/auth/login
curl.exe -i -b brand-cookies.txt http://localhost:8080/proposals
```

Uma resposta de proposta tem este formato:

```json
{
  "id": "uuid-da-proposta",
  "title": "Campanha de demonstração",
  "description": "Proposta criada para testar a API",
  "owner": {
    "id": "uuid-do-usuario",
    "name": "fitness+_vibe"
  }
}
```

Sem autenticação, uma rota protegida exige login. Se um usuário autenticado não tiver o perfil exigido, a chamada é negada. Como exercício, compare a listagem feita por `fitness+_vibe`, `tech_influencer` e `brand`, e tente criar uma proposta autenticado como marca.

## Como o código está organizado

O código fica em `src/main/java/springsecurity/proposalmanagement`:

- `auth/domain`: enumeração dos perfis de usuário.
- `auth/infrastructure`: entidade JPA de usuário, repositório, integração com `UserDetailsService`, filtro de login e configuração de segurança.
- `proposal/domain`: conceitos de domínio (`Proposal`, `Owner` e identificadores) e contrato do repositório.
- `proposal/application`: casos de uso para criar e listar propostas, além dos objetos de entrada e saída.
- `proposal/application/list`: estratégias para listar propostas próprias (`OWN`) ou todas (`ALL`), escolhidas conforme o perfil.
- `proposal/infrastructure`: controller REST, formatos HTTP, entidade JPA e implementação do repositório.

O fluxo de criação passa do controller para `CreateProposalUseCase`, que transforma a entrada em entidade de domínio e persiste pelo contrato `ProposalRepository`. Para listar, `ListProposalUseCase` seleciona uma estratégia de acesso e a implementação JPA consulta as propostas correspondentes.

## Executar os testes

O teste existente, `ProposalManagementApplicationTests.contextLoads`, verifica se o contexto do Spring inicia; ele ainda não testa os fluxos de autenticação ou de propostas. Como o contexto precisa do MySQL e os testes não recebem a conexão automaticamente, mantenha o banco iniciado e defina as variáveis de conexão antes de executar.

**PowerShell (Windows):**

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://localhost:3307/proposals"
$env:SPRING_DATASOURCE_USERNAME = "app"
$env:SPRING_DATASOURCE_PASSWORD = "app"
.\gradlew.bat test
```

**Linux/macOS:**

```shell
SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3307/proposals \
SPRING_DATASOURCE_USERNAME=app \
SPRING_DATASOURCE_PASSWORD=app \
./gradlew test
```

Para compilar sem executar os testes, use `.\gradlew.bat compileJava` no Windows ou `./gradlew compileJava` no Linux/macOS.

## Escopo e limitações didáticas

- O CSRF está desabilitado para simplificar os exercícios com a API. Em uma aplicação com autenticação por sessão, avalie cuidadosamente a proteção CSRF antes de uma implantação real.
- As credenciais e senhas do Docker Compose são fixas e conhecidas.
- O schema é recriado na inicialização; não há migrações de banco configuradas.
- O teste atual valida somente a inicialização do contexto; cenários de login, sessão, autorização e persistência ainda precisam de testes próprios.
- A API não tem validação de entrada ou tratamento de erros customizado para os dados das propostas.

Essas escolhas são intencionais para manter o foco no aprendizado de Spring Security e devem ser revistas antes de qualquer uso fora de um ambiente local de estudo.
