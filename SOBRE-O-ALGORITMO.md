# SOBRE O ALGORITMO — guia de estudo e apresentação

Este guia descreve o código que está no projeto e ajuda a explicar as decisões de Java, Spring, JPA, MySQL, API REST e regras de negócio. Leia junto com os arquivos indicados: o documento explica o código, mas não substitui a leitura das classes.

## 1. O que o sistema faz

O projeto é uma API REST para organizar encomendas personalizadas. Ele permite cadastrar clientes, colaboradores, produtos e materiais; abrir agendas semanais com capacidade limitada; criar encomendas; e acompanhar pagamentos, materiais, produção, alterações e entrega.

O objetivo central é proteger o fluxo da encomenda com regras de negócio. Por exemplo: uma vaga só é reservada dentro da agenda que cobre o prazo prometido; uma encomenda só é liberada para produção depois da conferência necessária; e uma entrega só é concluída quando não há saldo pendente.

Não há interface web, autenticação de usuários, integração com WhatsApp nem carga inicial automática de dados. O método `gerarResumoWhatsApp()` apenas monta um texto que o atendente pode copiar. A API usa JSON e o prefixo `/api`.

## 2. Como o código está organizado

O pacote raiz é `br.com.uniesp.centralencomendas`. O `@SpringBootApplication` da classe `CentralEncomendasApplication` inicia o Spring Boot e faz a busca automática dos componentes abaixo desse pacote.

```text
src/main/java/br/com/uniesp/centralencomendas/
├── api/                   # endpoints novos de cadastro e comandos da encomenda
│   ├── controller/        # recebe HTTP e escolhe o serviço
│   ├── dto/               # contratos JSON de entrada
│   └── service/           # grava cadastros e executa operações de negócio
├── agendasemana/          # agenda, capacidade semanal e seus endpoints
├── cliente/               # cliente e repositório
├── colaborador/           # equipe e repositório
├── encomenda/             # agregado principal, consultas, DTOs e endpoints
├── entrega/               # entrega ou retirada
├── itemencomenda/         # produtos e personalizações dentro da encomenda
├── itemmaterialencomenda/ # materiais a comprar para uma encomenda
├── materialespecial/      # catálogo de materiais especiais
├── pagamento/             # pagamentos e estornos
├── produtocatalogo/       # catálogo de produtos
├── solicitacaoalteracao/  # mudanças solicitadas durante a produção
└── shared/                # enums, validações, exceções e respostas de erro
```

### Caminho de uma requisição

1. Um controller recebe o verbo HTTP, a rota, os parâmetros e, quando aplicável, o JSON.
2. `@Valid` executa as validações declaradas no DTO.
3. O service inicia uma transação e coordena o caso de uso.
4. O repositório consulta ou grava entidades por Spring Data JPA.
5. Hibernate converte as entidades em comandos SQL para o MySQL.
6. O controller devolve um DTO serializado como JSON, junto com o status HTTP.

Controllers não devem conter a regra central do negócio. Os services chamam métodos das entidades, que verificam as invariantes do domínio.

## 3. Anotações e conceitos que podem ser perguntados

### Spring e API REST

- `@SpringBootApplication`: configura a aplicação Spring Boot e ativa a busca de componentes, configurações e autoconfigurações.
- `@RestController`: declara um controller cujos retornos são escritos no corpo HTTP, normalmente como JSON. Combina a função de controller com resposta de corpo.
- `@RequestMapping`: define um prefixo ou rota base. Por exemplo, `@RequestMapping("/api/encomendas")`.
- `@GetMapping`, `@PostMapping`, `@PatchMapping`: associam métodos Java a verbos HTTP e rotas. GET consulta; POST cria ou executa uma ação; PATCH altera parcialmente um recurso.
- `@PathVariable`: extrai um valor da própria rota, como o `{id}` de `/api/clientes/{id}`.
- `@RequestParam`: lê um parâmetro da query string, como `?nome=Maria`.
- `@RequestBody`: converte o JSON do corpo HTTP para o DTO Java.
- `@ResponseStatus(HttpStatus.CREATED)`: define o status de resposta, por exemplo `201 Created` para uma criação.
- `ResponseEntity`: permite escolher status e corpo da resposta explicitamente. O controller de agenda o usa para retornar `201`.
- `@Valid`: pede ao Bean Validation para validar o DTO antes de chamar a lógica do método.
- `@Service`: registra uma classe como componente de serviço gerenciado pelo Spring.
- `@Transactional`: executa a operação dentro de uma transação. Se uma exceção interromper o método, as alterações da transação são revertidas. `@Transactional(readOnly = true)` marca operações de consulta.
- Injeção por construtor: dependências, como repositórios, são recebidas no construtor. O Spring cria e conecta os objetos; não é necessário instanciá-los manualmente em cada chamada.

### JPA e persistência

JPA é a especificação Java para mapeamento objeto-relacional. Hibernate é o provedor usado aqui para implementar essa especificação. Spring Data JPA fornece os repositórios.

