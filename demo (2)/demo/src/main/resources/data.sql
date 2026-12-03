-- 1. Carga de Instituicoes
INSERT IGNORE INTO instituicao (id, nome) VALUES (1, 'PUC Minas');
INSERT IGNORE INTO instituicao (id, nome) VALUES (2, 'Universidade Federal de Minas Gerais (UFMG)');

-- 2. Carga de Usuarios (Base para os Professores)
-- Nota: Em um ambiente real, as senhas estariam criptografadas (BCrypt).
INSERT IGNORE INTO usuario (id, email, senha, tipo_usuario)
VALUES (1, 'luiznxmaia@gmail.com', 'senha123', 'PROFESSOR');

INSERT IGNORE INTO usuario (id, email, senha, tipo_usuario)
VALUES (2, 'helena.souza@pucminas.br', 'senha123', 'PROFESSOR');

INSERT IGNORE INTO usuario (id, email, senha, tipo_usuario)
VALUES (3, 'carlos.teatro@ufmg.br', 'senha123', 'PROFESSOR');

-- 3. Carga de Professores (Especializacao do Usuario)
INSERT IGNORE INTO professor (usuario_id, nome, cpf, departamento, criterios_transferencia, instituicao_id)
VALUES (1, 'Glender Bras', '111.111.111-11', 'Engenharia de Software', 'Aprovacao para alunos com nota acima de 80 e boa participacao.', 1);

INSERT IGNORE INTO professor (usuario_id, nome, cpf, departamento, criterios_transferencia, instituicao_id)
VALUES (2, 'Helena Souza', '222.222.222-22', 'Engenharia de Software', 'Aprovo se o aluno entregar todos os laboratorios no prazo.', 1);

INSERT IGNORE INTO professor (usuario_id, nome, cpf, departamento, criterios_transferencia, instituicao_id)
VALUES (3, 'Carlos Silva', '333.333.333-33', 'Escola de Belas Artes - Teatro', 'Aprovo se o aluno ajudar na organizacao tecnica ou ensaios.', 2);

-- 4. Carga Inicial de Contas para os Professores
-- A Regra de Negocio exige que os professores recebam 1000 moedas no semestre.
INSERT IGNORE INTO conta (id, saldo_corrente, usuario_id) VALUES (1, 1000, 1);
INSERT IGNORE INTO conta (id, saldo_corrente, usuario_id) VALUES (2, 1000, 2);
INSERT IGNORE INTO conta (id, saldo_corrente, usuario_id) VALUES (3, 1000, 3);

-- A carga inicial representa o segundo semestre de 2026 e não deve ser reaplicada.
INSERT IGNORE INTO credito_semestral_professor
    (id, professor_id, ano, semestre, quantidade, data_credito)
VALUES
    (1, 1, 2026, 2, 1000, '2026-07-01 00:00:00'),
    (2, 2, 2026, 2, 1000, '2026-07-01 00:00:00'),
    (3, 3, 2026, 2, 1000, '2026-07-01 00:00:00');

-- 5. Carga de exemplo para testar o extrato (RF-006)
-- Aluno de teste: usuario_id 4 / conta 4. Professor Glender: usuario_id 1 / conta 1.
INSERT IGNORE INTO usuario (id, email, senha, tipo_usuario)
VALUES (4, 'lf.cunhamaia@gmail.com', 'senha123', 'ALUNO');

INSERT IGNORE INTO aluno (usuario_id, nome, cpf, rg, endereco, curso, instituicao_id)
VALUES (4, 'Aluno Teste', '444.444.444-44', 'MG-00.000.000', 'Rua Teste, 100', 'Engenharia de Software', 1);

INSERT IGNORE INTO conta (id, saldo_corrente, usuario_id) VALUES (4, 70, 4);

-- Professor envia 100 moedas ao aluno (aparece nos dois extratos)
INSERT IGNORE INTO transacao (id, tipo_transacao, data_hora, quantidade, tipo_movimentacao, conta_id, motivo, professor_id, aluno_id)
VALUES (1, 'ENVIO', '2026-09-01 10:00:00', 100, 'SAIDA', 1, 'Excelente participacao em aula', 1, 4);
INSERT IGNORE INTO transacao (id, tipo_transacao, data_hora, quantidade, tipo_movimentacao, conta_id, motivo, professor_id, aluno_id)
VALUES (2, 'ENVIO', '2026-09-01 10:00:00', 100, 'ENTRADA', 4, 'Excelente participacao em aula', 1, 4);

-- Aluno recebe mais 30 moedas e depois resgata uma vantagem de 60 (saldo final 70)
INSERT IGNORE INTO transacao (id, tipo_transacao, data_hora, quantidade, tipo_movimentacao, conta_id, motivo, professor_id, aluno_id)
VALUES (3, 'ENVIO', '2026-09-15 14:30:00', 30, 'SAIDA', 1, 'Entrega antecipada do laboratorio', 1, 4);
INSERT IGNORE INTO transacao (id, tipo_transacao, data_hora, quantidade, tipo_movimentacao, conta_id, motivo, professor_id, aluno_id)
VALUES (4, 'ENVIO', '2026-09-15 14:30:00', 30, 'ENTRADA', 4, 'Entrega antecipada do laboratorio', 1, 4);
INSERT IGNORE INTO transacao (id, tipo_transacao, data_hora, quantidade, tipo_movimentacao, conta_id, codigo_cupom, aluno_id)
VALUES (5, 'RESGATE', '2026-10-02 09:15:00', 60, 'SAIDA', 4, 'CUPOM-ABC123', 4);

