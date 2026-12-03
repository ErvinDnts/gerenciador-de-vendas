package br.com.uniesp.centralencomendas.api.dto;

import br.com.uniesp.centralencomendas.shared.enums.CanalOrigem;
import br.com.uniesp.centralencomendas.shared.enums.CategoriaProduto;
import br.com.uniesp.centralencomendas.shared.enums.FormaPagamento;
import br.com.uniesp.centralencomendas.shared.enums.SetorColaborador;
import br.com.uniesp.centralencomendas.shared.enums.TipoEntrega;
import br.com.uniesp.centralencomendas.shared.enums.TipoPagamento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public final class RestApiDtos {

    private RestApiDtos() {
    }

    public record ClienteRequest(
            @NotBlank @Size(max = 120) String nome,
            @NotBlank @Size(max = 25) String telefone,
            @Size(max = 120) String email,
            @Size(max = 500) String observacoes
    ) {
    }

    public record ClienteResponse(
            Long id, String nome, String telefone, String email, String observacoes
    ) {
    }

    public record ColaboradorRequest(
            @NotBlank @Size(max = 120) String nome,
            @NotBlank @Size(max = 120) String email,
            @NotNull SetorColaborador setor
    ) {
    }

    public record ColaboradorResponse(
            Long id, String nome, String email, SetorColaborador setor, boolean ativo
    ) {
    }

    public record ProdutoRequest(
            @NotBlank @Size(max = 120) String nome,
            @Size(max = 500) String descricao,
            @NotNull CategoriaProduto categoria,
            @NotNull @DecimalMin(value = "0.01") BigDecimal precoBase,
            @Min(1) int pesoCapacidade,
            Set<Long> materiaisEspeciaisIds
    ) {
    }

    public record ProdutoResponse(
            Long id, String nome, String descricao, CategoriaProduto categoria,
            BigDecimal precoBase, int pesoCapacidade, boolean ativo, Set<Long> materiaisEspeciaisIds
    ) {
    }

    public record MaterialEspecialRequest(
            @NotBlank @Size(max = 120) String nome,
            @Size(max = 300) String descricao,
            @NotBlank @Size(max = 30) String unidadeMedida,
            @Size(max = 120) String fornecedorSugerido
    ) {
    }

    public record MaterialEspecialResponse(
            Long id, String nome, String descricao, String unidadeMedida,
            String fornecedorSugerido, boolean ativo
    ) {
    }

    public record ItemPedidoRequest(
            @NotNull Long produtoId,
            @Min(1) int quantidade,
            @NotNull @DecimalMin(value = "0.01") BigDecimal valorUnitario,
            @NotBlank @Size(max = 500) String personalizacao
    ) {
    }

    public record MaterialPedidoRequest(
            @NotNull Long materialId,
            @NotNull @DecimalMin(value = "0.01") BigDecimal quantidadeNecessaria,
            @Size(max = 300) String observacao
    ) {
    }

    public record EncomendaRequest(
            @NotBlank @Size(max = 30) String codigo,
            @NotNull Long clienteId,
            @NotNull Long atendenteId,
            @NotNull Long agendaSemanaId,
            @NotNull CanalOrigem canalOrigem,
            @NotNull LocalDate dataPrazoPrometido,
            @NotNull @DecimalMin(value = "0.00") BigDecimal valorSinalExigido,
            @Min(0) int prazoAlteracaoSemCustoDias,
            @NotNull TipoEntrega tipoEntrega,
            @Size(max = 300) String enderecoEntrega,
            @Size(max = 1000) String observacoesGerais,
            List<@Valid ItemPedidoRequest> itens,
            List<@Valid MaterialPedidoRequest> materiaisEspeciais
    ) {
    }

    public record PagamentoRequest(
            @NotNull Long registradoPorId,
            @NotNull @DecimalMin(value = "0.01") BigDecimal valor,
            @NotNull TipoPagamento tipo,
            @NotNull FormaPagamento forma,
            @Size(max = 300) String observacao
    ) {
    }

    public record EstornoRequest(@NotBlank @Size(max = 300) String motivo) {
    }

    public record SolicitacaoAlteracaoRequest(
            @NotNull Long solicitanteId,
            @NotBlank @Size(max = 600) String descricaoMudanca,
            @NotNull @DecimalMin(value = "0.00") BigDecimal custoAdicionalEstimado
    ) {
    }

    public record DecisaoAlteracaoRequest(
            @NotNull Long avaliadorId,
            @DecimalMin(value = "0.00") BigDecimal custoAdicionalConfirmado,
            @Size(max = 500) String motivo
    ) {
    }

    public record ConcluirEntregaRequest(@NotNull Long responsavelId) {
    }

    public record CancelarEncomendaRequest(@NotBlank @Size(max = 500) String motivo) {
    }
}
