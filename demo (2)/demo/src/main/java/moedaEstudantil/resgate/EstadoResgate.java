package moedaEstudantil.resgate;

public interface EstadoResgate {
    StatusResgate status();

    StatusResgate transicionar(EventoResgate evento);
}
