package moedaEstudantil.resgate;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MaquinaEstadoResgateTest {

    private final MaquinaEstadoResgate maquina = new MaquinaEstadoResgate();

    @Test
    void avancaDaSolicitacaoParaAguardarUtilizacaoAposEmitirDocumento() {
        assertEquals(StatusResgate.AGUARDANDO_UTILIZACAO,
                maquina.transicionar(StatusResgate.SOLICITADO, EventoResgate.DOCUMENTO_EMITIDO));
    }

    @Test
    void permiteConfirmarCancelarOuExpirarEnquantoAguardaUtilizacao() {
        assertEquals(StatusResgate.CONFIRMADO,
                maquina.transicionar(StatusResgate.AGUARDANDO_UTILIZACAO, EventoResgate.CONFIRMAR));
        assertEquals(StatusResgate.CANCELADO,
                maquina.transicionar(StatusResgate.AGUARDANDO_UTILIZACAO, EventoResgate.CANCELAR));
        assertEquals(StatusResgate.EXPIRADO,
                maquina.transicionar(StatusResgate.AGUARDANDO_UTILIZACAO, EventoResgate.EXPIRAR));
    }

    @Test
    void rejeitaTransicaoDeEstadoTerminal() {
        ResponseStatusException erro = assertThrows(ResponseStatusException.class,
                () -> maquina.transicionar(StatusResgate.CONFIRMADO, EventoResgate.CANCELAR));

        assertEquals(409, erro.getStatusCode().value());
    }
}
