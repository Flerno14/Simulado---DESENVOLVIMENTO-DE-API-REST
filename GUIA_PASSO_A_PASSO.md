# Passo a passo para criar uma API REST com Spring Boot

Neste guia, você vai construir a API na ordem em que uma parte precisa da outra. A **oficina** é o exemplo para pensar o problema. Nos arquivos deste projeto, a **sala** faz o papel da bancada e a **reserva** faz o papel do serviço agendado. Os comandos das etapas 11 e 12 usam salas e reservas e podem ser executados no projeto.

## 1. Descubra o que a aplicação precisa fazer

Leia o enunciado e anote três coisas para cada ação: quem faz o pedido, quais dados informa e o que espera receber. Depois identifique os cadastros e as regras.

| Pergunta | Exemplo na oficina | Decisão que você pode reutilizar |
| --- | --- | --- |
| O que existe independentemente de outra coisa? | Uma bancada pode existir vazia. | Esse cadastro pode ser criado primeiro. |
| O que depende desse cadastro? | Cada serviço acontece em uma bancada. | O serviço recebe o identificador da bancada. |
| O que torna uma solicitação inválida? | Um serviço termina antes de começar. | Compare os dois campos antes de gravar. |
| O que depende de dados já salvos? | Outra pessoa ocupou a bancada no mesmo horário. | Consulte o banco durante a operação de escrita. |
| Que mudança tem significado próprio? | Cancelar libera o período e mantém o histórico. | Modele o cancelamento como mudança de estado. |

**Como conferir a regra:** imagine uma bancada ocupada das 14h às 16h. Um pedido das 15h às 17h deve falhar. Um pedido das 16h às 18h deve passar. Guarde esses dois exemplos para testar no final.

**Exemplo visual — Do pedido à regra de horário.**

```text
“Ana quer usar a sala das 14h às 16h.”
        │
        ├─ Quem solicita?  → Ana, a responsável
        ├─ O que já existe? → A sala
        └─ O que criar?    → Uma reserva ligada à sala

Depois de confirmar a reserva de Ana:
  Novo pedido na mesma sala      Resultado esperado
  15h–17h                        Recusar (uma hora em comum)
  16h–18h                        Aceitar (Ana já terminou)
```

## 2. Escolha uma rota para cada ação

Uma rota é o endereço que o cliente chama. O método HTTP indica a ação. Escreva o método, o endereço, os dados de entrada e a resposta esperada.

| Ação | Requisição | Resultado esperado |
| --- | --- | --- |
| Criar bancada | `POST /bancadas` com os dados do cadastro | `201`, ID gerado e cabeçalho `Location` |
| Consultar uma | `GET /bancadas/{id}` | `200` com o cadastro ou `404` |
| Agendar serviço | `POST /servicos` com `bancadaId` e período | `201` ou `409` se o horário estiver ocupado |
| Listar por critério | `GET /servicos?bancadaId=3&status=AGENDADO` | `200` com um array, inclusive `[]` |
| Substituir dados editáveis | `PUT /servicos/{id}` com todos os campos editáveis | `200`, preservando ID e estado |
| Cancelar | `PATCH /servicos/{id}/cancelamento` | `200` com o novo estado ou `409` se a transição for inválida |

Desenhe também o JSON. Ao agendar um serviço, o cliente informa `"bancadaId": 3`. A API pode buscar o nome e devolver `"bancada": {"id": 3, "nome": "Montagem"}`. No cadastro, o banco gera o ID, e o cabeçalho `Location` indica onde consultar o registro criado. Confira as nove operações reais no [README](README.md).

**Exemplo visual — Da ação à resposta HTTP.** Os IDs 3 e 12 são ilustrativos. Ao executar, use os IDs devolvidos pela sua API.

```text
Ana quer cadastrar a Sala de estudo
  │
  └── POST /salas  (com autenticação)
      {"nome":"Sala de estudo","localizacao":"Bloco A","capacidade":8,"ativa":true}
             │
             ▼
      201 Created
      Location: /salas/3
      {"id":3,"nome":"Sala de estudo","localizacao":"Bloco A","capacidade":8,"ativa":true}
             │
             └── GET /salas/3  →  200 OK com os dados da sala
```

