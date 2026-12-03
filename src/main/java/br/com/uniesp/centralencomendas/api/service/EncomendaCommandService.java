package br.com.uniesp.centralencomendas.api.service;

import br.com.uniesp.centralencomendas.agendasemana.entity.AgendaSemana;
import br.com.uniesp.centralencomendas.agendasemana.repository.AgendaSemanaRepository;
import br.com.uniesp.centralencomendas.api.dto.RestApiDtos;
import br.com.uniesp.centralencomendas.cliente.entity.Cliente;
import br.com.uniesp.centralencomendas.cliente.repository.ClienteRepository;
import br.com.uniesp.centralencomendas.colaborador.entity.Colaborador;
import br.com.uniesp.centralencomendas.colaborador.repository.ColaboradorRepository;
import br.com.uniesp.centralencomendas.encomenda.dto.EncomendaDetalheResponse;
import br.com.uniesp.centralencomendas.encomenda.entity.Encomenda;
import br.com.uniesp.centralencomendas.encomenda.repository.EncomendaRepository;
import br.com.uniesp.centralencomendas.entrega.entity.Entrega;
import br.com.uniesp.centralencomendas.itemencomenda.entity.ItemEncomenda;
import br.com.uniesp.centralencomendas.itemmaterialencomenda.entity.ItemMaterialEncomenda;
import br.com.uniesp.centralencomendas.materialespecial.entity.MaterialEspecial;
import br.com.uniesp.centralencomendas.materialespecial.repository.MaterialEspecialRepository;
import br.com.uniesp.centralencomendas.pagamento.entity.Pagamento;
import br.com.uniesp.centralencomendas.produtocatalogo.entity.ProdutoCatalogo;
import br.com.uniesp.centralencomendas.produtocatalogo.repository.ProdutoCatalogoRepository;
import br.com.uniesp.centralencomendas.shared.exception.RecursoNaoEncontradoException;
import br.com.uniesp.centralencomendas.shared.exception.RegraNegocioException;
import br.com.uniesp.centralencomendas.solicitacaoalteracao.entity.SolicitacaoAlteracao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class EncomendaCommandService {

    private final EncomendaRepository encomendaRepository;
    private final ClienteRepository clienteRepository;
    private final ColaboradorRepository colaboradorRepository;
    private final AgendaSemanaRepository agendaRepository;
    private final ProdutoCatalogoRepository produtoRepository;
    private final MaterialEspecialRepository materialRepository;

    public EncomendaCommandService(
            EncomendaRepository encomendaRepository,
            ClienteRepository clienteRepository,
            ColaboradorRepository colaboradorRepository,
            AgendaSemanaRepository agendaRepository,
            ProdutoCatalogoRepository produtoRepository,
            MaterialEspecialRepository materialRepository
    ) {
        this.encomendaRepository = encomendaRepository;
        this.clienteRepository = clienteRepository;
        this.colaboradorRepository = colaboradorRepository;
        this.agendaRepository = agendaRepository;
        this.produtoRepository = produtoRepository;
        this.materialRepository = materialRepository;
    }

    @Transactional
    public EncomendaDetalheResponse criar(RestApiDtos.EncomendaRequest request) {
        if (encomendaRepository.findByCodigoIgnoreCase(request.codigo().trim()).isPresent()) {
            throw new RegraNegocioException("Ja existe encomenda cadastrada com o codigo '" + request.codigo().trim() + "'.");
        }
        Cliente cliente = cliente(request.clienteId());
        Colaborador atendente = colaborador(request.atendenteId());
        AgendaSemana agenda = agenda(request.agendaSemanaId());
        Encomenda encomenda = new Encomenda(request.codigo(), cliente, atendente, agenda,
                request.canalOrigem(), request.dataPrazoPrometido(), request.valorSinalExigido(),
                request.prazoAlteracaoSemCustoDias(), request.tipoEntrega(), request.enderecoEntrega(),
                request.observacoesGerais());

        if (request.itens() != null) {
            request.itens().forEach(item -> encomenda.adicionarItem(produto(item.produtoId()), item.quantidade(),
                    item.valorUnitario(), item.personalizacao()));
        }
        if (request.materiaisEspeciais() != null) {
            request.materiaisEspeciais().forEach(material -> encomenda.adicionarMaterialEspecial(
                    material(material.materialId()), material.quantidadeNecessaria(), material.observacao()));
        }
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse adicionarItem(Long encomendaId, RestApiDtos.ItemPedidoRequest request) {
        Encomenda encomenda = encomenda(encomendaId);
        encomenda.adicionarItem(produto(request.produtoId()), request.quantidade(), request.valorUnitario(), request.personalizacao());
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse adicionarMaterial(Long encomendaId, RestApiDtos.MaterialPedidoRequest request) {
        Encomenda encomenda = encomenda(encomendaId);
        encomenda.adicionarMaterialEspecial(material(request.materialId()), request.quantidadeNecessaria(), request.observacao());
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse confirmarCompraMaterial(Long encomendaId, Long itemMaterialId) {
        Encomenda encomenda = encomenda(encomendaId);
        ItemMaterialEncomenda item = encomenda.getMateriaisEspeciais().stream()
                .filter(material -> material.getId().equals(itemMaterialId)).findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Material da encomenda nao encontrado com id " + itemMaterialId + "."));
        encomenda.confirmarCompraMaterial(item);
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse concluirChecagemMateriais(Long encomendaId) {
        Encomenda encomenda = encomenda(encomendaId);
        encomenda.concluirChecagemMateriais();
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse registrarPagamento(Long encomendaId, RestApiDtos.PagamentoRequest request) {
        Encomenda encomenda = encomenda(encomendaId);
        encomenda.registrarPagamento(request.valor(), request.tipo(), request.forma(),
                colaborador(request.registradoPorId()), request.observacao());
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse estornarPagamento(Long encomendaId, Long pagamentoId, RestApiDtos.EstornoRequest request) {
        Encomenda encomenda = encomenda(encomendaId);
        Pagamento pagamento = encomenda.getPagamentos().stream().filter(p -> p.getId().equals(pagamentoId)).findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pagamento nao encontrado com id " + pagamentoId + "."));
        encomenda.estornarPagamento(pagamento, request.motivo());
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse liberarProducao(Long encomendaId) {
        Encomenda encomenda = encomenda(encomendaId);
        encomenda.liberarParaProducao();
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse solicitarAlteracao(Long encomendaId, RestApiDtos.SolicitacaoAlteracaoRequest request) {
        Encomenda encomenda = encomenda(encomendaId);
        encomenda.solicitarAlteracao(request.descricaoMudanca(), request.custoAdicionalEstimado(),
                colaborador(request.solicitanteId()), LocalDate.now());
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse aprovarAlteracao(Long encomendaId, Long solicitacaoId,
                                                     RestApiDtos.DecisaoAlteracaoRequest request) {
        Encomenda encomenda = encomenda(encomendaId);
        SolicitacaoAlteracao solicitacao = solicitacao(encomenda, solicitacaoId);
        if (request.custoAdicionalConfirmado() == null) {
            throw new RegraNegocioException("Informe custoAdicionalConfirmado para aprovar a solicitacao.");
        }
        encomenda.aprovarSolicitacaoAlteracao(solicitacao, colaborador(request.avaliadorId()),
                request.custoAdicionalConfirmado(), request.motivo());
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse recusarAlteracao(Long encomendaId, Long solicitacaoId,
                                                     RestApiDtos.DecisaoAlteracaoRequest request) {
        Encomenda encomenda = encomenda(encomendaId);
        SolicitacaoAlteracao solicitacao = solicitacao(encomenda, solicitacaoId);
        encomenda.recusarSolicitacaoAlteracao(solicitacao, colaborador(request.avaliadorId()), request.motivo());
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse marcarPronto(Long encomendaId) {
        Encomenda encomenda = encomenda(encomendaId);
        encomenda.marcarComoPronto();
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse concluirEntrega(Long encomendaId, RestApiDtos.ConcluirEntregaRequest request) {
        Encomenda encomenda = encomenda(encomendaId);
        encomenda.concluirEntrega(colaborador(request.responsavelId()));
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional
    public EncomendaDetalheResponse cancelar(Long encomendaId, RestApiDtos.CancelarEncomendaRequest request) {
        Encomenda encomenda = encomenda(encomendaId);
        encomenda.cancelar(request.motivo());
        return detalhe(encomendaRepository.save(encomenda));
    }

    @Transactional(readOnly = true)
    public EncomendaDetalheResponse buscar(Long encomendaId) {
        return detalhe(encomenda(encomendaId));
    }

    @Transactional(readOnly = true)
    public List<EncomendaDetalheResponse.ItemDetalheDto> listarItens(Long encomendaId) {
        return encomenda(encomendaId).getItens().stream().map(EncomendaDetalheResponse.ItemDetalheDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<EncomendaDetalheResponse.MaterialDetalheDto> listarMateriais(Long encomendaId) {
        return encomenda(encomendaId).getMateriaisEspeciais().stream().map(EncomendaDetalheResponse.MaterialDetalheDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<EncomendaDetalheResponse.PagamentoDetalheDto> listarPagamentos(Long encomendaId) {
        return encomenda(encomendaId).getPagamentos().stream().map(EncomendaDetalheResponse.PagamentoDetalheDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<EncomendaDetalheResponse.SolicitacaoAlteracaoDetalheDto> listarSolicitacoes(Long encomendaId) {
        return encomenda(encomendaId).getSolicitacoesAlteracao().stream()
                .map(EncomendaDetalheResponse.SolicitacaoAlteracaoDetalheDto::from).toList();
    }

    @Transactional(readOnly = true)
    public EncomendaDetalheResponse.EntregaDetalheDto buscarEntrega(Long encomendaId) {
        return EncomendaDetalheResponse.EntregaDetalheDto.from(encomenda(encomendaId).getEntrega());
    }

    private Encomenda encomenda(Long id) {
        return encomendaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Encomenda nao encontrada com id " + id + "."));
    }

    private Cliente cliente(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente nao encontrado com id " + id + "."));
    }

    private Colaborador colaborador(Long id) {
        return colaboradorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador nao encontrado com id " + id + "."));
    }

    private AgendaSemana agenda(Long id) {
        return agendaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agenda semanal nao encontrada com id " + id + "."));
    }

    private ProdutoCatalogo produto(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto nao encontrado com id " + id + "."));
    }

    private MaterialEspecial material(Long id) {
        return materialRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Material especial nao encontrado com id " + id + "."));
    }

    private SolicitacaoAlteracao solicitacao(Encomenda encomenda, Long solicitacaoId) {
        return encomenda.getSolicitacoesAlteracao().stream().filter(s -> s.getId().equals(solicitacaoId)).findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitacao de alteracao nao encontrada com id " + solicitacaoId + "."));
    }

    private EncomendaDetalheResponse detalhe(Encomenda encomenda) {
        return EncomendaDetalheResponse.from(encomenda);
    }
}