- `@Entity`: marca a classe como entidade persistente que o JPA deve mapear para o banco.
- `@Table(name = "...")`: escolhe o nome da tabela. Sem isso, o nome padrão seria derivado da entidade segundo as regras do provedor.
- `@Id`: indica a chave primária da entidade.
- `@GeneratedValue(strategy = GenerationType.IDENTITY)`: pede ao banco para gerar o identificador, normalmente por coluna auto incremento. O objeto recebe o ID depois de persistido.
- `@Column`: configura o mapeamento de uma propriedade para coluna. O código usa, entre outros, `nullable`, `unique`, `length`, `precision`, `scale`, `name` e `updatable`.
- `@ManyToOne`: várias linhas desta entidade podem apontar para uma linha da entidade relacionada. Exemplo: muitas encomendas podem pertencer ao mesmo cliente.
- `@OneToMany`: lado coleção do relacionamento um-para-muitos. Em geral aponta para o lado proprietário com `mappedBy`.
- `@OneToOne`: relacionamento um-para-um, usado entre encomenda e entrega.
- `@ManyToMany`: relacionamento muitos-para-muitos, usado entre produtos de catálogo e materiais especiais.
- `@JoinColumn`: especifica a coluna de chave estrangeira que participa do relacionamento.
- `@JoinTable`: especifica a tabela de associação de um relacionamento muitos-para-muitos.
- `mappedBy`: declara que esta propriedade é o lado inverso do relacionamento. O lado indicado por `mappedBy` não é quem grava a chave estrangeira.
- `fetch = FetchType.LAZY`: adia a leitura do relacionamento até que ele seja acessado. O código usa LAZY em vários relacionamentos para evitar carregar dados associados sem necessidade.
- `cascade = CascadeType.ALL`: propaga operações de persistência da entidade principal para os filhos definidos naquele relacionamento.
- `orphanRemoval = true`: remove da tabela o filho que foi removido da coleção gerenciada, nos relacionamentos em que isso está habilitado.
- `optional = false` e `nullable = false`: dizem, respectivamente, que a relação/coluna é obrigatória no modelo e no banco.
- `@Enumerated(EnumType.STRING)`: grava o nome textual do enum (por exemplo `EM_PRODUCAO`) em vez da posição numérica. Isso torna os dados mais legíveis e evita que a mudança da ordem dos valores altere o significado persistido.
- Construtor sem argumentos `protected`: o JPA precisa conseguir instanciar entidades ao ler o banco. Mantê-lo protegido evita que código comum crie uma entidade sem passar pelo construtor de domínio.
- `updatable = false`: impede que o provedor inclua a coluna em atualizações posteriores. É usado nas datas de criação que devem permanecer imutáveis.

`BigDecimal` é usado para dinheiro e quantidades fracionárias, em vez de `float` ou `double`, que podem introduzir arredondamentos binários. Colunas monetárias usam precisão e escala, normalmente `DECIMAL(10,2)`.

### Bean Validation

- `@NotNull`: exige que o valor exista.
- `@NotBlank`: exige texto não nulo e com pelo menos um caractere que não seja espaço.
- `@Size(max = N)`: limita o tamanho de uma string ou coleção.
- `@Min(N)`: exige valor inteiro no mínimo indicado.
- `@DecimalMin("...")`: exige um decimal no mínimo indicado.
- `@Valid` em objetos ou elementos de lista valida também os objetos aninhados.

Essas validações protegem o limite HTTP. As entidades repetem regras importantes por meio de `ValidacaoDominio` e métodos de domínio, porque as regras precisam valer também fora dos controllers.

## 4. Banco de dados e relacionamentos

### Configuração

O arquivo `src/main/resources/application.yml` aponta para MySQL e permite sobrescrever a configuração com variáveis de ambiente:

| Variável | Padrão atual | Significado |
|---|---|---|
| `DB_HOST` | `localhost` | servidor MySQL |
| `DB_PORT` | `3306` | porta MySQL |
| `DB_NAME` | `central_encomendas` | schema/banco usado pela aplicação |
| `DB_USER` | `encomendas_user` | conta do MySQL usada pela aplicação |
| `DB_PASSWORD` | `encomendas_pass` | senha local demonstrativa |
| `SERVER_PORT` | `8080` | porta HTTP da API |

A URL JDBC inclui `createDatabaseIfNotExist=true`, opções de SSL e fuso horário. Isso pode pedir ao Connector/J que crie o banco se ele não existir, desde que a conta tenha permissão. **Não cria a conta `DB_USER`**: o usuário do MySQL precisa existir antes e ter privilégios no schema. O login do Workbench é independente das variáveis do processo Java.

`spring.jpa.hibernate.ddl-auto: update` pede ao Hibernate para ajustar o schema às entidades durante o desenvolvimento. Não é um substituto de migrações versionadas em produção. O usuário MySQL precisa ter permissões suficientes para o schema. `open-in-view: false` desliga a sessão JPA aberta durante toda a resposta HTTP; por isso os services montam DTOs dentro da transação. `show-sql: false` evita imprimir cada SQL no log.