## 3. Crie a estrutura do projeto

1. Instale o JDK 17 ou superior e execute `java -version`.
2. Crie um projeto Maven com empacotamento JAR. Use o [pom.xml](pom.xml) como modelo. Este projeto usa Java 17 e Spring Boot 3.5.7. Em um novo exercício, ajuste `groupId` (organização), `artifactId` (projeto) e o pacote Java.
3. Organize os arquivos como no exemplo abaixo. O código Java fica em `src/main/java`. Configurações e scripts SQL ficam em `src/main/resources`.

```text
pom.xml
mvnw, mvnw.cmd, .mvn/wrapper/
src/main/java/br/edu/simulado/
    Aplicacao.java
    config/       controller/     dto/
    domain/       repository/     service/
src/main/resources/
    application.properties
    db/migration/
```

| Dependência no projeto | Para que serve |
| --- | --- |
| Spring Web | Receber requisições HTTP e devolver JSON |
| Spring Data JPA | Ler e gravar entidades por meio dos repositórios |
| Validation | Conferir os dados recebidos |
| Spring Security | Autenticar quem chama a API |
| Driver PostgreSQL | Conectar o Java ao banco via JDBC |
| `flyway-core` e `flyway-database-postgresql` | Aplicar os scripts SQL em ordem |

Crie a classe principal no pacote acima das camadas. Assim o Spring encontra os componentes nos subpacotes. Use `@SpringBootApplication` e chame `SpringApplication.run(Aplicacao.class, args)` no método `main`. Veja [Aplicacao.java](src/main/java/br/edu/simulado/Aplicacao.java).

**Confira no PowerShell**, na pasta do `pom.xml`. O primeiro comando mostra as versões do Java e do Maven. O segundo compila o código.

```powershell
.\mvnw.cmd -v
.\mvnw.cmd compile
```

O `mvnw.cmd` é o Maven Wrapper para Windows. Para reutilizá-lo em outro projeto, copie `mvnw`, `mvnw.cmd` e a pasta `.mvn/wrapper`. Se já tiver Maven instalado, também pode gerar esses arquivos com `mvn wrapper:wrapper`.

**Exemplo visual — Do arquivo Java à classe compilada.**

```text
Na raiz do projeto
 ├─ pom.xml                      → define Java, dependências e plugins
 ├─ mvnw.cmd                     → executa o Maven no Windows
 └─ src/main/java/br/edu/simulado/
     ├─ Aplicacao.java           → ponto de entrada
     └─ controller/              → subpacote encontrado pelo Spring

PowerShell na raiz
  .\mvnw.cmd compile
        └── target/classes/br/edu/simulado/Aplicacao.class
```

## 4. Conecte a aplicação ao PostgreSQL

1. Inicie o PostgreSQL. No PowerShell, abra o cliente com `psql -U postgres -d postgres`.
2. No prompt do **psql**, execute `CREATE DATABASE reservas;`. Se o banco vazio já existe, use-o. Digite `\q` para voltar ao PowerShell.
3. No **PowerShell**, configure as variáveis abaixo. Use a senha do seu PostgreSQL. Mantenha esse terminal aberto para iniciar a API na etapa 11.

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/reservas'
$env:DB_USER = 'postgres'
$env:DB_PASSWORD = 'sua-senha-do-postgresql'
```

No [application.properties](src/main/resources/application.properties), as propriedades `spring.datasource.*` leem essas variáveis. Se criar um banco chamado `oficina`, ajuste o final de `DB_URL`. O usuário do banco precisa de permissão para criar tabelas. O login de quem **usa a API** será configurado na etapa 10.

**Exemplo visual — Do terminal à conexão com o banco.**

```text
No psql:        CREATE DATABASE reservas;
                                │
