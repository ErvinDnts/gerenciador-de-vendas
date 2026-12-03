package br.com.uniesp.centralencomendas.api.controller;

import br.com.uniesp.centralencomendas.api.dto.RestApiDtos;
import br.com.uniesp.centralencomendas.api.service.EncomendaCommandService;
import br.com.uniesp.centralencomendas.encomenda.dto.EncomendaDetalheResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/encomendas")
public class EncomendaCommandController {

    private final EncomendaCommandService service;

    public EncomendaCommandController(EncomendaCommandService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EncomendaDetalheResponse criar(@Valid @RequestBody RestApiDtos.EncomendaRequest request) {
        return service.criar(request);
    }

    @GetMapping("/{id}/itens")
    public List<EncomendaDetalheResponse.ItemDetalheDto> listarItens(@PathVariable Long id) {
        return service.listarItens(id);
    }

    @PostMapping("/{id}/itens")
    @ResponseStatus(HttpStatus.CREATED)
    public EncomendaDetalheResponse adicionarItem(@PathVariable Long id,
                                                   @Valid @RequestBody RestApiDtos.ItemPedidoRequest request) {
        return service.adicionarItem(id, request);
    }

    @GetMapping("/{id}/materiais-especiais")
    public List<EncomendaDetalheResponse.MaterialDetalheDto> listarMateriais(@PathVariable Long id) {
        return service.listarMateriais(id);
    }

    @PostMapping("/{id}/materiais-especiais")
    @ResponseStatus(HttpStatus.CREATED)
    public EncomendaDetalheResponse adicionarMaterial(@PathVariable Long id,
                                                       @Valid @RequestBody RestApiDtos.MaterialPedidoRequest request) {
        return service.adicionarMaterial(id, request);
    }

    @PostMapping("/{id}/materiais-especiais/{itemId}/confirmar-compra")
    public EncomendaDetalheResponse confirmarCompraMaterial(@PathVariable Long id, @PathVariable Long itemId) {
        return service.confirmarCompraMaterial(id, itemId);
    }

    @PostMapping("/{id}/materiais-especiais/conferir")
    public EncomendaDetalheResponse concluirChecagemMateriais(@PathVariable Long id) {
        return service.concluirChecagemMateriais(id);
    }

    @GetMapping("/{id}/pagamentos")
    public List<EncomendaDetalheResponse.PagamentoDetalheDto> listarPagamentos(@PathVariable Long id) {
        return service.listarPagamentos(id);
    }

    @PostMapping("/{id}/pagamentos")
    @ResponseStatus(HttpStatus.CREATED)
    public EncomendaDetalheResponse registrarPagamento(@PathVariable Long id,
                                                        @Valid @RequestBody RestApiDtos.PagamentoRequest request) {
        return service.registrarPagamento(id, request);
    }

    @PostMapping("/{id}/pagamentos/{pagamentoId}/estorno")
    public EncomendaDetalheResponse estornarPagamento(@PathVariable Long id, @PathVariable Long pagamentoId,
                                                       @Valid @RequestBody RestApiDtos.EstornoRequest request) {
        return service.estornarPagamento(id, pagamentoId, request);
    }

    @PostMapping("/{id}/liberar-producao")
    public EncomendaDetalheResponse liberarProducao(@PathVariable Long id) {
        return service.liberarProducao(id);
    }

    @GetMapping("/{id}/solicitacoes-alteracao")
    public List<EncomendaDetalheResponse.SolicitacaoAlteracaoDetalheDto> listarSolicitacoes(@PathVariable Long id) {
        return service.listarSolicitacoes(id);
    }

    @PostMapping("/{id}/solicitacoes-alteracao")
    @ResponseStatus(HttpStatus.CREATED)
    public EncomendaDetalheResponse solicitarAlteracao(@PathVariable Long id,
                                                        @Valid @RequestBody RestApiDtos.SolicitacaoAlteracaoRequest request) {
        return service.solicitarAlteracao(id, request);
    }

    @PatchMapping("/{id}/solicitacoes-alteracao/{solicitacaoId}/aprovar")
    public EncomendaDetalheResponse aprovarAlteracao(@PathVariable Long id, @PathVariable Long solicitacaoId,
                                                      @Valid @RequestBody RestApiDtos.DecisaoAlteracaoRequest request) {
        return service.aprovarAlteracao(id, solicitacaoId, request);
    }

    @PatchMapping("/{id}/solicitacoes-alteracao/{solicitacaoId}/recusar")
    public EncomendaDetalheResponse recusarAlteracao(@PathVariable Long id, @PathVariable Long solicitacaoId,
                                                      @Valid @RequestBody RestApiDtos.DecisaoAlteracaoRequest request) {
        return service.recusarAlteracao(id, solicitacaoId, request);
    }

    @PostMapping("/{id}/marcar-pronto")
    public EncomendaDetalheResponse marcarPronto(@PathVariable Long id) {
        return service.marcarPronto(id);
    }

    @GetMapping("/{id}/entrega")
    public EncomendaDetalheResponse.EntregaDetalheDto buscarEntrega(@PathVariable Long id) {
        return service.buscarEntrega(id);
    }

    @PostMapping("/{id}/entrega/concluir")
    public EncomendaDetalheResponse concluirEntrega(@PathVariable Long id,
                                                     @Valid @RequestBody RestApiDtos.ConcluirEntregaRequest request) {
        return service.concluirEntrega(id, request);
    }

    @PostMapping("/{id}/cancelar")
    public EncomendaDetalheResponse cancelar(@PathVariable Long id,
                                              @Valid @RequestBody RestApiDtos.CancelarEncomendaRequest request) {
        return service.cancelar(id, request);
    }
}
