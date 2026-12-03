package moedaEstudantil.email;

import moedaEstudantil.beneficio.ResultadoBeneficio;
import moedaEstudantil.model.Aluno;
import moedaEstudantil.model.Professor;
import moedaEstudantil.model.Vantagem;
import moedaEstudantil.service.documento.DocumentoResgate;
import org.springframework.stereotype.Component;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class NotificacaoTemplates {
    public List<EmailMensagem> distribuicao(Aluno aluno, Professor professor, int quantidade, String motivo) {
        return List.of(
                new EmailMensagem(aluno.getEmail(), "Você recebeu moedas estudantis",
                        "Olá, " + aluno.getNome() + "!\n\nVocê recebeu " + quantidade
                                + " moedas do professor " + professor.getNome() + ".\nMotivo: " + motivo),
                new EmailMensagem(professor.getEmail(), "Confirmação do envio de moedas estudantis",
                        "Olá, professor(a) " + professor.getNome() + "!\n\nSeu envio de " + quantidade
                                + " moedas para " + aluno.getNome() + " foi confirmado.\nMotivo: " + motivo));
    }

    public List<EmailMensagem> resgate(Aluno aluno, Vantagem vantagem, String codigo) {
        return resgate(aluno, vantagem, codigo, null);
    }

    public List<EmailMensagem> resgate(Aluno aluno, Vantagem vantagem, String codigo, ResultadoBeneficio beneficio) {
        var empresa = vantagem.getEmpresa();
        String linhaCusto = formatarCusto(vantagem, beneficio);
        return List.of(
                new EmailMensagem(aluno.getEmail(), "Cupom da vantagem resgatada",
                        "Olá, " + aluno.getNome() + "!\n\nSeu resgate de " + vantagem.getNome()
                                + " foi confirmado na empresa " + empresa.getNome()
                                + ".\n" + linhaCusto
                                + "\nCódigo para a troca presencial: " + codigo
                                + "\nApresente este cupom à empresa para conferência."),
                new EmailMensagem(empresa.getEmail(), "Novo resgate de vantagem",
                        "Olá, " + empresa.getNome() + "!\n\nA vantagem " + vantagem.getNome()
                                + " foi resgatada por " + aluno.getNome()
                                + ".\n" + linhaCusto
                                + "\nCódigo para conferência: " + codigo
                                + "\nConfira este código com o cupom apresentado pelo aluno na troca presencial."));
    }

    public List<EmailMensagem> resgate(Aluno aluno, Vantagem vantagem, DocumentoResgate documento) {
        return resgate(aluno, vantagem, documento, null);
    }

    public List<EmailMensagem> resgate(Aluno aluno, Vantagem vantagem, DocumentoResgate documento,
                                       ResultadoBeneficio beneficio) {
        var empresa = vantagem.getEmpresa();
        String linhaCusto = formatarCusto(vantagem, beneficio);
        String validade = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault())
                .format(documento.validade().toInstant());
        return List.of(
                new EmailMensagem(aluno.getEmail(), documento.titulo(),
                        "Olá, " + aluno.getNome() + "!\n\nSeu resgate de " + vantagem.getNome()
                                + " foi confirmado na empresa " + empresa.getNome()
                                + ".\n" + linhaCusto + "\nCódigo: " + documento.codigo()
                                + "\nValidade: " + validade + "\n\n" + documento.conteudo()),
                new EmailMensagem(empresa.getEmail(), "Novo resgate de vantagem - " + documento.titulo(),
                        "Olá, " + empresa.getNome() + "!\n\nA vantagem " + vantagem.getNome()
                                + " foi resgatada por " + aluno.getNome()
                                + ".\n" + linhaCusto + "\nCódigo: " + documento.codigo()
                                + "\nValidade: " + validade + "\n\n" + documento.conteudo()));
    }

    private String formatarCusto(Vantagem vantagem, ResultadoBeneficio beneficio) {
        if (beneficio == null) {
            return "Custo: " + vantagem.getCustoMoedas() + " moedas.";
        }
        if (beneficio.desconto() > 0) {
            return "Custo: " + beneficio.custoFinal() + " moedas (original: "
                    + beneficio.custoOriginal() + " moedas | " + beneficio.descricaoAplicada() + ").";
        }
        return "Custo: " + beneficio.custoFinal() + " moedas.";
    }
}
