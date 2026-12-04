package moedaEstudantil.dto;

import moedaEstudantil.resgate.StatusResgate;

import java.util.Date;

public record EstadoResgateDTO(
        Long resgateId,
        StatusResgate status,
        String codigoCupom,
        Date validade
) {}
