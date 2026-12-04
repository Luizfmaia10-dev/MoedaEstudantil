package moedaEstudantil.controller;

import moedaEstudantil.dto.EstadoResgateDTO;
import moedaEstudantil.service.ResgateVantagemService;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class EstadoResgateController {

    private final ResgateVantagemService service;

    public EstadoResgateController(ResgateVantagemService service) {
        this.service = service;
    }

    @GetMapping("/resgates/{resgateId}")
    public EstadoResgateDTO consultar(@PathVariable Long resgateId) {
        return service.consultar(resgateId);
    }

    @PostMapping("/empresas/{empresaId}/resgates/{resgateId}/confirmar")
    public EstadoResgateDTO confirmar(@PathVariable Long empresaId, @PathVariable Long resgateId) {
        return service.confirmar(empresaId, resgateId);
    }
}
