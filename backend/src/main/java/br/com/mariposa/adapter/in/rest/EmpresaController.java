package br.com.mariposa.adapter.in.rest;

import br.com.mariposa.adapter.in.rest.dto.AtualizarEmpresaRequest;
import br.com.mariposa.adapter.in.rest.dto.CadastrarEmpresaRequest;
import br.com.mariposa.adapter.in.rest.dto.EmpresaResponse;
import br.com.mariposa.adapter.in.rest.dto.EmpresaResumoResponse;
import br.com.mariposa.adapter.in.rest.dto.PaginaResponse;
import br.com.mariposa.adapter.in.rest.dto.ResumoEmpresasResponse;
import br.com.mariposa.adapter.in.rest.mapper.EmpresaRestMapper;
import br.com.mariposa.application.port.in.AlterarStatusEmpresaUseCase;
import br.com.mariposa.application.port.in.AtualizarEmpresaUseCase;
import br.com.mariposa.application.port.in.BuscarEmpresaUseCase;
import br.com.mariposa.application.port.in.CadastrarEmpresaUseCase;
import br.com.mariposa.application.port.in.ListarEmpresasUseCase;
import br.com.mariposa.application.port.in.ObterResumoEmpresasUseCase;
import br.com.mariposa.application.port.in.RemoverEmpresaUseCase;
import br.com.mariposa.application.query.FiltroEmpresas;
import br.com.mariposa.domain.model.empresa.Empresa;
import br.com.mariposa.domain.model.empresa.StatusEmpresa;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Adapter de entrada REST do agregado Empresa.
 *
 * <p>Repare que o controller depende <b>das portas</b>, nunca de
 * {@code EmpresaService}. Ele so traduz HTTP -> comando -> HTTP; nao ha regra de
 * negocio aqui.
 */
@RestController
@RequestMapping("/api/v1/empresas")
@Tag(name = "Empresas", description = "Cadastro de empresas da plataforma")
public class EmpresaController {

    private final CadastrarEmpresaUseCase cadastrar;
    private final AtualizarEmpresaUseCase atualizar;
    private final AlterarStatusEmpresaUseCase alterarStatus;
    private final RemoverEmpresaUseCase remover;
    private final BuscarEmpresaUseCase buscar;
    private final ListarEmpresasUseCase listar;
    private final ObterResumoEmpresasUseCase resumo;

    public EmpresaController(
            CadastrarEmpresaUseCase cadastrar,
            AtualizarEmpresaUseCase atualizar,
            AlterarStatusEmpresaUseCase alterarStatus,
            RemoverEmpresaUseCase remover,
            BuscarEmpresaUseCase buscar,
            ListarEmpresasUseCase listar,
            ObterResumoEmpresasUseCase resumo) {
        this.cadastrar = cadastrar;
        this.atualizar = atualizar;
        this.alterarStatus = alterarStatus;
        this.remover = remover;
        this.buscar = buscar;
        this.listar = listar;
        this.resumo = resumo;
    }

    @GetMapping
    @Operation(summary = "Lista empresas com filtros e paginacao")
    public PaginaResponse<EmpresaResumoResponse> listar(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String uf,
            @RequestParam(required = false) String cnae,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho,
            @RequestParam(defaultValue = "criadoEm") String ordenarPor,
            @RequestParam(defaultValue = "false") boolean ascendente) {

        FiltroEmpresas filtro = new FiltroEmpresas(
                termo,
                status == null || status.isBlank() ? null : StatusEmpresa.de(status),
                uf, cnae, pagina, tamanho, ordenarPor, ascendente);

        return EmpresaRestMapper.paraPagina(listar.executar(filtro));
    }

    @GetMapping("/resumo")
    @Operation(summary = "Metricas agregadas para o cabecalho da tela")
    public ResumoEmpresasResponse resumo() {
        return EmpresaRestMapper.paraResponse(resumo.executar());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma empresa pelo id")
    public EmpresaResponse porId(@PathVariable String id) {
        return EmpresaRestMapper.paraResponse(buscar.porId(id));
    }

    @GetMapping("/cnpj/{cnpj}")
    @Operation(summary = "Busca uma empresa ja cadastrada pelo CNPJ")
    public EmpresaResponse porCnpj(@PathVariable String cnpj) {
        return EmpresaRestMapper.paraResponse(buscar.porCnpj(cnpj));
    }

    @PostMapping
    @Operation(summary = "Cadastra uma nova empresa")
    public ResponseEntity<EmpresaResponse> cadastrar(@Valid @RequestBody CadastrarEmpresaRequest request) {
        Empresa empresa = cadastrar.executar(request.paraCommand());
        return ResponseEntity
                .created(URI.create("/api/v1/empresas/" + empresa.id().valor()))
                .body(EmpresaRestMapper.paraResponse(empresa));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza os dados de uma empresa")
    public EmpresaResponse atualizar(
            @PathVariable String id,
            @Valid @RequestBody AtualizarEmpresaRequest request) {
        return EmpresaRestMapper.paraResponse(atualizar.executar(id, request.paraCommand()));
    }

    @PatchMapping("/{id}/ativar")
    @Operation(summary = "Reativa uma empresa desativada")
    public EmpresaResponse ativar(@PathVariable String id) {
        return EmpresaRestMapper.paraResponse(alterarStatus.ativar(id));
    }

    @PatchMapping("/{id}/desativar")
    @Operation(summary = "Desativacao logica: o registro permanece no banco")
    public EmpresaResponse desativar(@PathVariable String id) {
        return EmpresaRestMapper.paraResponse(alterarStatus.desativar(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove a empresa definitivamente")
    public ResponseEntity<Void> remover(@PathVariable String id) {
        remover.executar(id);
        return ResponseEntity.noContent().build();
    }
}
