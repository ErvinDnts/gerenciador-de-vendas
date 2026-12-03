package br.com.uniesp.centralencomendas.api.service;

import br.com.uniesp.centralencomendas.api.dto.RestApiDtos;
import br.com.uniesp.centralencomendas.cliente.entity.Cliente;
import br.com.uniesp.centralencomendas.cliente.repository.ClienteRepository;
import br.com.uniesp.centralencomendas.colaborador.entity.Colaborador;
import br.com.uniesp.centralencomendas.colaborador.repository.ColaboradorRepository;
import br.com.uniesp.centralencomendas.materialespecial.entity.MaterialEspecial;
import br.com.uniesp.centralencomendas.materialespecial.repository.MaterialEspecialRepository;
import br.com.uniesp.centralencomendas.produtocatalogo.entity.ProdutoCatalogo;
import br.com.uniesp.centralencomendas.produtocatalogo.repository.ProdutoCatalogoRepository;
import br.com.uniesp.centralencomendas.shared.exception.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CadastroService {

    private final ClienteRepository clienteRepository;
    private final ColaboradorRepository colaboradorRepository;
    private final ProdutoCatalogoRepository produtoRepository;
    private final MaterialEspecialRepository materialRepository;

    public CadastroService(
            ClienteRepository clienteRepository,
            ColaboradorRepository colaboradorRepository,
            ProdutoCatalogoRepository produtoRepository,
            MaterialEspecialRepository materialRepository
    ) {
        this.clienteRepository = clienteRepository;
        this.colaboradorRepository = colaboradorRepository;
        this.produtoRepository = produtoRepository;
        this.materialRepository = materialRepository;
    }

    @Transactional
    public RestApiDtos.ClienteResponse criarCliente(RestApiDtos.ClienteRequest request) {
        return cliente(clienteRepository.save(new Cliente(
                request.nome(), request.telefone(), request.email(), request.observacoes()
        )));
    }

    @Transactional(readOnly = true)
    public List<RestApiDtos.ClienteResponse> listarClientes(String nome) {
        List<Cliente> clientes = nome == null || nome.isBlank()
                ? clienteRepository.findAll()
                : clienteRepository.findByNomeContainingIgnoreCase(nome);
        return clientes.stream().map(this::cliente).toList();
    }

    @Transactional(readOnly = true)
    public RestApiDtos.ClienteResponse buscarCliente(Long id) {
        return cliente(clienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente nao encontrado com id " + id + ".")));
    }

    @Transactional
    public RestApiDtos.ColaboradorResponse criarColaborador(RestApiDtos.ColaboradorRequest request) {
        return colaborador(colaboradorRepository.save(new Colaborador(
                request.nome(), request.email(), request.setor()
        )));
    }

    @Transactional(readOnly = true)
    public List<RestApiDtos.ColaboradorResponse> listarColaboradores() {
        return colaboradorRepository.findAll().stream().map(this::colaborador).toList();
    }

    @Transactional(readOnly = true)
    public RestApiDtos.ColaboradorResponse buscarColaborador(Long id) {
        return colaborador(colaboradorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador nao encontrado com id " + id + ".")));
    }

    @Transactional
    public RestApiDtos.MaterialEspecialResponse criarMaterial(RestApiDtos.MaterialEspecialRequest request) {
        return material(materialRepository.save(new MaterialEspecial(
                request.nome(), request.descricao(), request.unidadeMedida(), request.fornecedorSugerido()
        )));
    }

    @Transactional(readOnly = true)
    public List<RestApiDtos.MaterialEspecialResponse> listarMateriais() {
        return materialRepository.findAll().stream().map(this::material).toList();
    }

    @Transactional(readOnly = true)
    public RestApiDtos.MaterialEspecialResponse buscarMaterial(Long id) {
        return material(materialRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Material especial nao encontrado com id " + id + ".")));
    }

    @Transactional
    public RestApiDtos.ProdutoResponse criarProduto(RestApiDtos.ProdutoRequest request) {
        ProdutoCatalogo produto = new ProdutoCatalogo(
                request.nome(), request.descricao(), request.categoria(), request.precoBase(), request.pesoCapacidade()
        );
        if (request.materiaisEspeciaisIds() != null) {
            request.materiaisEspeciaisIds().stream().distinct().map(this::materialEntity)
                    .forEach(produto::associarMaterialEspecial);
        }
        return produto(produtoRepository.save(produto));
    }

    @Transactional(readOnly = true)
    public List<RestApiDtos.ProdutoResponse> listarProdutos() {
        return produtoRepository.findAll().stream().map(this::produto).toList();
    }

    @Transactional(readOnly = true)
    public RestApiDtos.ProdutoResponse buscarProduto(Long id) {
        return produto(produtoEntity(id));
    }

    private MaterialEspecial materialEntity(Long id) {
        return materialRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Material especial nao encontrado com id " + id + "."));
    }

    private ProdutoCatalogo produtoEntity(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto nao encontrado com id " + id + "."));
    }

    private RestApiDtos.ClienteResponse cliente(Cliente cliente) {
        return new RestApiDtos.ClienteResponse(cliente.getId(), cliente.getNome(), cliente.getTelefone(),
                cliente.getEmail(), cliente.getObservacoes());
    }

    private RestApiDtos.ColaboradorResponse colaborador(Colaborador colaborador) {
        return new RestApiDtos.ColaboradorResponse(colaborador.getId(), colaborador.getNome(), colaborador.getEmail(),
                colaborador.getSetor(), colaborador.isAtivo());
    }

    private RestApiDtos.MaterialEspecialResponse material(MaterialEspecial material) {
        return new RestApiDtos.MaterialEspecialResponse(material.getId(), material.getNome(), material.getDescricao(),
                material.getUnidadeMedida(), material.getFornecedorSugerido(), material.isAtivo());
    }

    private RestApiDtos.ProdutoResponse produto(ProdutoCatalogo produto) {
        Set<Long> materiaisIds = produto.getMateriaisEspeciais().stream()
                .map(MaterialEspecial::getId).collect(Collectors.toUnmodifiableSet());
        return new RestApiDtos.ProdutoResponse(produto.getId(), produto.getNome(), produto.getDescricao(),
                produto.getCategoria(), produto.getPrecoBase(), produto.getPesoCapacidade(), produto.isAtivo(), materiaisIds);
    }
}
