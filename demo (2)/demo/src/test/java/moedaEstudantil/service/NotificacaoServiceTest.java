package moedaEstudantil.service;

import moedaEstudantil.beneficio.ResultadoBeneficio;
import moedaEstudantil.beneficio.TipoPoliticaBeneficio;
import moedaEstudantil.email.NotificacaoTemplates;
import moedaEstudantil.model.*;
import moedaEstudantil.repository.EmailPendenteRepository;
import moedaEstudantil.service.documento.VoucherProduto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificacaoServiceTest {
    private EmailPendenteRepository repository;
    private NotificacaoService service;
    private Aluno aluno;
    private Professor professor;

    @BeforeEach
    void setUp() {
        repository = mock(EmailPendenteRepository.class);
        service = new NotificacaoService(repository, new NotificacaoTemplates());
        aluno = new Aluno();
        aluno.setNome("Aluno Teste");
        aluno.setEmail("aluno@teste.com");
        professor = new Professor();
        professor.setNome("Professor Teste");
        professor.setEmail("professor@teste.com");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private List<EmailPendente> mensagens() {
        ArgumentCaptor<List<EmailPendente>> captor = ArgumentCaptor.forClass((Class) List.class);
        verify(repository).saveAll(captor.capture());
        return captor.getValue();
    }

    @Test
    void agendaConfirmacaoParaProfessorEAlunoComQuantidadeEMotivo() {
        service.notificarRecebimento(aluno, professor, 25, "Participacao em aula");
        var mensagens = mensagens();
        assertEquals(List.of("aluno@teste.com", "professor@teste.com"),
                mensagens.stream().map(e -> e.mensagem().destinatario()).toList());
        assertTrue(mensagens.stream().allMatch(e -> e.mensagem().texto().contains("25")
                && e.mensagem().texto().contains("Participacao em aula")));
        assertTrue(mensagens.get(0).mensagem().texto().contains(professor.getNome()));
        assertTrue(mensagens.get(1).mensagem().texto().contains(aluno.getNome()));
        assertTrue(mensagens.stream().allMatch(e -> e.getStatus() == EmailPendente.Status.PENDENTE));
    }

    @Test
    void agendaMesmoCodigoAoAlunoEEmpresaNoResgate() {
        EmpresaParceira empresa = new EmpresaParceira();
        empresa.setNome("Cantina");
        empresa.setEmail("empresa@teste.com");
        Vantagem vantagem = new Vantagem();
        vantagem.setNome("Combo Lanche");
        vantagem.setCustoMoedas(40);
        vantagem.setEmpresa(empresa);
        var agora = new java.util.Date();
        var documento = new VoucherProduto("DOC-ABC12345", 9L, agora,
                new java.util.Date(agora.getTime() + 86_400_000L), "Voucher de produto",
                "Produto: Combo Lanche\nInstrucoes de retirada: apresente o voucher.");
        service.notificarResgate(aluno, vantagem, documento);
        var mensagens = mensagens();
        assertEquals(List.of("aluno@teste.com", "empresa@teste.com"),
                mensagens.stream().map(e -> e.mensagem().destinatario()).toList());
        assertTrue(mensagens.stream().allMatch(e -> e.mensagem().texto().contains("DOC-ABC12345")
                && e.mensagem().texto().contains("Combo Lanche")));
        assertTrue(mensagens.stream().allMatch(e -> e.mensagem().texto().contains("Instrucoes de retirada")));
        assertNotEquals(mensagens.get(0).getId(), mensagens.get(1).getId());
    }

    @Test
    void emailDeResgateUsaCustoEDescricaoDoSnapshotDeBeneficio() {
        EmpresaParceira empresa = new EmpresaParceira();
        empresa.setNome("Cantina");
        empresa.setEmail("empresa@teste.com");
        Vantagem vantagem = new Vantagem();
        vantagem.setNome("Cafe Especial");
        vantagem.setCustoMoedas(50);
        vantagem.setEmpresa(empresa);
        var resultado = new ResultadoBeneficio(50, 40, 10, TipoPoliticaBeneficio.PERCENTUAL,
                "Desconto percentual de 20% (-10 moedas)");
        var agora = new java.util.Date();
        var documento = new VoucherProduto("DOC-DESC2026", 10L, agora,
                new java.util.Date(agora.getTime() + 86_400_000L), "Voucher de produto",
                "Produto: Cafe Especial\nInstrucoes de retirada: apresente o voucher.");

        service.notificarResgate(aluno, vantagem, documento, resultado);
        var mensagens = mensagens();

        assertTrue(mensagens.stream().allMatch(e -> e.mensagem().texto().contains("40 moedas")
                && e.mensagem().texto().contains("Desconto percentual de 20%")));
    }
}
