package moedaEstudantil.service;

import moedaEstudantil.beneficio.ResultadoBeneficio;
import moedaEstudantil.email.EmailMensagem;
import moedaEstudantil.email.NotificacaoTemplates;
import moedaEstudantil.model.Aluno;
import moedaEstudantil.model.EmailPendente;
import moedaEstudantil.model.Professor;
import moedaEstudantil.model.Vantagem;
import moedaEstudantil.repository.EmailPendenteRepository;
import moedaEstudantil.service.documento.DocumentoResgate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class NotificacaoService {
    private final EmailPendenteRepository repository;
    private final NotificacaoTemplates templates;

    public NotificacaoService(EmailPendenteRepository repository, NotificacaoTemplates templates) {
        this.repository = repository;
        this.templates = templates;
    }

    @Transactional
    public void notificarRecebimento(Aluno aluno, Professor professor, int quantidade, String motivo) {
        agendar(templates.distribuicao(aluno, professor, quantidade, motivo));
    }

    @Transactional
    public void notificarResgate(Aluno aluno, Vantagem vantagem, DocumentoResgate documento) {
        agendar(templates.resgate(aluno, vantagem, documento));
    }

    @Transactional
    public void notificarResgate(Aluno aluno, Vantagem vantagem, DocumentoResgate documento,
                                 ResultadoBeneficio beneficio) {
        agendar(templates.resgate(aluno, vantagem, documento, beneficio));
    }

    @Transactional
    public void notificarResgate(Aluno aluno, Vantagem vantagem, String codigo, ResultadoBeneficio beneficio) {
        agendar(templates.resgate(aluno, vantagem, codigo, beneficio));
    }

    private void agendar(List<EmailMensagem> mensagens) {
        repository.saveAll(mensagens.stream().map(EmailPendente::new).toList());
    }
}