-- 6. Carga de exemplo para testar a gestao de vantagens (RF-008)
INSERT IGNORE INTO usuario (id, email, senha, tipo_usuario) VALUES (5, 'contato@cantinadapuc.com.br', 'senha123', 'EMPRESA');
INSERT IGNORE INTO empresa_parceira (usuario_id, nome, cnpj) VALUES (5, 'Cantina da PUC', '12.345.678/0001-90');
INSERT IGNORE INTO vantagem (id, nome, descricao, foto_url, custo_moedas, categoria, ativa, empresa_id) VALUES (1, 'Combo Lanche', 'Sanduiche natural + suco de 300ml', NULL, 40, 'RESTAURANTE', true, 5);
INSERT IGNORE INTO vantagem (id, nome, descricao, foto_url, custo_moedas, categoria, ativa, empresa_id) VALUES (2, 'Desconto de 20% na copiadora', 'Valido para impressoes e copias do mes', NULL, 25, 'PRODUTO', true, 5);
UPDATE vantagem SET categoria = 'PRODUTO' WHERE categoria IS NULL;

-- 7. RF-011: amplia a coluna de criterios para 1000 caracteres (ddl-auto=update nao altera colunas existentes)
ALTER TABLE professor MODIFY criterios_transferencia VARCHAR(1000);

-- 8. RF-012: garante que a coluna status aceite CANCELADA (caso tenha sido criada como ENUM antes)
ALTER TABLE solicitacao_transferencia MODIFY status VARCHAR(20);

-- Colegas para testar solicitacao de transferencia (RF-012)
-- Alunos 6 e 7 sao da PUC Minas (instituicao 1, mesma do Aluno 4); Aluno 8 e da UFMG (instituicao 2)
INSERT IGNORE INTO usuario (id, email, senha, tipo_usuario)
VALUES (6, 'mariana.costa@sga.pucminas.br', 'senha123', 'ALUNO');
INSERT IGNORE INTO aluno (usuario_id, nome, cpf, rg, endereco, curso, instituicao_id)
VALUES (6, 'Mariana Costa', '666.666.666-66', 'MG-66.666.666', 'Rua A, 10', 'Engenharia de Software', 1);
INSERT IGNORE INTO conta (id, saldo_corrente, usuario_id) VALUES (6, 50, 6);

INSERT IGNORE INTO usuario (id, email, senha, tipo_usuario)
VALUES (7, 'lucas.ferreira@sga.pucminas.br', 'senha123', 'ALUNO');
INSERT IGNORE INTO aluno (usuario_id, nome, cpf, rg, endereco, curso, instituicao_id)
VALUES (7, 'Lucas Ferreira', '777.777.777-77', 'MG-77.777.777', 'Rua B, 20', 'Ciencia da Computacao', 1);
INSERT IGNORE INTO conta (id, saldo_corrente, usuario_id) VALUES (7, 20, 7);

INSERT IGNORE INTO usuario (id, email, senha, tipo_usuario)
VALUES (8, 'pedro.almeida@ufmg.br', 'senha123', 'ALUNO');
INSERT IGNORE INTO aluno (usuario_id, nome, cpf, rg, endereco, curso, instituicao_id)
VALUES (8, 'Pedro Almeida', '888.888.888-88', 'MG-88.888.888', 'Av. Antonio Carlos, 6627', 'Sistemas de Informacao', 2);
INSERT IGNORE INTO conta (id, saldo_corrente, usuario_id) VALUES (8, 100, 8);

-- 9. RF-013: Solicitacao pendente de exemplo para o Professor 1 (Glender) avaliar
INSERT IGNORE INTO solicitacao_transferencia (id, data_solicitacao, quantidade, status, justificativa, remetente_id, destinatario_id, avaliador_id)
VALUES (1, '2026-10-15 11:00:00', 15, 'PENDENTE', 'Mariana me ajudou na revisao do projeto de Laboratorio', 4, 6, 1);


-- 10. Politicas de Beneficio (Strategy): define default nas vantagens antigas e adiciona exemplos das 4 politicas
UPDATE vantagem SET tipo_politica = 'FIXO', politica_valor_desconto = 0 WHERE tipo_politica IS NULL;

INSERT IGNORE INTO vantagem (id, nome, descricao, foto_url, custo_moedas, ativa, empresa_id, tipo_politica, politica_valor_desconto)
VALUES (3, 'Cafe Especial + Pao de Queijo', 'Promocao com 20% de desconto percentual', NULL, 50, true, 5, 'PERCENTUAL', 20);

INSERT IGNORE INTO vantagem (id, nome, descricao, foto_url, custo_moedas, ativa, empresa_id, tipo_politica, politica_percentual_por_resgate, politica_percentual_maximo)
VALUES (4, 'Kit Caderno Universitario', 'Desconto progressivo por fidelidade de resgates (+10% por resgate, ate 30%)', NULL, 50, true, 5, 'PROGRESSIVO', 10, 30);

INSERT IGNORE INTO vantagem (id, nome, descricao, foto_url, custo_moedas, ativa, empresa_id, tipo_politica, politica_valor_desconto, politica_pontuacao_minima)
VALUES (5, 'Voucher Livraria do Campus', '25% de desconto para alunos com pelo menos 100 moedas recebidas em merito', NULL, 60, true, 5, 'POR_PONTUACAO', 25, 100);

UPDATE vantagem SET categoria = 'PRODUTO' WHERE categoria IS NULL;
