# Guia rápido da Central de Encomendas

## O que o sistema faz

API REST em Java 21 e Spring Boot para organizar encomendas personalizadas: clientes, itens, prazo, capacidade semanal, materiais especiais, pagamentos, produção e entrega. O backend usa MySQL local na aplicação e H2 em modo de compatibilidade MySQL nos testes. Não há interface web nem integração automática com WhatsApp.

## Como as peças se conectam

Uma requisição HTTP chega a um controller, que chama um service. O service coordena o caso de uso, carrega ou grava entidades por meio de repositories (Spring Data JPA) e monta DTOs. As entities representam dados persistidos e protegem regras do negócio. `shared` contém enums, validações, exceções e o formato comum de erros.

```text
Cliente/API → Controller → Service → Repository → MySQL
                           ↓           ↓
                      DTOs e regras  Entities JPA
```

O ponto de entrada é `CentralEncomendasApplication`. A aplicação sobe na porta 8080 por padrão. O banco local é configurado em `src/main/resources/application.yml`; `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` e `SERVER_PORT` podem sobrescrever os valores padrão.

## O centro do domínio: Encomenda

`Encomenda` é a raiz do fluxo e se relaciona com Cliente, Colaborador atendente e AgendaSemana. Ela contém itens, materiais necessários, pagamentos, solicitações de alteração e Entrega.

1. A agenda precisa cobrir a data prometida e ter vaga; a vaga é reservada.
2. Produtos do catálogo e personalizações formam os itens e o total do pedido.
3. Pagamentos confirmados contam para o total pago; estornos deixam de contar. Materiais especiais são comprados e conferidos.
4. Liberar para produção exige ao menos um item, sinal mínimo pago e materiais comprados e conferidos.
5. Durante a produção, mudanças passam por solicitação e aprovação; itens não podem ser editados diretamente. Custos aprovados entram no total.
6. Solicitações pendentes impedem marcar como pronto. Entregar só é possível com saldo zerado.

Os status existentes são `AGUARDANDO_SINAL_MATERIAL`, `EM_PRODUCAO`, `PRONTO`, `ENTREGUE` e `CANCELADO`. Cancelar uma encomenda ainda não finalizada libera sua vaga.

## Módulos

- **AgendaSemana:** intervalo, capacidade, vagas reservadas e ajuste de capacidade.
- **Cliente e Colaborador:** pessoas envolvidas; colaboradores têm setor e estado ativo.
- **ProdutoCatalogo e MaterialEspecial:** produtos base e materiais especiais associados.
- **ItemEncomenda e ItemMaterialEncomenda:** conteúdo do pedido e checklist de insumos.
- **Pagamento:** parcelas, sinal, saldo, forma e tipo; pagamentos confirmados compõem o total e estornos deixam de contar.
- **SolicitacaoAlteracao:** mudança solicitada em produção, com análise, aprovação/recusa e eventual custo adicional.
- **Entrega:** modalidade, endereço, data e registro da conclusão.
- **EncomendaConsulta:** consultas, painel e calendário de entregas.

## API implementada

Rotas relativas a `/api`:

| Método e rota | Uso |
|---|---|
| `GET /encomendas` | Lista/resumo; filtros opcionais `status`, `clienteId`, `agendaSemanaId`, `dataInicio` e `dataFim`. Informe as duas datas. |
| `GET /encomendas/{id}` | Detalhes de uma encomenda. |
| `GET /encomendas/painel-andamento` | Total e agrupamento por status. |
| `GET /encomendas/calendario-entregas?dataInicio=AAAA-MM-DD&dataFim=AAAA-MM-DD` | Entregas agrupadas por dia. |
| `POST /agendas-semana` | Cria agenda semanal. |
| `GET /agendas-semana` e `GET /agendas-semana/{id}` | Lista agendas ou busca por ID. |
| `GET /agendas-semana/por-data?data=AAAA-MM-DD` | Localiza agenda pela data. |
| `PATCH /agendas-semana/{id}/capacidade` | Ajusta capacidade máxima. |

Embora entidades e repositories de cadastro, pagamento e entrega existam, o código atual não implementa controllers HTTP para esses fluxos.

## Configurar e executar sem container

Pré-requisitos: JDK 21, Maven 3.9+ e MySQL 8.x instalado localmente. Crie o banco `central_encomendas` ou use usuário com permissão para que `createDatabaseIfNotExist=true` crie o schema. Padrões locais: `localhost:3306`, banco `central_encomendas`, usuário `encomendas_user`, senha `encomendas_pass` e API na porta `8080`. Sobrescreva os valores por variáveis de ambiente; não coloque senhas reais no repositório.

PowerShell:

```powershell
$env:DB_USER = "encomendas_user"
$env:DB_PASSWORD = "sua_senha_local"
mvn spring-boot:run
```

Bash:

```bash
export DB_USER=encomendas_user DB_PASSWORD='sua_senha_local'
mvn spring-boot:run
```

Os demais padrões podem ser alterados com `DB_HOST`, `DB_PORT`, `DB_NAME` e `SERVER_PORT`. Os testes usam o arquivo `src/test/resources/application.yml` e H2 em memória, sem exigir MySQL:

```bash
mvn test
mvn package
```

`GlobalExceptionHandler` converte recurso inexistente em 404, regra de negócio em 422, validação/requisição inválida em 400 e conflito de persistência em 409.