No PowerShell:  DB_URL termina em /reservas
                DB_USER e DB_PASSWORD identificam o usuário do banco
                                │
                                ▼
Na aplicação:   application.properties lê as três variáveis
                                │
                                ▼
No PostgreSQL:  conexão com o banco reservas em localhost:5432
```

## 5. Crie as tabelas com o Flyway

Uma *migration* é um arquivo SQL que registra uma mudança no banco. Salve os arquivos em `src/main/resources/db/migration`. Use uma versão e **dois sublinhados** antes da descrição.

**Primeiro, crie a tabela independente.** Uma bancada já pode existir antes do primeiro serviço.

```sql
-- V1__criar_bancadas.sql
CREATE TABLE bancada (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome text NOT NULL,
    ativa boolean NOT NULL
);
```

**Depois, crie a tabela dependente.** Cada serviço guarda o ID de uma bancada existente. Vários serviços podem guardar o mesmo ID. O `CHECK` exige que o início venha antes do fim.

```sql
-- V2__criar_servicos.sql
CREATE TABLE servico (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    bancada_id bigint NOT NULL REFERENCES bancada(id),
    inicio timestamp NOT NULL,
    fim timestamp NOT NULL,
    status varchar(16) NOT NULL CHECK (status IN ('AGENDADO', 'CANCELADO')),
    CHECK (inicio < fim)
);
```

Na inicialização, o Flyway executa as versões pendentes e registra cada versão em `flyway_schema_history`, com um valor de conferência do conteúdo (*checksum*). Para acrescentar um campo depois de aplicar a V2, crie uma V3, por exemplo `V3__adicionar_descricao.sql`. Com `spring.jpa.hibernate.ddl-auto=validate`, o Hibernate confere se as tabelas correspondem às entidades Java.

Compare as duas migrations do projeto. A segunda também cria um índice para ajudar na busca por períodos ocupados. [V1 de salas](src/main/resources/db/migration/V1__criar_salas.sql) e [V2 de reservas](src/main/resources/db/migration/V2__criar_reservas.sql).

**Exemplo visual — Do banco vazio às tabelas relacionadas.**

```text
Banco vazio
  │
  ├─ Flyway aplica V1 → cria sala
  │                     sala.id é a chave primária
  │
  └─ Flyway aplica V2 → cria reserva
                        reserva.sala_id aponta para sala.id

Ao consultar flyway_schema_history após a inicialização:
  version    success
     1          t
     2          t
```

## 6. Represente as tabelas em Java

Na pasta `domain`, crie uma classe para cada tabela. Essa classe é a **entidade**. Use a tabela SQL como referência:

| No banco | Na entidade |
| --- | --- |
| Tabela | Classe com `@Entity` e construtor sem argumentos acessível ao JPA |
| ID `bigint` gerado pelo banco | Campo `Long` com `@Id` e `@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| Data e hora locais | Campo `LocalDateTime` |
| Chave estrangeira `bancada_id` | Campo do tipo `Bancada` com `@ManyToOne` |
| Coluna de estado | Campo de um tipo `enum` |

Na classe do serviço agendado, o relacionamento e o estado inicial ficam assim:

```java
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "bancada_id")
private Bancada bancada;

@Enumerated(EnumType.STRING)
private StatusServico status = StatusServico.AGENDADO;
```

`@JoinColumn` indica qual coluna contém o ID. `optional = false` indica que a bancada é obrigatória. Com `EnumType.STRING`, o banco guarda o nome do estado, mesmo que você reorganize o enum. Crie um método como `cancelar()` para alterar o estado. Veja como isso fica nas classes [Sala.java](src/main/java/br/edu/simulado/domain/Sala.java) e [Reserva.java](src/main/java/br/edu/simulado/domain/Reserva.java) e [StatusReserva.java](src/main/java/br/edu/simulado/domain/StatusReserva.java).

**Exemplo visual — Dois registros no banco, uma sala em Java.**

