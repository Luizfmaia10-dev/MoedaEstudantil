package moedaEstudantil.resgate;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class MaquinaEstadoResgate {

    private final Map<StatusResgate, EstadoResgate> estados;

    public MaquinaEstadoResgate() {
        this(List.of(
                new EstadoSolicitado(),
                new EstadoAguardandoUtilizacao(),
                new EstadoTerminal(StatusResgate.CONFIRMADO),
                new EstadoTerminal(StatusResgate.CANCELADO),
                new EstadoTerminal(StatusResgate.EXPIRADO)));
    }

    MaquinaEstadoResgate(List<EstadoResgate> estados) {
        this.estados = estados.stream().collect(Collectors.toUnmodifiableMap(
                EstadoResgate::status, Function.identity()));
    }

    public StatusResgate transicionar(StatusResgate atual, EventoResgate evento) {
        EstadoResgate estado = estados.get(atual);
        if (estado == null) throw conflito(atual, evento);
        return estado.transicionar(evento);
    }

    private static ResponseStatusException conflito(StatusResgate atual, EventoResgate evento) {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "O resgate em " + atual + " nao permite " + evento + ".");
    }

    private static final class EstadoSolicitado implements EstadoResgate {
        @Override
        public StatusResgate status() {
            return StatusResgate.SOLICITADO;
        }

        @Override
        public StatusResgate transicionar(EventoResgate evento) {
            if (evento == EventoResgate.DOCUMENTO_EMITIDO) return StatusResgate.AGUARDANDO_UTILIZACAO;
            throw conflito(status(), evento);
        }
    }

    private static final class EstadoAguardandoUtilizacao implements EstadoResgate {
        @Override
        public StatusResgate status() {
            return StatusResgate.AGUARDANDO_UTILIZACAO;
        }

        @Override
        public StatusResgate transicionar(EventoResgate evento) {
            return switch (evento) {
                case CONFIRMAR -> StatusResgate.CONFIRMADO;
                case CANCELAR -> StatusResgate.CANCELADO;
                case EXPIRAR -> StatusResgate.EXPIRADO;
                default -> throw conflito(status(), evento);
            };
        }
    }

    private record EstadoTerminal(StatusResgate status) implements EstadoResgate {
        @Override
        public StatusResgate transicionar(EventoResgate evento) {
            throw conflito(status, evento);
        }
    }
}
