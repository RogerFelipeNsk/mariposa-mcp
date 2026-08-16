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
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * Adapter de entrada REST do agregado Empresa, em Jakarta REST.
 *
 * <p>Mesmas rotas, mesmos DTOs e mesmas portas de entrada da versao Spring. A
 * diferenca e sintatica: {@code @GetMapping} vira {@code @GET} + {@code @Path},
 * e {@code @RequestParam} vira {@code @QueryParam} + {@code @DefaultValue}.
 *
 * <p>A injecao tambem muda de forma: o construtor recebe as portas por CDI, sem
 * anotacao nenhuma no parametro.
 */
@Path("/api/v1/empresas")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Empresas", description = "Cadastro de empresas da plataforma")
public class EmpresaResource {

    private final CadastrarEmpresaUseCase cadastrar;
    private final AtualizarEmpresaUseCase atualizar;
    private final AlterarStatusEmpresaUseCase alterarStatus;
    private final RemoverEmpresaUseCase remover;
    private final BuscarEmpresaUseCase buscar;
    private final ListarEmpresasUseCase listar;
    private final ObterResumoEmpresasUseCase resumo;

    public EmpresaResource(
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

    @GET
    @Operation(summary = "Lista empresas com filtros e paginacao")
    public PaginaResponse<EmpresaResumoResponse> listar(
            @QueryParam("termo") String termo,
            @QueryParam("status") String status,
            @QueryParam("uf") String uf,
            @QueryParam("cnae") String cnae,
            @QueryParam("pagina") @DefaultValue("0") int pagina,
            @QueryParam("tamanho") @DefaultValue("20") int tamanho,
            @QueryParam("ordenarPor") @DefaultValue("criadoEm") String ordenarPor,
            @QueryParam("ascendente") @DefaultValue("false") boolean ascendente) {

        FiltroEmpresas filtro = new FiltroEmpresas(
                termo,
                status == null || status.isBlank() ? null : StatusEmpresa.de(status),
                uf, cnae, pagina, tamanho, ordenarPor, ascendente);

        return EmpresaRestMapper.paraPagina(listar.executar(filtro));
    }

    @GET
    @Path("/resumo")
    @Operation(summary = "Metricas agregadas para o cabecalho da tela")
    public ResumoEmpresasResponse resumo() {
        return EmpresaRestMapper.paraResponse(resumo.executar());
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Busca uma empresa pelo id")
    public EmpresaResponse porId(@PathParam("id") String id) {
        return EmpresaRestMapper.paraResponse(buscar.porId(id));
    }

    @GET
    @Path("/cnpj/{cnpj}")
    @Operation(summary = "Busca uma empresa ja cadastrada pelo CNPJ")
    public EmpresaResponse porCnpj(@PathParam("cnpj") String cnpj) {
        return EmpresaRestMapper.paraResponse(buscar.porCnpj(cnpj));
    }

    @POST
    @Operation(summary = "Cadastra uma nova empresa")
    public Response cadastrar(@Valid CadastrarEmpresaRequest request) {
        Empresa empresa = cadastrar.executar(request.paraCommand());
        return Response.created(URI.create("/api/v1/empresas/" + empresa.id().valor()))
                .entity(EmpresaRestMapper.paraResponse(empresa))
                .build();
    }

    @PUT
    @Path("/{id}")
    @Operation(summary = "Atualiza os dados de uma empresa")
    public EmpresaResponse atualizar(@PathParam("id") String id, @Valid AtualizarEmpresaRequest request) {
        return EmpresaRestMapper.paraResponse(atualizar.executar(id, request.paraCommand()));
    }

    @PATCH
    @Path("/{id}/ativar")
    @Operation(summary = "Reativa uma empresa desativada")
    public EmpresaResponse ativar(@PathParam("id") String id) {
        return EmpresaRestMapper.paraResponse(alterarStatus.ativar(id));
    }

    @PATCH
    @Path("/{id}/desativar")
    @Operation(summary = "Desativacao logica: o registro permanece no banco")
    public EmpresaResponse desativar(@PathParam("id") String id) {
        return EmpresaRestMapper.paraResponse(alterarStatus.desativar(id));
    }

    @DELETE
    @Path("/{id}")
    @Operation(summary = "Remove a empresa definitivamente")
    public Response remover(@PathParam("id") String id) {
        remover.executar(id);
        return Response.noContent().build();
    }
}
