package moedaEstudantil.service;

import moedaEstudantil.beneficio.CalculadoraBeneficio;
import moedaEstudantil.beneficio.ParametrosPoliticaBeneficio;
import moedaEstudantil.beneficio.TipoPoliticaBeneficio;
import moedaEstudantil.dto.VantagemDTO;
import moedaEstudantil.model.CategoriaVantagem;
import moedaEstudantil.model.EmpresaParceira;
import moedaEstudantil.model.Vantagem;
import moedaEstudantil.repository.EmpresaParceiraRepository;
import moedaEstudantil.repository.VantagemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class VantagemService {

    private final VantagemRepository vantagemRepository;
    private final EmpresaParceiraRepository empresaRepository;
    private final ArquivoStorageService storage;
    private final CalculadoraBeneficio calculadoraBeneficio;

    public VantagemService(VantagemRepository vantagemRepository,
                           EmpresaParceiraRepository empresaRepository,
                           ArquivoStorageService storage) {
        this(vantagemRepository, empresaRepository, storage, CalculadoraBeneficio.padrao());
    }

    @Autowired
    public VantagemService(VantagemRepository vantagemRepository,
                           EmpresaParceiraRepository empresaRepository,
                           ArquivoStorageService storage,
                           CalculadoraBeneficio calculadoraBeneficio) {
        this.vantagemRepository = vantagemRepository;
        this.empresaRepository = empresaRepository;
        this.storage = storage;
        this.calculadoraBeneficio = calculadoraBeneficio;
    }

    @Transactional(readOnly = true)
    public List<VantagemDTO> listar(Long empresaId) {
        buscarEmpresa(empresaId);
        return vantagemRepository.findAtivasByEmpresaId(empresaId).stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public VantagemDTO buscar(Long empresaId, Long id) {
        return toDTO(buscarDaEmpresa(empresaId, id));
    }

    @Transactional
    public VantagemDTO criar(Long empresaId, String nome, String descricao, Integer custo, MultipartFile foto) {
        return criar(empresaId, nome, descricao, custo, CategoriaVantagem.PRODUTO, foto,
                TipoPoliticaBeneficio.FIXO, new ParametrosPoliticaBeneficio());
    }

    @Transactional
    public VantagemDTO criar(Long empresaId, String nome, String descricao, Integer custo,
                             CategoriaVantagem categoria, MultipartFile foto) {
        return criar(empresaId, nome, descricao, custo, categoria, foto,
                TipoPoliticaBeneficio.FIXO, new ParametrosPoliticaBeneficio());
    }

    @Transactional
    public VantagemDTO criar(Long empresaId, String nome, String descricao, Integer custo, MultipartFile foto,
                             TipoPoliticaBeneficio tipoPolitica, ParametrosPoliticaBeneficio parametros) {
        return criar(empresaId, nome, descricao, custo, CategoriaVantagem.PRODUTO, foto,
                tipoPolitica, parametros);
    }

    @Transactional
    public VantagemDTO criar(Long empresaId, String nome, String descricao, Integer custo,
                             CategoriaVantagem categoria, MultipartFile foto,
                             TipoPoliticaBeneficio tipoPolitica, ParametrosPoliticaBeneficio parametros) {
        EmpresaParceira empresa = buscarEmpresa(empresaId);
        validar(nome, descricao, custo, categoria);
        if (foto == null || foto.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A foto do produto e obrigatoria.");
        }
        TipoPoliticaBeneficio tipo = tipoPolitica == null ? TipoPoliticaBeneficio.FIXO : tipoPolitica;
        ParametrosPoliticaBeneficio params = parametros == null ? new ParametrosPoliticaBeneficio() : parametros;
        calculadoraBeneficio.validar(tipo, params, custo);

        Vantagem v = new Vantagem();
        v.setEmpresa(empresa);
        v.setNome(nome.trim());
        v.setDescricao(descricao.trim());
        v.setCustoMoedas(custo);
        v.setCategoria(categoria);
        v.setAtiva(true);
        v.setTipoPolitica(tipo);
        v.setParametrosPolitica(params);
        v.setFotoUrl(storage.salvarImagem(foto));
        return toDTO(vantagemRepository.save(v));
    }

    @Transactional
    public VantagemDTO atualizar(Long empresaId, Long id, String nome, String descricao, Integer custo, MultipartFile foto) {
        Vantagem existente = buscarDaEmpresa(empresaId, id);
        return atualizar(empresaId, id, nome, descricao, custo, existente.getCategoria(), foto,
                existente.getTipoPolitica(), existente.getParametrosPolitica());
    }

    @Transactional
    public VantagemDTO atualizar(Long empresaId, Long id, String nome, String descricao, Integer custo,
                                 CategoriaVantagem categoria, MultipartFile foto) {
        Vantagem existente = buscarDaEmpresa(empresaId, id);
        return atualizar(empresaId, id, nome, descricao, custo, categoria, foto,
                existente.getTipoPolitica(), existente.getParametrosPolitica());
    }

    @Transactional
    public VantagemDTO atualizar(Long empresaId, Long id, String nome, String descricao, Integer custo, MultipartFile foto,
                                 TipoPoliticaBeneficio tipoPolitica, ParametrosPoliticaBeneficio parametros) {
        Vantagem v = buscarDaEmpresa(empresaId, id);
        return atualizar(empresaId, id, nome, descricao, custo, v.getCategoria(), foto,
                tipoPolitica, parametros);
    }

    @Transactional
    public VantagemDTO atualizar(Long empresaId, Long id, String nome, String descricao, Integer custo,
                                 CategoriaVantagem categoria, MultipartFile foto,
                                 TipoPoliticaBeneficio tipoPolitica, ParametrosPoliticaBeneficio parametros) {
        Vantagem v = buscarDaEmpresa(empresaId, id);
        validar(nome, descricao, custo, categoria);
        TipoPoliticaBeneficio tipo = tipoPolitica == null ? v.getTipoPolitica() : tipoPolitica;
        ParametrosPoliticaBeneficio params = parametros == null ? new ParametrosPoliticaBeneficio() : parametros;
        calculadoraBeneficio.validar(tipo, params, custo);

        v.setNome(nome.trim());
        v.setDescricao(descricao.trim());
        v.setCustoMoedas(custo);
        v.setCategoria(categoria);
        v.setTipoPolitica(tipo);
        v.setParametrosPolitica(params);
        if (foto != null && !foto.isEmpty()) {
            String antiga = v.getFotoUrl();
            v.setFotoUrl(storage.salvarImagem(foto));
            storage.remover(antiga);
        }
        return toDTO(vantagemRepository.save(v));
    }

    /** Exclusao logica: a vantagem some da listagem, mas resgates antigos continuam validos. */
    @Transactional
    public void remover(Long empresaId, Long id) {
        Vantagem v = buscarDaEmpresa(empresaId, id);
        v.setAtiva(false);
        vantagemRepository.save(v);
    }

    private EmpresaParceira buscarEmpresa(Long empresaId) {
        return empresaRepository.findById(empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empresa nao encontrada."));
    }

    /** Garante que a vantagem existe, esta ativa e pertence a empresa informada. */
    private Vantagem buscarDaEmpresa(Long empresaId, Long id) {
        return vantagemRepository.findById(id)
                .filter(x -> x.getAtiva() && x.getEmpresa() != null && x.getEmpresa().getId().equals(empresaId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vantagem nao encontrada."));
    }

    private void validar(String nome, String descricao, Integer custo, CategoriaVantagem categoria) {
        if (nome == null || nome.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O nome da vantagem e obrigatorio.");
        }
        if (descricao == null || descricao.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A descricao da vantagem e obrigatoria.");
        }
        if (custo == null || custo <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O custo em moedas deve ser maior que zero.");
        }
        if (categoria == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A categoria da vantagem e obrigatoria.");
        }
    }

    private VantagemDTO toDTO(Vantagem v) {
        VantagemDTO dto = new VantagemDTO();
        dto.setId(v.getId());
        dto.setNome(v.getNome());
        dto.setDescricao(v.getDescricao());
        dto.setFotoUrl(v.getFotoUrl());
        dto.setCustoMoedas(v.getCustoMoedas());
        dto.setAtiva(v.getAtiva());
        dto.setCategoria(v.getCategoria());
        dto.setTipoPolitica(v.getTipoPolitica().name());
        ParametrosPoliticaBeneficio params = v.getParametrosPolitica();
        dto.setValorDesconto(params.getValorDesconto());
        dto.setPercentualPorResgate(params.getPercentualPorResgate());
        dto.setPercentualMaximo(params.getPercentualMaximo());
        dto.setPontuacaoMinima(params.getPontuacaoMinima());
        if (v.getEmpresa() != null) {
            dto.setEmpresaId(v.getEmpresa().getId());
            dto.setEmpresaNome(v.getEmpresa().getNome());
        }
        return dto;
    }
}