Nos testes, `src/test/resources/application.yml` substitui MySQL por H2 em memória (`MODE=MySQL`). `ddl-auto: create-drop` cria tabelas para o teste e as descarta ao terminar. O H2 e o starter de testes têm escopo `test` no `pom.xml`; não são o banco usado em execução normal.

### Tabelas principais

Hibernate deriva o schema das entidades. Os nomes explícitos incluem:

| Tabela | Conteúdo e relações |
|---|---|
| `clientes` | nome, telefone, email, observações e data de cadastro |
| `colaboradores` | nome, email único, setor e estado ativo |
| `agendas_semana` | código único, intervalo de datas, capacidade e pedidos reservados |
| `produtos_catalogo` | categoria, preço base, peso de capacidade e estado ativo |
| `materiais_especiais` | nome único, descrição, unidade, fornecedor e estado ativo |
| `produto_material_especial` | tabela de junção N:N entre produtos e materiais |
| `encomendas` | código único, chaves de cliente, atendente e agenda, datas, totais e status |
| `itens_encomenda` | produto, quantidade, personalização e preço unitário dentro de uma encomenda |
| `itens_material_encomenda` | material, quantidade necessária e confirmação de compra por encomenda |
| `pagamentos` | encomenda, responsável, valor, tipo, forma e status |
| `solicitacoes_alteracao` | encomenda, solicitante, avaliador, custo e decisão |
| `entregas` | uma entrega por encomenda, modalidade, data e responsável |

IDs são gerados pelo banco. Chaves estrangeiras conectam as tabelas. Código de agenda, código de encomenda, email de colaborador, nome de material e o vínculo entrega-encomenda têm unicidade definida no mapeamento.

### Entidades e responsabilidades

- **`Cliente`**: dados de contato e observações. Guarda a relação inversa com encomendas. A criação registra a data atual; métodos de domínio atualizam contato e observações.
- **`Colaborador`**: email, setor e ativo. As permissões de decisão não vêm de login ou papel de segurança: são regras de domínio baseadas em setor e ativo.
- **`AgendaSemana`**: intervalo, código e capacidade. Calcula vagas, reserva/libera vaga e protege o limite de capacidade.
- **`ProdutoCatalogo`**: nome, categoria, preço, peso, ativo e materiais que podem ser usados.
- **`MaterialEspecial`**: nome, unidade, fornecedor e ativo; participa do vínculo N:N com produtos.
- **`Encomenda`**: raiz do agregado que coordena os filhos e as regras do ciclo de vida.
- **`ItemEncomenda`**: associa produto, quantidade, preço unitário e personalização; calcula subtotal.
- **`ItemMaterialEncomenda`**: material necessário para a encomenda e se já foi comprado.
- **`Pagamento`**: lançamento confirmado ou estornado, com responsável e meio de pagamento.
- **`SolicitacaoAlteracao`**: mudança formal depois do início da produção, com solicitante, avaliador e decisão.
- **`Entrega`**: modalidade/endereço, data prevista e conclusão.

### Campos persistidos mais importantes

| Entidade | Campos | Restrições/mapeamento de destaque |
|---|---|---|
| `Cliente` | `id`, `nome`, `telefone`, `email`, `observacoes`, `dataCadastro` | nome e telefone obrigatórios; cadastro marcado `updatable = false` |
| `Colaborador` | `id`, `nome`, `email`, `setor`, `ativo` | email único; setor enum salvo por texto; novo colaborador começa ativo |
| `AgendaSemana` | `id`, `codigoSemana`, `dataInicio`, `dataFim`, `capacidadeMaximaPedidos`, `pedidosReservados` | código único; capacidade e contador obrigatórios |
| `ProdutoCatalogo` | `id`, `nome`, `descricao`, `categoria`, `precoBase`, `pesoCapacidade`, `ativo` | preço `precision=10, scale=2`; categoria enum textual; novo produto começa ativo |
| `MaterialEspecial` | `id`, `nome`, `descricao`, `unidadeMedida`, `fornecedorSugerido`, `ativo` | nome único; unidade obrigatória; novo material começa ativo |
| `Encomenda` | `id`, `codigo`, IDs de cliente/atendente/agenda, `canalOrigem`, `status`, totais, datas, observações e flag de materiais | código único; três relações obrigatórias; valores monetários `precision=10, scale=2` |
| `ItemEncomenda` | `id`, encomenda, produto, `quantidade`, `valorUnitario`, `personalizacao` | quantidade e preço positivos; personalização obrigatória |
| `ItemMaterialEncomenda` | `id`, encomenda, material, `quantidadeNecessaria`, `comprado`, data de compra, observação | quantidade positiva; compra começa falsa |
| `Pagamento` | `id`, encomenda, responsável, `valor`, tipo, forma, status, data, observação | valor positivo; status começa `CONFIRMADO`; data não atualizável |
| `SolicitacaoAlteracao` | `id`, encomenda, solicitante, avaliador, descrição, custo, status, prazo sem custo, datas e motivo | descrição obrigatória; custo não negativo; começa `PENDENTE` |
| `Entrega` | `id`, encomenda, responsável, tipo, endereço, datas, concluída, observações | encomenda única e obrigatória; responsável é opcional até conclusão |

