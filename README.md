# Central de Encomendas — Gestão de pedidos personalizados

## Objetivo e contexto

API REST acadêmica desenvolvida para a disciplina Tecnologias Back-End Avançado (UNIESP). Centraliza o ciclo de encomendas de produtos personalizados, reunindo clientes, equipe, catálogo, capacidade semanal, materiais, pagamentos, produção, alterações e entrega. O backend não oferece interface web nem integração automática com WhatsApp; ele gera um resumo textual que pode ser copiado pelo atendimento.

O domínio protege o negócio com regras para reservar capacidade somente na semana correta, liberar produção após pagamento mínimo e conferência de materiais, formalizar alterações após o início da produção e impedir a entrega com saldo pendente. Cancelar encomenda não finalizada libera a vaga de agenda.

## Arquitetura e estrutura

O projeto usa arquitetura em camadas com domínio rico: controllers recebem HTTP, services coordenam casos de uso, repositories usam Spring Data JPA, DTOs definem entrada e saída, entities preservam estado e regras. `shared` reúne enums, validações, exceções e tratamento de erros.

```text
src/main/java/br/com/uniesp/centralencomendas/
├── agendasemana/       # capacidade, controller, DTOs, entidade, repository e service
├── cliente/            # entidade e repository
├── colaborador/        # entidade e repository
├── encomenda/          # consulta HTTP, DTOs, entidade, repository e service
├── entrega/             # entidade e repository
├── itemencomenda/       # entidade e repository
├── itemmaterialencomenda/ # entidade e repository
├── materialespecial/    # entidade e repository
├── pagamento/           # entidade e repository
├── produtocatalogo/     # entidade e repository
├── solicitacaoalteracao/ # entidade e repository
└── shared/              # enums, validação, exceções e respostas de erro
```

As entidades contemplam clientes, colaboradores e setores; produtos e materiais especiais; agendas; encomendas e itens; pagamentos e estornos; solicitações de alteração; e entregas. A API expõe cadastros básicos e operações da encomenda por rotas próprias, mantendo as regras de negócio no agregado `Encomenda`.

### Regras principais

- `AgendaSemana` valida se a data prometida está no intervalo e se há vaga antes de reservar. Capacidade não pode ser reduzida abaixo das vagas já reservadas.
- `Encomenda` só entra em `EM_PRODUCAO` com itens, sinal mínimo confirmado e materiais especiais comprados e conferidos.
- Em produção, edição direta dos itens é bloqueada. Alterações precisam de solicitação e aprovação pela Produção; custos aprovados compõem o total. Encomenda com solicitação pendente não pode ser marcada como `PRONTO`.
- A entrega só é concluída no status `PRONTO` e com saldo zerado. Pagamentos estornados não compõem o total pago.
- Cancelar encomenda não entregue nem cancelada libera uma vaga na agenda.
- Status definidos: `AGUARDANDO_SINAL_MATERIAL`, `EM_PRODUCAO`, `PRONTO`, `ENTREGUE` e `CANCELADO`.
- A entidade gera resumo do pedido para copiar e enviar pelo WhatsApp.

## Endpoints disponíveis

Todas as rotas usam o prefixo `/api`.

| Método | Rota | Uso |
|---|---|---|
| `GET` | `/encomendas` | Lista/resumo; filtros opcionais `status`, `clienteId`, `agendaSemanaId`, `dataInicio` e `dataFim` (datas ISO; informe ambas as datas). |
| `GET` | `/encomendas/{id}` | Detalha uma encomenda. |
| `GET` | `/encomendas/painel-andamento` | Totais e agrupamento por status. |
| `GET` | `/encomendas/calendario-entregas?dataInicio=AAAA-MM-DD&dataFim=AAAA-MM-DD` | Entregas agrupadas por dia no período. |
| `POST` | `/agendas-semana` | Cria uma agenda semanal. |
| `GET` | `/agendas-semana` | Lista agendas. |
| `GET` | `/agendas-semana/{id}` | Busca agenda por ID. |
| `GET` | `/agendas-semana/por-data?data=AAAA-MM-DD` | Busca agenda que cobre uma data. |
| `PATCH` | `/agendas-semana/{id}/capacidade` | Ajusta capacidade máxima. |
| `POST` | `/clientes` | Cadastra cliente. |
| `GET` | `/clientes[?nome=...]` e `/clientes/{id}` | Lista, filtra por nome ou detalha clientes. |
| `POST` | `/colaboradores` | Cadastra colaborador. |
| `GET` | `/colaboradores` e `/colaboradores/{id}` | Lista ou detalha colaboradores. |
| `POST` | `/produtos-catalogo` | Cadastra produto; pode associar `materiaisEspeciaisIds`. |
| `GET` | `/produtos-catalogo` e `/produtos-catalogo/{id}` | Lista ou detalha produtos. |
| `POST` | `/materiais-especiais` | Cadastra material especial. |
| `GET` | `/materiais-especiais` e `/materiais-especiais/{id}` | Lista ou detalha materiais. |
| `POST` | `/encomendas` | Cria encomenda com cliente, atendente, agenda, entrega, itens e materiais opcionais. |
| `GET` | `/encomendas/{id}/itens`, `/materiais-especiais`, `/pagamentos`, `/solicitacoes-alteracao`, `/entrega` | Consulta componentes de uma encomenda. |
| `POST` | `/encomendas/{id}/itens`, `/materiais-especiais`, `/pagamentos`, `/solicitacoes-alteracao` | Adiciona itens, materiais, pagamentos ou solicita uma alteração. |
| `POST` | `/encomendas/{id}/materiais-especiais/{itemId}/confirmar-compra` | Confirma compra de material. |
| `POST` | `/encomendas/{id}/materiais-especiais/conferir` | Conclui a conferência de materiais. |
| `POST` | `/encomendas/{id}/pagamentos/{pagamentoId}/estorno` | Estorna pagamento com motivo. |
| `POST` | `/encomendas/{id}/liberar-producao`, `/marcar-pronto`, `/cancelar` | Executa transições de status respeitando regras do domínio. |
| `PATCH` | `/encomendas/{id}/solicitacoes-alteracao/{solicitacaoId}/aprovar` ou `/recusar` | Decide solicitação de alteração. |
| `POST` | `/encomendas/{id}/entrega/concluir` | Conclui entrega após validações de saldo e responsável. |

