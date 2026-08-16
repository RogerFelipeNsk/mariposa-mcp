package br.com.mariposa.adapter.in.rest;

import br.com.mariposa.adapter.in.rest.dto.RascunhoCadastroResponse;
import br.com.mariposa.adapter.in.rest.mapper.EmpresaRestMapper;
import br.com.mariposa.application.port.in.ConsultarCnpjUseCase;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Pre-preenchimento do cadastro a partir da Receita Federal. */
@Path("/api/v1/consulta-cnpj")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Consulta CNPJ", description = "Pre-preenchimento do cadastro a partir da Receita Federal")
public class ConsultaCnpjResource {

    private final ConsultarCnpjUseCase consultar;

    public ConsultaCnpjResource(ConsultarCnpjUseCase consultar) {
        this.consultar = consultar;
    }

    @GET
    @Path("/{cnpj}")
    @Operation(summary = "Consulta o CNPJ e devolve um rascunho de cadastro")
    public RascunhoCadastroResponse consultar(@PathParam("cnpj") String cnpj) {
        return EmpresaRestMapper.paraResponse(consultar.rascunhar(cnpj));
    }
}
