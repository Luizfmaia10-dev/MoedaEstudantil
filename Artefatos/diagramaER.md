# Diagrama entidade-relacionamento

O modelo ER vigente está na seção **6. Modelo entidade-relacionamento relevante** de [lab05-modelos-atualizados.md](lab05-modelos-atualizados.md).

O diagrama foi centralizado para impedir divergência entre os campos persistidos de Strategy, State e Factory Method. Ele representa a herança `SINGLE_TABLE` de `TransacaoGeral`, incluindo `status_resgate`, snapshot do benefício e snapshot do documento.
