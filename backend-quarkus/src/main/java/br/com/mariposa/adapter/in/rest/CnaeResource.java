package br.com.mariposa.adapter.in.rest;

import br.com.mariposa.adapter.in.rest.dto.CnaeResponse;
import br.com.mariposa.adapter.in.rest.mapper.EmpresaRestMapper;
import br.com.mariposa.application.port.in.ConsultarCnaeUseCase;
import br.com.mariposa.application.port.in.SincronizarCnaesUseCase;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Catalogo local de CNAEs. */
@Path("/api/v1/cnaes")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "CNAEs", description = "Catalogo local de atividades economicas")
public class CnaeResource {

    private final ConsultarCnaeUseCase consultar;
    private final SincronizarCnaesUseCase sincronizar;

    public CnaeResource(ConsultarCnaeUseCase consultar, SincronizarCnaesUseCase sincronizar) {
        this.consultar = consultar;
        this.sincronizar = sincronizar;
    }

    @GET
    @Operation(summary = "Busca CNAEs por codigo ou descricao (catalogo local)")
    public List<CnaeResponse> buscar(
            @QueryParam("termo") @DefaultValue("") String termo,
            @QueryParam("limite") @DefaultValue("20") int limite) {
        return consultar.buscar(termo, limite).stream()
                .map(EmpresaRestMapper::paraResponse)
                .toList();
    }

    @GET
    @Path("/total")
    @Operation(summary = "Quantidade de CNAEs no catalogo local")
    public TotalCnaes total() {
        return new TotalCnaes(consultar.total());
    }

    @GET
    @Path("/{codigo}")
    @Operation(summary = "Busca um CNAE pelo codigo")
    public CnaeResponse porCodigo(@PathParam("codigo") String codigo) {
        return EmpresaRestMapper.paraResponse(consultar.porCodigo(codigo));
    }

    @POST
    @Path("/sincronizar")
    @Operation(summary = "Replica o catalogo oficial para o MongoDB")
    public SincronizarCnaesUseCase.Resultado sincronizar(
            @QueryParam("origem") @DefaultValue("arquivo") String origem) {
        return "api".equalsIgnoreCase(origem)
                ? sincronizar.sincronizarDaApiExterna()
                : sincronizar.sincronizarDoArquivoLocal();
    }

    public record TotalCnaes(long total) {
    }
}
