package br.com.mariposa.adapter.in.rest;

import br.com.mariposa.adapter.in.rest.dto.CnaeResponse;
import br.com.mariposa.adapter.in.rest.mapper.EmpresaRestMapper;
import br.com.mariposa.application.port.in.ConsultarCnaeUseCase;
import br.com.mariposa.application.port.in.SincronizarCnaesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Catalogo local de CNAEs. O autocomplete do formulario consome
 * {@code GET /api/v1/cnaes?termo=...}, sempre lendo do nosso MongoDB.
 */
@RestController
@RequestMapping("/api/v1/cnaes")
@Tag(name = "CNAEs", description = "Catalogo local de atividades economicas")
public class CnaeController {

    private final ConsultarCnaeUseCase consultar;
    private final SincronizarCnaesUseCase sincronizar;

    public CnaeController(ConsultarCnaeUseCase consultar, SincronizarCnaesUseCase sincronizar) {
        this.consultar = consultar;
        this.sincronizar = sincronizar;
    }

    @GetMapping
    @Operation(summary = "Busca CNAEs por codigo ou descricao (catalogo local)")
    public List<CnaeResponse> buscar(
            @RequestParam(required = false, defaultValue = "") String termo,
            @RequestParam(defaultValue = "20") int limite) {
        return consultar.buscar(termo, limite).stream()
                .map(EmpresaRestMapper::paraResponse)
                .toList();
    }

    @GetMapping("/total")
    @Operation(summary = "Quantidade de CNAEs no catalogo local")
    public TotalCnaes total() {
        return new TotalCnaes(consultar.total());
    }

    @GetMapping("/{codigo}")
    @Operation(summary = "Busca um CNAE pelo codigo")
    public CnaeResponse porCodigo(@PathVariable String codigo) {
        return EmpresaRestMapper.paraResponse(consultar.porCodigo(codigo));
    }

    @PostMapping("/sincronizar")
    @Operation(summary = "Replica o catalogo oficial para o MongoDB",
            description = "origem=api usa a Lista CNAE (consome creditos); origem=arquivo usa o snapshot local")
    public SincronizarCnaesUseCase.Resultado sincronizar(
            @RequestParam(defaultValue = "arquivo") String origem) {
        return "api".equalsIgnoreCase(origem)
                ? sincronizar.sincronizarDaApiExterna()
                : sincronizar.sincronizarDoArquivoLocal();
    }

    /** Envelope simples para o contador. */
    public record TotalCnaes(long total) {
    }
}