### Diagrama relacional simplificado

```mermaid
erDiagram
    CLIENTE ||--o{ ENCOMENDA : solicita
    COLABORADOR ||--o{ ENCOMENDA : atende
    AGENDA_SEMANA ||--o{ ENCOMENDA : reserva
    ENCOMENDA ||--o{ ITEM_ENCOMENDA : possui
    PRODUTO_CATALOGO ||--o{ ITEM_ENCOMENDA : referencia
    ENCOMENDA ||--o{ ITEM_MATERIAL_ENCOMENDA : precisa
    MATERIAL_ESPECIAL ||--o{ ITEM_MATERIAL_ENCOMENDA : referencia
    PRODUTO_CATALOGO }o--o{ MATERIAL_ESPECIAL : associa
    ENCOMENDA ||--o{ PAGAMENTO : recebe
    COLABORADOR ||--o{ PAGAMENTO : registra
    ENCOMENDA ||--o{ SOLICITACAO_ALTERACAO : possui
    COLABORADOR ||--o{ SOLICITACAO_ALTERACAO : solicita_avalia
    ENCOMENDA ||--|| ENTREGA : possui
    COLABORADOR o|--o{ ENTREGA : responsavel
```

### Quem é dono do relacionamento?

Em `Entrega`, a chave estrangeira `encomenda_id` fica na tabela `entregas`, com unicidade: esse é o lado proprietário do `@OneToOne`. Em `Encomenda`, `@OneToOne(mappedBy = "encomenda")` aponta para esse relacionamento.

Em itens, materiais, pagamentos e solicitações, cada filho guarda uma chave estrangeira para a encomenda (`@ManyToOne`). A coleção de filhos na encomenda é `@OneToMany(mappedBy = "encomenda", cascade = ALL, orphanRemoval = true)`. Esse arranjo faz a encomenda ser o agregado que grava e controla os filhos.

Produtos e materiais formam N:N: o produto é o lado proprietário e define `produto_material_especial` por `@JoinTable`; material aponta de volta com `mappedBy`.

### Enums completos

Os nomes abaixo são também os valores aceitos em JSON e gravados no banco:

| Enum | Valores |
|---|---|
| `CanalOrigem` | `WHATSAPP`, `INSTAGRAM`, `PRESENCIAL` |
| `CategoriaProduto` | `ANIVERSARIO`, `CASAMENTO`, `EVENTO_CORPORATIVO`, `COMEMORACAO`, `OUTRO` |
| `SetorColaborador` | `ATENDIMENTO`, `PRODUCAO`, `ADMINISTRACAO`, `ENTREGA` |
| `TipoEntrega` | `RETIRADA_LOJA`, `ENTREGA_DOMICILIO` |
| `TipoPagamento` | `SINAL`, `PARCIAL`, `SALDO_FINAL`, `ADICIONAL_ALTERACAO` |
| `FormaPagamento` | `PIX`, `CARTAO_CREDITO`, `CARTAO_DEBITO`, `DINHEIRO`, `TRANSFERENCIA` |
| `StatusPagamento` | `CONFIRMADO`, `ESTORNADO` |
| `StatusSolicitacaoAlteracao` | `PENDENTE`, `APROVADA`, `RECUSADA` |
| `StatusEncomenda` | `AGUARDANDO_SINAL_MATERIAL`, `EM_PRODUCAO`, `PRONTO`, `ENTREGUE`, `CANCELADO` |

## 5. Algoritmo e regras de negócio

### Agenda e Trava 01 — capacidade semanal

`AgendaSemana` aceita uma data inicial, final e capacidade positiva. Rejeita data final anterior à inicial. O método `cobreData(data)` verifica se `dataInicio <= data <= dataFim`, incluindo os limites.

Uma encomenda criada precisa ter prazo dentro da agenda escolhida. Ao ser construída, a encomenda chama `agendaSemana.reservarVaga()`. Se `pedidosReservados` já alcançou `capacidadeMaximaPedidos`, a operação falha com `RegraNegocioException`. Ajustar capacidade para menos que o número já reservado também falha. Cancelar uma encomenda ainda não finalizada chama `liberarVaga()`.

O código não exige que o intervalo seja exatamente segunda a domingo nem calcula automaticamente o código ISO da semana; exige apenas que o prazo prometido esteja dentro do intervalo cadastrado.

### Criação de encomenda e total

