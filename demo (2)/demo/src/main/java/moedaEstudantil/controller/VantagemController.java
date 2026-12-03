package moedaEstudantil.controller;

import moedaEstudantil.beneficio.ParametrosPoliticaBeneficio;
import moedaEstudantil.beneficio.TipoPoliticaBeneficio;
import moedaEstudantil.dto.VantagemDTO;
import moedaEstudantil.model.CategoriaVantagem;
import moedaEstudantil.service.VantagemService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/empresas/{empresaId}/vantagens")
@CrossOrigin(origins = "*")
public class VantagemController {

    private final VantagemService vantagemService;

    public VantagemController(VantagemService vantagemService) {
        this.vantagemService = vantagemService;
    }

    @GetMapping
    public List<VantagemDTO> listar(@PathVariable Long empresaId) {
        return vantagemService.listar(empresaId);
    }

    @GetMapping("/{id}")
    public VantagemDTO buscar(@PathVariable Long empresaId, @PathVariable Long id) {
        return vantagemService.buscar(empresaId, id);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VantagemDTO> criar(@PathVariable Long empresaId,
                                             @RequestParam(name = "nome") String nome,
                                             @RequestParam(name = "descricao") String descricao,
                                             @RequestParam(name = "custoMoedas") Integer custoMoedas,
                                             @RequestParam(name = "categoria") CategoriaVantagem categoria,
                                             @RequestParam(name = "foto", required = false) MultipartFile foto,
                                             @RequestParam(name = "tipoPolitica", required = false) TipoPoliticaBeneficio tipoPolitica,
                                             @RequestParam(name = "valorDesconto", required = false) Integer valorDesconto,
                                             @RequestParam(name = "percentualPorResgate", required = false) Integer percentualPorResgate,
                                             @RequestParam(name = "percentualMaximo", required = false) Integer percentualMaximo,
                                             @RequestParam(name = "pontuacaoMinima", required = false) Integer pontuacaoMinima) {
        ParametrosPoliticaBeneficio params = new ParametrosPoliticaBeneficio(
                valorDesconto, percentualPorResgate, percentualMaximo, pontuacaoMinima);
        VantagemDTO criada = vantagemService.criar(empresaId, nome, descricao, custoMoedas, categoria,
                foto, tipoPolitica, params);
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public VantagemDTO atualizar(@PathVariable Long empresaId,
                                 @PathVariable Long id,
                                 @RequestParam(name = "nome") String nome,
                                 @RequestParam(name = "descricao") String descricao,
                                 @RequestParam(name = "custoMoedas") Integer custoMoedas,
                                 @RequestParam(name = "categoria") CategoriaVantagem categoria,
                                 @RequestParam(name = "foto", required = false) MultipartFile foto,
                                 @RequestParam(name = "tipoPolitica", required = false) TipoPoliticaBeneficio tipoPolitica,
                                 @RequestParam(name = "valorDesconto", required = false) Integer valorDesconto,
                                 @RequestParam(name = "percentualPorResgate", required = false) Integer percentualPorResgate,
                                 @RequestParam(name = "percentualMaximo", required = false) Integer percentualMaximo,
                                 @RequestParam(name = "pontuacaoMinima", required = false) Integer pontuacaoMinima) {
        ParametrosPoliticaBeneficio params = new ParametrosPoliticaBeneficio(
                valorDesconto, percentualPorResgate, percentualMaximo, pontuacaoMinima);
        return vantagemService.atualizar(empresaId, id, nome, descricao, custoMoedas, categoria,
                foto, tipoPolitica, params);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long empresaId, @PathVariable Long id) {
        vantagemService.remover(empresaId, id);
        return ResponseEntity.noContent().build();
    }
}
