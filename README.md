# API de salas e reservas

## Executar no Windows

Use um JDK 17 ou superior e um banco PostgreSQL vazio. O usuário do banco precisa ter permissão para criar tabelas no schema da aplicação. No PowerShell, ajuste a conexão e execute:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/reservas'
$env:DB_USER = 'postgres'
$env:DB_PASSWORD = 'sua-senha-do-banco'
.\mvnw.cmd spring-boot:run
```

O Flyway cria as tabelas na inicialização. O Hibernate valida o schema. Para gerar o JAR executável, use `.\mvnw.cmd package`.

## Acesso

A aplicação escuta na porta 8080. Consulte a rota pública com `curl.exe http://localhost:8080/status`. Para as rotas de gerenciamento, use HTTP Basic com o usuário `avaliador` e a senha `senai123`.

| Método | Rota | Resultado |
| --- | --- | --- |
| GET | `/status` | Verifica se a API está online |
| POST | `/salas` | Cadastra uma sala (201) |
| GET | `/salas` | Lista as salas |
| GET | `/salas/{id}` | Consulta uma sala |
| POST | `/reservas` | Agenda uma reserva (201) |
| GET | `/reservas` | Lista reservas, com filtros opcionais `salaId` e `status` |
| GET | `/reservas/{id}` | Consulta uma reserva |
| PUT | `/reservas/{id}` | Atualiza os dados preservando o status |
| PATCH | `/reservas/{id}/cancelamento` | Cancela uma reserva agendada, sem corpo de requisição |

Informe início e término em horário local ISO 8601. Uma reserva pode começar no instante em que outra termina. A API retorna 409 para sobreposição de horários, sala inativa ou cancelamento incompatível com o status. Capacidade excedida retorna 422, dados inválidos retornam 400 e recursos inexistentes retornam 404.