O construtor de `Encomenda` recebe cliente, atendente, agenda, canal, prazo, sinal, modalidade da entrega e observações. Valida referências obrigatórias, atendente ativo, prazo na agenda, sinal não negativo e prazo de alteração sem custo não negativo. A `Entrega` é criada junto: para `ENTREGA_DOMICILIO` o endereço é obrigatório; para `RETIRADA_LOJA` é opcional.

A encomenda começa em `AGUARDANDO_SINAL_MATERIAL`, com total zero, materiais ainda não conferidos e data do pedido no momento da criação. `adicionarItem()` cria itens e recalcula:

```text
valorTotal = soma(quantidade × valorUnitario de cada item)
           + soma(custoAdicional das alterações aprovadas)
```

Os preços de item devem ser positivos. O item guarda seu preço unitário, ou seja, o valor usado no pedido não depende de uma futura mudança no catálogo.

### Trava 02 — pagamento do sinal e materiais antes da produção

`registrarPagamento()` rejeita encomenda cancelada, colaborador inativo, valor não positivo ou valor maior que o saldo a receber. Um pagamento novo começa como `CONFIRMADO`.

O total pago soma apenas pagamentos confirmados. O saldo é `max(valorTotal - totalPago, 0)`. `sinalEstaPago()` compara o total pago com o sinal exigido; pode haver um ou vários pagamentos.

Para liberar a produção, `liberarParaProducao()` exige simultaneamente:

1. status `AGUARDANDO_SINAL_MATERIAL`;
2. pelo menos um item;
3. sinal exigido não maior que o valor total;
4. sinal pago;
5. materiais conferidos e todos os materiais especiais comprados.

Somente então muda para `EM_PRODUCAO` e registra `dataLiberacaoProducao`. Com zero materiais especiais, `todosMateriaisComprados()` usa `allMatch` em uma lista vazia e resulta verdadeiro; a conferência ainda precisa ser concluída para a flag `materiaisConferidos` ficar verdadeira.

### Trava 03 — alterações durante produção

Depois de entrar em produção, a edição direta de itens é bloqueada. `solicitarAlteracao()` só funciona nesse status e exige solicitante ativo. Compara a data da solicitação com o prazo prometido e calcula se ela está dentro da janela sem custo (`diasAteEntrega >= prazoAlteracaoSemCustoDias`).

A solicitação começa `PENDENTE`. Apenas colaborador ativo dos setores `PRODUCAO` ou `ADMINISTRACAO` pode aprovar ou recusar. Aprovar registra o custo confirmado e recalcula o total; recusar exige motivo. `marcarComoPronto()` não permite solicitações pendentes e muda de `EM_PRODUCAO` para `PRONTO`.

`dentroDoPrazoSemCusto` registra se a solicitação foi feita dentro da janela configurada. No código atual, essa flag não força o custo a zero: o custo confirmado informado na aprovação é o valor que entra no total.

### Trava 04 — saldo e entrega

`concluirEntrega()` só funciona se a encomenda estiver `PRONTO`, saldo for zero e o responsável estiver ativo e for dos setores `ENTREGA`, `ATENDIMENTO` ou `ADMINISTRACAO`. A entrega guarda responsável, data realizada e flag concluída; a encomenda passa a `ENTREGUE`.

Estornar pagamento adiciona um motivo à observação e muda o pagamento para `ESTORNADO`; pagamentos estornados deixam de compor o total pago. Não se pode estornar pagamento de encomenda entregue ou cancelada.

Cancelar exige motivo e não aceita status `ENTREGUE` ou `CANCELADO`. Acrescenta o motivo às observações e libera uma vaga da agenda. O método pode cancelar encomenda que esteja em qualquer outro status, inclusive em produção.

Outras entidades também têm métodos públicos de domínio não expostos por HTTP em todas as situações: `Cliente` atualiza contato/observação; `Colaborador` atualiza dados, setor e ativo; produto/material ativam ou desativam; `ItemEncomenda` atualiza detalhes; `ItemMaterialEncomenda` estorna confirmação e registra observação; e `Entrega` pode reagendar, mudar modalidade/endereço e registrar observação. A API atual não fornece PUT/PATCH/DELETE geral para esses cadastros e não expõe todas essas operações auxiliares.

### Resumo dos status da encomenda

```text
AGUARDANDO_SINAL_MATERIAL → EM_PRODUCAO → PRONTO → ENTREGUE
             └────────────────────────────────────→ CANCELADO
```

O diagrama mostra o caminho normal e o cancelamento possível antes da entrega. O código protege cada transição em métodos específicos da entidade, não por atribuição direta de `status` no controller.

## 6. Repositórios, serviços e DTOs

### Repositórios

Cada repositório estende `JpaRepository<Entidade, Long>`, que fornece operações como `save`, `findById`, `findAll` e `delete`. Métodos como `findByNomeContainingIgnoreCase` são consultas derivadas: Spring Data interpreta o nome para montar SQL/JPQL. `AgendaSemanaRepository.findByDataCoberta` usa `@Query` e `@Param` porque a consulta compara uma data com os limites do intervalo.

