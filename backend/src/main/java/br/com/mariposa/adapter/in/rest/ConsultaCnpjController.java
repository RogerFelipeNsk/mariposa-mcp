package br.com.mariposa.adapter.in.rest;

import br.com.mariposa.adapter.in.rest.dto.RascunhoCadastroResponse;
import br.com.mariposa.adapter.in.rest.mapper.EmpresaRestMapper;
import br.com.mariposa.application.port.in.ConsultarCnpjUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Alimenta o botao "buscar CNPJ" do frontend: consulta a Receita e devolve o
 * formulario pre-preenchido, com a lista do que ainda falta preencher.
 */
@RestController
@RequestMapping("/api/v1/consulta-cnpj")
@Tag(name = "Consulta CNPJ", description = "Pre-preenchimento do cadastro a partir da Receita Federal")
public class ConsultaCnpjController {

    private final ConsultarCnpjUseCase consultar;

    public ConsultaCnpjController(ConsultarCnpjUseCase consultar) {
        this.consultar = consultar;
    }

    @GetMapping("/{cnpj}")
    @Operation(summary = "Consulta o CNPJ e devolve um rascunho de cadastro")
    public RascunhoCadastroResponse consultar(@PathVariable String cnpj) {
        return EmpresaRestMapper.paraResponse(consultar.rascunhar(cnpj));
    }
}
