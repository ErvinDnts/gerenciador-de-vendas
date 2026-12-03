package br.com.uniesp.centralencomendas.api.controller;

import br.com.uniesp.centralencomendas.api.dto.RestApiDtos;
import br.com.uniesp.centralencomendas.api.service.CadastroService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CadastroController {

    private final CadastroService cadastroService;

    public CadastroController(CadastroService cadastroService) {
        this.cadastroService = cadastroService;
    }

    @PostMapping("/clientes")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public RestApiDtos.ClienteResponse criarCliente(@Valid @RequestBody RestApiDtos.ClienteRequest request) {
        return cadastroService.criarCliente(request);
    }

    @GetMapping("/clientes")
    public List<RestApiDtos.ClienteResponse> listarClientes(@RequestParam(required = false) String nome) {
        return cadastroService.listarClientes(nome);
    }

    @GetMapping("/clientes/{id}")
    public RestApiDtos.ClienteResponse buscarCliente(@PathVariable Long id) {
        return cadastroService.buscarCliente(id);
    }

    @PostMapping("/colaboradores")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public RestApiDtos.ColaboradorResponse criarColaborador(@Valid @RequestBody RestApiDtos.ColaboradorRequest request) {
        return cadastroService.criarColaborador(request);
    }

    @GetMapping("/colaboradores")
    public List<RestApiDtos.ColaboradorResponse> listarColaboradores() {
        return cadastroService.listarColaboradores();
    }

    @GetMapping("/colaboradores/{id}")
    public RestApiDtos.ColaboradorResponse buscarColaborador(@PathVariable Long id) {
        return cadastroService.buscarColaborador(id);
    }

    @PostMapping("/materiais-especiais")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public RestApiDtos.MaterialEspecialResponse criarMaterial(@Valid @RequestBody RestApiDtos.MaterialEspecialRequest request) {
        return cadastroService.criarMaterial(request);
    }

    @GetMapping("/materiais-especiais")
    public List<RestApiDtos.MaterialEspecialResponse> listarMateriais() {
        return cadastroService.listarMateriais();
    }

    @GetMapping("/materiais-especiais/{id}")
    public RestApiDtos.MaterialEspecialResponse buscarMaterial(@PathVariable Long id) {
        return cadastroService.buscarMaterial(id);
    }

    @PostMapping("/produtos-catalogo")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public RestApiDtos.ProdutoResponse criarProduto(@Valid @RequestBody RestApiDtos.ProdutoRequest request) {
        return cadastroService.criarProduto(request);
    }

    @GetMapping("/produtos-catalogo")
    public List<RestApiDtos.ProdutoResponse> listarProdutos() {
        return cadastroService.listarProdutos();
    }

    @GetMapping("/produtos-catalogo/{id}")
    public RestApiDtos.ProdutoResponse buscarProduto(@PathVariable Long id) {
        return cadastroService.buscarProduto(id);
    }
}