Os repositórios não implementam manualmente conexão, `PreparedStatement` ou mapeamento linha-a-objeto; isso fica com Spring Data JPA/Hibernate.

### Services

- `AgendaSemanaService`: cria, lista, consulta por ID/data e altera capacidade.
- `EncomendaConsultaService`: monta lista filtrada, detalhe, painel por status e calendário agrupado por data.
- `CadastroService`: cria e consulta clientes, colaboradores, produtos e materiais. Ao criar produto, também associa IDs de materiais informados.
- `EncomendaCommandService`: cria encomenda e coordena itens, materiais, pagamentos, alterações, produção, entrega e cancelamento usando os métodos da entidade `Encomenda`.

### DTOs

DTO significa *Data Transfer Object*. O código não entrega entidades JPA diretamente como JSON. DTOs definem o formato de entrada e saída, evitam expor relações internas recursivas e permitem validar o corpo antes de entrar no domínio.

`RestApiDtos` agrupa records de cadastro e comandos HTTP. `EncomendaResumoResponse` oferece campos resumidos; `EncomendaDetalheResponse` oferece a encomenda e seus itens, materiais, pagamentos, solicitações e entrega. Os métodos `from(...)` transformam entidade em DTO.

Em records, os componentes geram automaticamente construtor, acessores e métodos comuns como `equals`, `hashCode` e `toString`. Records são imutáveis depois de criados.

## 7. Endpoints disponíveis

Todas as rotas abaixo têm prefixo `/api`.

### Agenda

| Verbo | Rota | Uso |
|---|---|---|
| POST | `/agendas-semana` | cria agenda |
| GET | `/agendas-semana` | lista agendas |
| GET | `/agendas-semana/{id}` | busca por ID |
| GET | `/agendas-semana/por-data?data=AAAA-MM-DD` | encontra agenda que cobre a data |
| PATCH | `/agendas-semana/{id}/capacidade` | altera capacidade respeitando reservas |

### Cadastros

| Verbo | Rotas |
|---|---|
| POST, GET | `/clientes`; também `GET /clientes/{id}` e `GET /clientes?nome=...` |
| POST, GET | `/colaboradores`; também `GET /colaboradores/{id}` |
| POST, GET | `/produtos-catalogo`; também `GET /produtos-catalogo/{id}` |
| POST, GET | `/materiais-especiais`; também `GET /materiais-especiais/{id}` |

### Encomendas e consultas

| Verbo | Rota | Uso |
|---|---|---|
| POST | `/encomendas` | cria encomenda, itens e materiais opcionais |
| GET | `/encomendas` | lista com filtros opcionais `status`, `clienteId`, `agendaSemanaId`, `dataInicio`, `dataFim` |
| GET | `/encomendas/{id}` | detalhe completo |
| GET | `/encomendas/painel-andamento` | totais e grupos por status |
| GET | `/encomendas/calendario-entregas?dataInicio=...&dataFim=...` | calendário de entregas |
| GET, POST | `/encomendas/{id}/itens` | lista/adiciona item |
| GET, POST | `/encomendas/{id}/materiais-especiais` | lista/adiciona material |
| POST | `/encomendas/{id}/materiais-especiais/{itemId}/confirmar-compra` | confirma compra de material |
| POST | `/encomendas/{id}/materiais-especiais/conferir` | conclui conferência |
| GET, POST | `/encomendas/{id}/pagamentos` | lista/registra pagamento |
| POST | `/encomendas/{id}/pagamentos/{pagamentoId}/estorno` | estorna com motivo |
| POST | `/encomendas/{id}/liberar-producao` | executa Trava 02 |
| GET, POST | `/encomendas/{id}/solicitacoes-alteracao` | lista/cria solicitação |
| PATCH | `/encomendas/{id}/solicitacoes-alteracao/{solicitacaoId}/aprovar` | aprova com avaliador e custo |
| PATCH | `/encomendas/{id}/solicitacoes-alteracao/{solicitacaoId}/recusar` | recusa com motivo |
| POST | `/encomendas/{id}/marcar-pronto` | muda produção para pronto |
| GET | `/encomendas/{id}/entrega` | consulta entrega |
| POST | `/encomendas/{id}/entrega/concluir` | executa Trava 04 |
| POST | `/encomendas/{id}/cancelar` | cancela com motivo e libera vaga |

As operações de componentes são aninhadas em `/encomendas/{id}` para aplicar as regras da raiz do agregado. A API ainda não oferece PUT/DELETE para cadastros básicos.

Exemplo de corpo para criar encomenda (os IDs precisam existir e o prazo precisa estar dentro da agenda escolhida):