Rotas de componentes são aninhadas na encomenda para impedir que pagamentos, itens, materiais e entregas sejam alterados fora das regras do agregado. As rotas de criação aceitam JSON; enums usam os nomes definidos no código. Por exemplo, `setor` pode ser `ATENDIMENTO` e `categoria` pode ser `ANIVERSARIO`.

Erros de recurso inexistente, regra de negócio, validação e conflito de persistência são convertidos em respostas JSON pelo `GlobalExceptionHandler`.

## Tecnologias e pré-requisitos

- Java 21 (JDK)
- Maven 3.9 ou superior
- MySQL 8.x instalado e executando localmente para iniciar a aplicação
- H2 em memória, incluído somente no escopo de testes

Versões e dependências estão no `pom.xml`: Spring Boot 3.4.5; `spring-boot-starter-data-jpa`, `spring-boot-starter-validation` e `spring-boot-starter-web`; MySQL Connector/J (`runtime`); H2 e `spring-boot-starter-test` (`test`).

## MySQL local e configuração

Crie/preconfigure um banco `central_encomendas` no MySQL. A URL mantém `createDatabaseIfNotExist=true`, então um usuário com permissão de criação também pode deixar a aplicação criar o schema. O usuário padrão de desenvolvimento é `encomendas_user`, senha `encomendas_pass`; crie esse usuário localmente ou sobrescreva as propriedades. Esses valores são padrões locais demonstrativos, não credenciais de produção.

A configuração fica em `src/main/resources/application.yml`. Todas as variáveis têm padrão e podem ser sobrescritas pelo ambiente:

| Variável | Padrão | Uso |
|---|---|---|
| `DB_HOST` | `localhost` | Host MySQL |
| `DB_PORT` | `3306` | Porta MySQL |
| `DB_NAME` | `central_encomendas` | Banco |
| `DB_USER` | `encomendas_user` | Usuário local |
| `DB_PASSWORD` | `encomendas_pass` | Senha local |
| `SERVER_PORT` | `8080` | Porta HTTP |

Hibernate usa `ddl-auto: update`, adequado ao desenvolvimento local. Para ambiente compartilhado/produção, configure migrações e segredos fora do repositório.

### PowerShell

```powershell
$env:DB_HOST = "localhost"
$env:DB_PORT = "3306"
$env:DB_NAME = "central_encomendas"
$env:DB_USER = "encomendas_user"
$env:DB_PASSWORD = "sua_senha_local"
$env:SERVER_PORT = "8080"
mvn spring-boot:run
```

Para manter padrões, basta executar `mvn spring-boot:run` depois de iniciar o MySQL.

### Bash

```bash
export DB_HOST=localhost DB_PORT=3306 DB_NAME=central_encomendas
export DB_USER=encomendas_user DB_PASSWORD='sua_senha_local' SERVER_PORT=8080
mvn spring-boot:run
```

## Compilar e testar

Os testes carregam `src/test/resources/application.yml`, que configura H2 em memória com `MODE=MySQL`; não precisam de servidor MySQL.

```bash
mvn test
mvn package
mvn spring-boot:run
```

Também é possível iniciar o artefato empacotado com `java -jar target/central-encomendas-0.1.0-SNAPSHOT.jar` (com MySQL local disponível).

Documentos auxiliares: [`docs/GUIA-DO-PROJETO.md`](docs/GUIA-DO-PROJETO.md) e diagrama de domínio em `docs/uml/`.