```text
PostgreSQL                       Java
sala                             Sala
  id = 3                           id = 3
  nome = "Sala de estudo"          nome = "Sala de estudo"
       ▲                                  ▲
       │ chave estrangeira                │ referência à entidade
reserva                          Reserva
  id = 12                          id = 12
  sala_id = 3                      sala ──┘
  status = 'AGENDADA'              status = StatusReserva.AGENDADA

reserva.getSala().getNome()  →  "Sala de estudo"
```

## 7. Defina o que entra e o que sai da API

Um **DTO** é uma classe que descreve os dados de uma requisição ou resposta. Na pasta `dto`, transforme o JSON da etapa 2 em dois tipos. Neste exemplo, a entrada recebe nome e situação da bancada. A saída inclui o ID gerado. Se usar estes dois `records` públicos como tipos de nível superior, crie um arquivo Java para cada um.

```java
public record CriarBancada(@NotBlank String nome, @NotNull Boolean ativa) {}
public record BancadaResposta(Long id, String nome, boolean ativa) {}
```

| Campo de entrada | Como validar |
| --- | --- |
| Texto obrigatório | `@NotBlank` rejeita texto ausente, vazio ou só com espaços |
| Sim ou não obrigatório | `@NotNull Boolean` aceita `false` e permite detectar um campo omitido |
| Quantidade obrigatória | `@NotNull @Positive Integer` exige um número maior que zero |
| E-mail obrigatório | `@NotBlank @Email` exige preenchimento e formato válido |

No controller, use `@Valid @RequestBody` para ler o JSON e aplicar essas validações. Para devolver o resultado, monte o DTO com os dados salvos. Por exemplo, ao **listar reservas**, a sala aparece com ID e nome. Ao **consultar uma reserva**, a sala traz também a localização. Veja [Salas.java](src/main/java/br/edu/simulado/dto/Salas.java) e [Reservas.java](src/main/java/br/edu/simulado/dto/Reservas.java).

**Exemplo visual — O que o cliente envia e o que recebe.**

```text
POST /reservas • alguns campos do JSON
  salaId: 3     responsavel: "Ana"     quantidadeParticipantes: 4
       │
       ▼
Reservas.Entrada
  @Positive verifica a quantidade
       ├─ Se vier 0 → 400, com erro de validação
       └─ Se vier 4 e os demais dados forem válidos → serviço verifica as regras
                                                            │
                                              cadastro aceito e gravado
                                                            ▼
Reservas.Resposta • alguns campos devolvidos
  id: 12     status: "AGENDADA"     sala: {id: 3, nome: "Sala de estudo", …}
```

## 8. Crie as consultas ao banco

Na pasta `repository`, crie uma interface para cada entidade. Por exemplo, `interface BancadaRepository extends JpaRepository<Bancada, Long> {}` já oferece `save` (salvar), `findById` (buscar pelo ID) e `findAll` (listar).

Para uma consulta própria, escreva primeiro a pergunta em português. **Existe outro agendamento que ocupa esta bancada neste período?** O banco deve procurar um registro que atenda a todas as condições abaixo.

```text
mesma bancada
E estado existente = AGENDADO
E início existente < fim solicitado
E fim existente > início solicitado
E (ID atual ausente OU ID existente diferente do ID atual)
```

Compare com o exemplo das 14h às 16h. Se o próximo pedido começa às 16h, o fim existente é **igual** ao novo início. Como a condição pede que ele seja **maior**, esse registro não gera conflito. Ao editar, excluir o próprio ID permite manter o horário e mudar apenas a finalidade.

Para listar, aplique apenas os filtros enviados. Se vierem bancada e estado juntos, combine as condições com `AND`. No projeto, `join fetch` carrega a sala junto com a reserva porque a resposta precisa do nome dela. Veja as duas consultas em [ReservaRepository.java](src/main/java/br/edu/simulado/repository/ReservaRepository.java).

**Exemplo visual — Como ler a consulta de conflito.**