```json
{
  "codigo": "ENC-100",
  "clienteId": 1,
  "atendenteId": 2,
  "agendaSemanaId": 3,
  "canalOrigem": "WHATSAPP",
  "dataPrazoPrometido": "2026-12-20",
  "valorSinalExigido": 50.00,
  "prazoAlteracaoSemCustoDias": 3,
  "tipoEntrega": "RETIRADA_LOJA",
  "observacoesGerais": "Tema azul e branco",
  "itens": [
    {
      "produtoId": 4,
      "quantidade": 2,
      "valorUnitario": 75.00,
      "personalizacao": "Nome e data na embalagem"
    }
  ],
  "materiaisEspeciais": [
    {
      "materialId": 5,
      "quantidadeNecessaria": 1.50,
      "observacao": "Confirmar cor com o cliente"
    }
  ]
}
```

Os campos `itens` e `materiaisEspeciais` podem ser omitidos na criação; porém, sem item a encomenda não pode ser liberada para produção. Para entrega em domicílio, use `"tipoEntrega": "ENTREGA_DOMICILIO"` e informe `enderecoEntrega`.

## 8. Validação e erros HTTP

`GlobalExceptionHandler`, anotado com `@RestControllerAdvice`, traduz exceções em JSON padronizado (`ErroResposta`):

| Situação | Status HTTP |
|---|---:|
| recurso não encontrado | 404 |
| regra de negócio violada | 422 |
| DTO inválido, JSON malformado ou argumento inválido | 400 |
| chave única duplicada ou conflito de integridade | 409 |

Os campos de erro incluem horário, status, tipo de erro, mensagem, URI da requisição e detalhes de validação. Exemplo conceitual: tentar concluir entrega com saldo pendente resulta em `422`, não em `500`.

## 9. Testes e o que eles cobrem

O `pom.xml` usa Java 21 e Spring Boot 3.4.5. As dependências principais são Spring Web, Spring Data JPA, Bean Validation, MySQL Connector/J, H2 e Spring Boot Test.

Os 19 testes existentes cobrem:

- 4 testes de agenda e capacidade;
- 5 testes das quatro travas de domínio e do resumo para WhatsApp;
- 1 teste de mapeamento JPA com persistência H2;
- 5 testes de consulta, filtros, painel, calendário e 404;
- 3 testes MVC das rotas de agenda e consulta;
- 1 teste de contexto Spring Boot.

Os novos endpoints de cadastro e comando não têm ainda uma classe de teste automatizada própria. Durante a implementação, foram compilados e percorridos manualmente por HTTP: cadastro de cliente, colaboradores, material e produto; criação de encomenda; pagamento; compra/conferência de material; liberação da produção; solicitação e aprovação de alteração; quitação do saldo; e conclusão de entrega.

Comandos normais, a partir da raiz do projeto:

```cmd
mvn test
mvn spring-boot:run
```

Se a porta 8080 já estiver ocupada, uma segunda instância não consegue iniciar. Pare a primeira ou escolha outra porta com `SERVER_PORT`.

## 10. Perguntas prováveis do professor

### Sobre JPA, tabelas e anotações

**1. Qual a diferença entre `@Entity` e `@Table`?**

`@Entity` torna a classe persistente para JPA. `@Table` configura detalhes da tabela, como o nome físico. A classe precisa ser entidade para o JPA gerenciá-la; a tabela pode ser configurada separadamente.

**2. Para que servem `@Id` e `@GeneratedValue`?**

`@Id` identifica a chave primária. `@GeneratedValue(IDENTITY)` delega a geração do ID ao banco, normalmente por auto incremento.

**3. O que significa `@Column(nullable = false)`?**

Configura a coluna como obrigatória no schema. A validação de entrada também pode exigir o valor, mas a restrição do banco protege a persistência mesmo se uma chamada não passar pelo mesmo DTO.

**4. Por que os enums usam `EnumType.STRING`?**

Para gravar nomes como `PRONTO` em vez de posições numéricas. Assim a persistência não depende da ordem em que os valores aparecem no enum.

**5. Qual a diferença entre `mappedBy` e `@JoinColumn`?**

`@JoinColumn` identifica a coluna da chave estrangeira no lado proprietário. `mappedBy` indica o lado inverso, que referencia a propriedade do proprietário.

**6. Por que há `cascade = ALL` e `orphanRemoval = true` na encomenda?**

Os filhos pertencem ao ciclo de vida do agregado. Persistir a encomenda persiste seus itens, pagamentos, materiais e solicitações; remover um filho da coleção gerenciada pode removê-lo da tabela.

**7. `@ManyToOne` representa o quê?**

Muitas entidades deste lado podem apontar para uma entidade do outro lado, como várias encomendas para um cliente.

**8. Para que serve `FetchType.LAZY`?**

Adia o carregamento de relações até serem usadas. Reduz leituras desnecessárias; como `open-in-view` está desativado, o service monta DTOs enquanto a transação ainda está aberta.

**9. Por que dinheiro está em `BigDecimal`?**

Para evitar imprecisão de ponto flutuante em valores decimais. O banco persiste valores monetários com precisão e escala.

