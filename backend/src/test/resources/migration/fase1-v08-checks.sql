-- Executar somente em banco descartavel com V01-V08 aplicadas.
BEGIN;
DO $$
DECLARE e1 BIGINT; e2 BIGINT; c1 BIGINT; c2 BIGINT; o1 BIGINT; p1 BIGINT; s1 BIGINT;
BEGIN
    INSERT INTO empresas(nome) VALUES ('Teste V08 A') RETURNING id INTO e1;
    INSERT INTO empresas(nome) VALUES ('Teste V08 B') RETURNING id INTO e2;
    INSERT INTO clientes(empresa_id,nome) VALUES(e1,'Cliente A') RETURNING id INTO c1;
    INSERT INTO clientes(empresa_id,nome) VALUES(e2,'Cliente B') RETURNING id INTO c2;
    BEGIN
        INSERT INTO orcamentos(empresa_id,cliente_id,descricao,valor_sugerido,valor_final,status,data_emissao)
        VALUES(e1,c2,'Outro tenant',100,90,'pendente',CURRENT_DATE);
        RAISE EXCEPTION 'Cliente de outra empresa foi aceito';
    EXCEPTION WHEN foreign_key_violation THEN NULL; END;
    INSERT INTO orcamentos(empresa_id,cliente_id,descricao,valor_sugerido,valor_final,status,data_emissao)
    VALUES(e1,c1,'Contrato teste',100,90,'aprovado',CURRENT_DATE) RETURNING id INTO o1;
    INSERT INTO projetos(empresa_id,cliente_id,orcamento_id,nome,status,receita_prevista)
    VALUES(e1,c1,o1,'Projeto teste A','ativo',90) RETURNING id INTO p1;
    BEGIN
        INSERT INTO projetos(empresa_id,cliente_id,orcamento_id,nome,status)
        VALUES(e1,c1,o1,'Projeto duplicado','ativo');
        RAISE EXCEPTION 'Duplicacao foi aceita';
    EXCEPTION WHEN unique_violation THEN NULL; END;
    BEGIN
        UPDATE projetos SET status='cancelado',motivo_cancelamento='curto' WHERE id=p1;
        RAISE EXCEPTION 'Cancelamento sem motivo valido foi aceito';
    EXCEPTION WHEN check_violation THEN NULL; END;
    INSERT INTO servicos(empresa_id,nome,preco_base) VALUES(e1,'Servico A',100) RETURNING id INTO s1;
    INSERT INTO orcamento_servicos(empresa_id,orcamento_id,servico_id,descricao,quantidade,valor_unitario,ordem)
    VALUES(e1,o1,s1,'Descricao contratada',1,100,0);
    INSERT INTO projeto_servicos(empresa_id,projeto_id,servico_id,descricao,quantidade,valor_unitario,ordem)
    SELECT empresa_id,p1,servico_id,descricao,quantidade,valor_unitario,ordem FROM orcamento_servicos WHERE orcamento_id=o1;
    UPDATE projeto_servicos SET descricao='Escopo alterado',valor_unitario=150 WHERE projeto_id=p1;
    IF (SELECT descricao FROM orcamento_servicos WHERE orcamento_id=o1) <> 'Descricao contratada' THEN
        RAISE EXCEPTION 'Projeto modificou origem';
    END IF;
    BEGIN
        DELETE FROM orcamentos WHERE id=o1;
        RAISE EXCEPTION 'Origem vinculada foi excluida';
    EXCEPTION WHEN foreign_key_violation THEN NULL; END;
    RAISE NOTICE 'V08: isolamento, unicidade, motivo, copia independente e FK de origem aprovados';
END $$;
ROLLBACK;