```text
Sala 3       14h       15h       16h       17h       18h
Existente    [===================)
Pedido A               [===================)
Pedido B                         [===================)

Pedido A: 14h < 17h e 16h > 15h → verdadeiro → há conflito
Pedido B: 14h < 18h e 16h > 16h → falso      → horário livre

[ marca o início da ocupação. ) marca o instante em que a sala é liberada.
```

## 9. Coloque as regras no serviço

Na pasta `service`, crie uma classe com `@Service` e receba os repositórios pelo construtor. Use `@Transactional` nos métodos que gravam. Assim as operações de banco daquele método são confirmadas juntas quando ele termina com sucesso.

Comece pelo cadastro mais simples. Para criar uma sala, monte a entidade com os dados de entrada, chame `save` e converta a entidade salva em DTO de resposta. Veja [SalaService.java](src/main/java/br/edu/simulado/service/SalaService.java).

**Para criar uma reserva**, siga esta ordem:

1. Compare as datas. Início igual ou posterior ao fim retorna `400`.
2. Busque a sala pelo ID e bloqueie sua linha para escrita. Sala inexistente retorna `404`. Sala inativa retorna `409`.
3. Compare os participantes com a capacidade. Se exceder o limite, retorne `422`.
4. Consulte o conflito da etapa 8. Se já houver uma reserva agendada no período, retorne `409`.
5. Salve a reserva como `AGENDADA` e devolva o DTO.

Por que bloquear a sala no passo 2? Duas pessoas podem pedir o mesmo horário ao mesmo tempo. Com o bloqueio, a segunda aguarda a primeira terminar antes de consultar o período. Veja [SalaRepository.java](src/main/java/br/edu/simulado/repository/SalaRepository.java).

**Para atualizar**, carregue a reserva pelo ID da rota, repita as validações e altere os campos editáveis. Preserve o ID e o estado. **Para cancelar**, carregue a reserva e confira o estado. Só `AGENDADA` pode passar para `CANCELADA`. Em uma transação de escrita, o JPA grava a mudança feita na entidade carregada ao concluir a operação. Veja [ReservaService.java](src/main/java/br/edu/simulado/service/ReservaService.java).

**Exemplo visual — Duas pessoas tentam reservar a mesma sala.**

```text
                        Ana                         Bruno
Pedido                  Sala 3, 14h–16h             Sala 3, 15h–17h
                           │                           │
Transação               Bloqueia a sala 3           Aguarda a sala 3
                           │                           │
Consulta                Encontra horário livre         │
                           │                           │
Gravação                Salva e confirma               │
                           │                           ▼
Resultado               201 Created                 Obtém o bloqueio
                                                    Encontra a reserva de Ana
                                                    409 Conflict
```

## 10. Exponha as rotas e configure o acesso

**Crie os controllers.** Na pasta `controller`, use `@RestController` na classe e `@RequestMapping("/bancadas")` para o endereço comum do exemplo. Receba o serviço pelo construtor. Este método recebe o JSON, chama o serviço e devolve `201` com o endereço do novo cadastro:

```java
@PostMapping
public ResponseEntity<BancadaResposta> criar(@Valid @RequestBody CriarBancada dados) {
    BancadaResposta criada = service.criar(dados);
    URI local = URI.create("/bancadas/" + criada.id());
    return ResponseEntity.created(local).body(criada);
}
```

Use `@PathVariable` para ler o ID em `/bancadas/3`. Use `@RequestParam(required = false)` para ler um filtro opcional como `?bancadaId=3`. Quando uma regra de negócio falha, o projeto usa `ResponseStatusException` para devolver o código HTTP e o motivo. Veja [SalaController.java](src/main/java/br/edu/simulado/controller/SalaController.java) e [ReservaController.java](src/main/java/br/edu/simulado/controller/ReservaController.java).

**Configure o acesso.** Em uma classe `@Configuration`, declare três componentes com `@Bean`:

1. `PasswordEncoder` usa BCrypt para codificar a senha e conferir o valor recebido no login.
2. `UserDetailsService` mantém em memória o usuário do exercício, com a senha codificada.
3. `SecurityFilterChain` habilita HTTP Basic, libera `GET /status` e exige credenciais nas rotas de gerenciamento. Neste exercício, a configuração desabilita CSRF e usa sessão *stateless*: cada chamada protegida leva suas credenciais.

Implemente `GET /status` para devolver `{"status":"online"}`. Essa é a primeira rota que você vai testar. Veja [Seguranca.java](src/main/java/br/edu/simulado/config/Seguranca.java) e [StatusController.java](src/main/java/br/edu/simulado/controller/StatusController.java).

**Exemplo visual — Por onde passa uma requisição.**

```text
Cliente → Spring Security
             ├─ GET /status, sem login
             │    └─ StatusController → 200 {"status":"online"}
             │
             ├─ POST /reservas, credenciais ausentes ou inválidas
             │    └─ 401 Unauthorized
             │
             └─ POST /reservas, credenciais válidas
                  └─ ReservaController → valida DTO → ReservaService
                                                          │
                                                   regras atendidas
                                                          ▼
                                                   repositório → banco
                                                          │
Cliente ← 201 Created + DTO de resposta ←─────────────────┘
```

## 11. Execute o fluxo completo no PowerShell

**Terminal 1 — inicie a API.** Na pasta do projeto, use o terminal em que configurou o banco na etapa 4. Execute `.\mvnw.cmd spring-boot:run` e aguarde a inicialização.

**Terminal 2 — use a API.** Abra outro PowerShell. Execute os quatro blocos abaixo em ordem, no mesmo terminal, para manter as variáveis e os IDs.

**A. Confira a rota pública e prepare o login.** A primeira chamada deve mostrar `online`. A variável `$http` prepara o cabeçalho HTTP Basic e o tipo de conteúdo para as próximas chamadas.

```powershell
$base = 'http://localhost:8080'
Invoke-RestMethod "$base/status"

$token = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes('avaliador:senai123'))
$http = @{ Headers = @{ Authorization = "Basic $token" }; ContentType = 'application/json' }

```

**B. Crie a sala.** Guarde a resposta em `$sala`. O próximo bloco usará o ID que a API gerar.

```powershell
$salaJson = @{ nome = 'Sala de estudo'; localizacao = 'Bloco A'; capacidade = 8; ativa = $true } | ConvertTo-Json
$sala = Invoke-RestMethod @http -Method Post -Uri "$base/salas" -Body $salaJson
$sala
```

**C. Agende e consulte.** A reserva deve voltar com estado `AGENDADA`. A listagem deve trazer somente reservas agendadas da sala criada.

```powershell
$dados = @{
    responsavel = 'Ana'
    emailResponsavel = 'ana@example.org'
    quantidadeParticipantes = 4
    dataHoraInicio = '2027-03-10T14:00:00'
    dataHoraFim = '2027-03-10T16:00:00'
    finalidade = 'Estudo'
    salaId = $sala.id
}
$reserva = Invoke-RestMethod @http -Method Post -Uri "$base/reservas" -Body ($dados | ConvertTo-Json)
$uriReserva = "$base/reservas/$($reserva.id)"
Invoke-RestMethod @http -Uri "$base/reservas?salaId=$($sala.id)&status=AGENDADA"
```

**D. Atualize e cancele.** Confira se o PUT devolve seis participantes, se o PATCH devolve `CANCELADA` e se o GET final mantém o mesmo ID.

```powershell
$dados.quantidadeParticipantes = 6
Invoke-RestMethod @http -Method Put -Uri $uriReserva -Body ($dados | ConvertTo-Json)
Invoke-RestMethod @http -Method Patch -Uri "$uriReserva/cancelamento"
Invoke-RestMethod @http -Uri $uriReserva
```

**Exemplo visual — Acompanhe os IDs no exercício do PowerShell.**

