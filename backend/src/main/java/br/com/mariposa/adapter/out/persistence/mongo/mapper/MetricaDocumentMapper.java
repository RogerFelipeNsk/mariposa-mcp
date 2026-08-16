package br.com.mariposa.adapter.out.persistence.mongo.mapper;

import br.com.mariposa.adapter.out.persistence.mongo.document.MetricaChamadaDocument;
import br.com.mariposa.adapter.out.persistence.mongo.document.MetricaInicializacaoDocument;
import br.com.mariposa.domain.model.metrica.CanalOrigem;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;

/** Traduz os eventos de metrica entre dominio e MongoDB. */
public final class MetricaDocumentMapper {

    private MetricaDocumentMapper() {
    }

    public static MetricaChamadaDocument paraDocumento(EventoChamada e) {
        return new MetricaChamadaDocument(
                e.id(), e.instante(), e.canal().name(), e.operacao(), e.metodo(),
                e.status(), e.duracaoMs(), e.sucesso(), e.codigoErro(), e.instancia());
    }

    public static EventoChamada paraDominio(MetricaChamadaDocument d) {
        return new EventoChamada(
                d.id(), d.instante(), CanalOrigem.de(d.canal()), d.operacao(), d.metodo(),
                d.status(), d.duracaoMs(), d.sucesso(), d.codigoErro(), d.instancia());
    }

    public static MetricaInicializacaoDocument paraDocumento(EventoInicializacao e) {
        return new MetricaInicializacaoDocument(
                e.id(), e.instante(), e.aplicacao(), e.versao(), e.ambiente(), e.instancia(),
                e.regiao(), e.tempoStartupMs(), e.tempoJvmMs(), e.versaoJava(),
                e.sistemaOperacional(), e.processadores(), e.memoriaMaximaMb(),
                e.ferramentasMcp(), e.cnaesNoCatalogo());
    }

    public static EventoInicializacao paraDominio(MetricaInicializacaoDocument d) {
        return new EventoInicializacao(
                d.id(), d.instante(), d.aplicacao(), d.versao(), d.ambiente(), d.instancia(),
                d.regiao(), d.tempoStartupMs(), d.tempoJvmMs(), d.versaoJava(),
                d.sistemaOperacional(), d.processadores(), d.memoriaMaximaMb(),
                d.ferramentasMcp(), d.cnaesNoCatalogo());
    }
}