### Sobre arquitetura e API

**10. Por que retornar DTO em vez de entidade JPA?**

O DTO define o contrato público da API, evita expor todos os campos e relações internas e impede serialização recursiva entre entidades relacionadas.

**11. O que faz `@RestController`?**

Registra a classe como controller REST e serializa os valores retornados no corpo da resposta, normalmente para JSON.

**12. O que `@Valid` faz?**

Executa validações Bean Validation do DTO antes de chamar o método do controller. As anotações indicam campos obrigatórios, tamanhos e valores mínimos.

**13. O que `@Transactional` protege?**

Agrupa mudanças numa unidade atômica. Se falhar a criação de uma encomenda depois de reservar uma vaga, a transação evita deixar meia operação gravada.

**14. O que são repositórios Spring Data?**

Interfaces que herdam operações CRUD e consultas derivadas do nome dos métodos. Hibernate/Spring Data implementam o acesso ao banco sem SQL manual nesses casos.

**15. Por que há controllers diferentes para leitura e comandos de encomenda?**

Separar consulta de operações de negócio mantém responsabilidades mais claras. A rota GET existente continua no controller de consulta; criação e transições ficam no controller de comandos.

### Sobre regras

**16. Em que momento a vaga é reservada?**

No construtor da encomenda, depois que as referências e o prazo são validados e a entrega é construída. A agenda recusa se não há vaga.

**17. Como é calculado o valor total?**

Soma subtotais dos itens (`quantidade × preço unitário`) e custos das alterações aprovadas. Solicitação pendente ou recusada não aumenta o total.

**18. Como o sistema sabe que o sinal foi pago?**

Soma pagamentos `CONFIRMADO` e compara com `valorSinalExigido`. Estornos não entram nessa soma.

**19. O que precisa acontecer para entrar em produção?**

Status correto, ao menos um item, sinal exigido não maior que o total, sinal quitado e materiais conferidos/comprados.

**20. Por que uma alteração tem aprovação da Produção?**

Depois do início da produção, mudanças de item não podem ser feitas diretamente. A solicitação formal guarda solicitante, avaliador, custo e motivo, preservando histórico e controle.

**21. O que impede marcar pronto com alteração pendente?**

`marcarComoPronto()` procura solicitações pendentes e lança `RegraNegocioException` se encontrar alguma.

**22. O que impede entregar uma encomenda?**

Ela deve estar `PRONTO`, o saldo calculado deve ser zero e o colaborador responsável precisa estar ativo e pertencer a setor autorizado.

**23. Como cancelar libera capacidade?**

`cancelar(motivo)` muda o status, registra o motivo nas observações e chama `agendaSemana.liberarVaga()`.

### Sobre o banco e limites atuais

**24. O Hibernate cria o usuário do MySQL?**

Não. O usuário é uma conta do servidor MySQL e precisa ser criada por um administrador. `createDatabaseIfNotExist` diz respeito ao schema/banco e depende de privilégios do usuário configurado.

**25. Para que serve `ddl-auto: update`?**

Para ajustar tabelas ao modelo de entidades durante desenvolvimento. Em produção, é preferível usar migrações explícitas versionadas.

**26. Por que os testes usam H2?**

Para testar sem depender de um MySQL externo. O H2 em memória é configurado em modo compatível com MySQL e descartado no fim.

**27. A API tem autenticação?**

Não. As verificações de setor e colaborador ativo são regras de domínio, não autenticação nem autorização HTTP. Qualquer cliente que consiga acessar a API pode chamar as rotas; isso precisa ser considerado antes de publicar fora de ambiente local/acadêmico.

**28. A API tem CRUD completo para todas as entidades?**

Não. Os cadastros básicos têm POST e GET; as operações dos filhos são expostas dentro da encomenda. Não há PUT/DELETE gerais para cadastro nem exclusão de histórico financeiro.

**29. O sistema envia mensagens pelo WhatsApp?**

Não. Só monta um resumo textual local com `gerarResumoWhatsApp()`.

**30. O que aconteceria se duas requisições tentassem reservar a última vaga ao mesmo tempo?**

O método de domínio verifica e incrementa a capacidade, mas o mapeamento atual não declara `@Version` nem lock pessimista (`@Lock`). Para uso concorrente real, seria necessário acrescentar controle de concorrência/transação adequado para impedir sobre-reserva.

## 11. Roteiro curto para apresentar

1. Comece pela necessidade: controlar capacidade, pagamento, produção, alterações e entrega.
2. Mostre a arquitetura em camadas e explique que `Encomenda` é a raiz do agregado.
3. Mostre as relações JPA e a tabela de junção produto-material.
4. Explique uma encomenda desde a criação até a entrega, destacando cada trava.
5. Demonstre que serviços controlam transação e controllers expõem DTOs JSON.
6. Feche com os testes H2, a API disponível e as limitações atuais (sem autenticação, sem UI, sem PUT/DELETE gerais e sem integrações externas).
