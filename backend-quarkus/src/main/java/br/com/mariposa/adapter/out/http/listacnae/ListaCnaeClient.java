package br.com.mariposa.adapter.out.http.listacnae;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/** Cliente da API Lista CNAE, usado apenas na sincronizacao do catalogo. */
@Path("/v1")
@RegisterRestClient(configKey = "lista-cnae")
@Produces(MediaType.APPLICATION_JSON)
public interface ListaCnaeClient {

    @GET
    @Path("/todosCnaes")
    ListaCnaeResponse todosCnaes(@HeaderParam("Authorization") String bearer);
}