```text
Terminal 1   .\mvnw.cmd spring-boot:run  →  API em localhost:8080

Terminal 2   Requisição                         Resultado do exemplo
    A        GET /status                        online
    B        POST /salas                        $sala.id = 3
    C        POST /reservas com salaId = 3      $reserva.id = 12, AGENDADA
             GET /reservas?salaId=3&status=AGENDADA
                                                lista contém a reserva 12
    D        PUT /reservas/12                   6 participantes, mesmo ID
             PATCH /reservas/12/cancelamento    CANCELADA
             GET /reservas/12                   ID 12, CANCELADA
```

## 12. Teste as regras e gere o JAR

Em uma sala nova, crie uma reserva das 14h às 16h. Use os comandos da etapa 11 como modelo e altere um dado por tentativa. Para observar o efeito do cancelamento, deixe-o para o fim.

| Experimento | Resultado esperado |
| --- | --- |
| Listar salas sem o cabeçalho de autenticação | `401` |
| Omitir o responsável ou enviar e-mail inválido | `400` |
| Buscar um identificador inexistente | `404` |
| Agendar em sala inativa ou exceder a capacidade | `409` para inativa, `422` para capacidade |
| Solicitar 15h–17h na mesma sala | `409` |
| Solicitar 16h–18h na mesma sala ou 14h–16h em outra sala livre | `201` |
| Cancelar a primeira reserva e repetir o cancelamento | Primeiro `200`, depois `409` |
| Agendar novamente o intervalo liberado das 14h às 16h | `201` |

**Gere o arquivo executável.** Pare a API com Ctrl+C no terminal 1. Nesse mesmo terminal, execute:

```powershell
.\mvnw.cmd clean verify
java -jar target/reservas-1.0.0.jar
```

**Confira a persistência.** No terminal 2, chame `GET /status` e consulte o ID de uma reserva criada antes de reiniciar. A resposta deve conter os dados salvos. O Maven verifica a construção do JAR. As chamadas HTTP verificam o comportamento da aplicação em execução.

**Confira a instalação do zero.** Pare a API, aponte `DB_URL` para outro banco vazio e inicie o JAR novamente. No psql, conectado a esse banco, execute:

```sql
SELECT version, description, success
FROM flyway_schema_history
ORDER BY installed_rank;
```

As versões 1 e 2 devem aparecer com sucesso. Isso confirma que a aplicação conseguiu montar as tabelas em um banco vazio.

**Exemplo visual — Do teste ao JAR em execução.**

```text
1. Exercite a regra     Sala ocupada 14h–16h + pedido 15h–17h → 409
2. Pare a API           Ctrl+C no terminal 1
3. Empacote             .\mvnw.cmd clean verify
                              └── target/reservas-1.0.0.jar
4. Execute              java -jar target/reservas-1.0.0.jar
                              │
                              ├─ Mesmo banco → GET /reservas/12 mantém CANCELADA
                              │                (se você seguiu o exemplo anterior)
                              └─ Outro banco vazio, em nova execução
                                             → Flyway aplica V1 e V2
                                             → GET /reservas retorna []
```

## Como usar o mesmo roteiro em outro cenário

Em um sistema de **turmas e matrículas**, faça as mesmas perguntas da etapa 1:

1. **Qual cadastro vem primeiro?** A turma. Cada matrícula aponta para ela por `turma_id`.
2. **O que o cliente informa?** O DTO recebe `turmaId` e `alunoId`.
3. **O que caracteriza um conflito?** Se cada aluno só puder se matricular uma vez por turma em todo o histórico, use `UNIQUE (turma_id, aluno_id)` na migration.
4. **O que muda após cancelar?** Se o aluno puder se matricular novamente, escreva dois casos antes de definir a restrição: uma segunda matrícula ativa deve falhar e uma nova matrícula depois do cancelamento deve passar. Nesse cenário, a unicidade depende do estado.

Para concluir seu projeto, pegue cada ação do enunciado e responda: **qual rota executa essa ação, onde a regra é aplicada e como eu demonstro o resultado?** Use os exemplos de sucesso e de falha que escreveu na primeira etapa.
