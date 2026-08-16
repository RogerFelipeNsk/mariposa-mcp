package br.com.mariposa.adapter.out.http.opencnpj;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/**
 * Cliente da Open CNPJ, declarado como interface.
 *
 * <p>Diferenca de estilo em relacao ao Spring: la o {@code RestClient} e montado
 * imperativamente numa classe de configuracao; aqui o contrato e a propria
 * interface, e a implementacao e gerada em tempo de build. URL e timeouts ficam
 * em {@code application.yaml}, sob a chave {@code quarkus.rest-client.open-cnpj}.
 */
@Path("/")
@RegisterRestClient(configKey = "open-cnpj")
@Produces(MediaType.APPLICATION_JSON)
public interface OpenCnpjClient {

    @GET
    @Path("/{cnpj}")
    OpenCnpjResponse consultar(@PathParam("cnpj") String cnpj);
}
