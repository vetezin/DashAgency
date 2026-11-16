-- Renomeia colunas sem recriar tabelas, índices ou vínculos.
ALTER TABLE companies RENAME COLUMN name TO nome;
ALTER TABLE companies RENAME COLUMN phone TO telefone;
ALTER TABLE companies RENAME COLUMN address TO endereco;
ALTER TABLE companies RENAME COLUMN website TO site;
ALTER TABLE companies RENAME COLUMN timezone TO fuso_horario;
ALTER TABLE companies RENAME COLUMN created_at TO criado_em;
ALTER TABLE companies RENAME COLUMN updated_at TO atualizado_em;

ALTER TABLE users RENAME COLUMN company_id TO empresa_id;
ALTER TABLE users RENAME COLUMN name TO nome;
ALTER TABLE users RENAME COLUMN username TO nome_usuario;
ALTER TABLE users RENAME COLUMN password_hash TO hash_senha;
ALTER TABLE users RENAME COLUMN is_active TO ativo;
ALTER TABLE users RENAME COLUMN role TO perfil;
ALTER TABLE users RENAME COLUMN created_at TO criado_em;
ALTER TABLE users RENAME COLUMN updated_at TO atualizado_em;

ALTER TABLE clients RENAME COLUMN company_id TO empresa_id;
ALTER TABLE clients RENAME COLUMN name TO nome;
ALTER TABLE clients RENAME COLUMN company_name TO nome_empresa;
ALTER TABLE clients RENAME COLUMN document TO documento;
ALTER TABLE clients RENAME COLUMN phone TO telefone;
ALTER TABLE clients RENAME COLUMN address TO endereco;
ALTER TABLE clients RENAME COLUMN notes TO observacoes;
ALTER TABLE clients RENAME COLUMN is_active TO ativo;
ALTER TABLE clients RENAME COLUMN created_at TO criado_em;
ALTER TABLE clients RENAME COLUMN updated_at TO atualizado_em;

ALTER TABLE projects RENAME COLUMN company_id TO empresa_id;
ALTER TABLE projects RENAME COLUMN client_id TO cliente_id;
ALTER TABLE projects RENAME COLUMN name TO nome;
ALTER TABLE projects RENAME COLUMN expected_revenue TO receita_prevista;
ALTER TABLE projects RENAME COLUMN expected_cost TO custo_previsto;
ALTER TABLE projects RENAME COLUMN description TO descricao;
ALTER TABLE projects RENAME COLUMN created_at TO criado_em;
ALTER TABLE projects RENAME COLUMN updated_at TO atualizado_em;

ALTER TABLE categories RENAME COLUMN company_id TO empresa_id;
ALTER TABLE categories RENAME COLUMN name TO nome;
ALTER TABLE categories RENAME COLUMN type TO tipo;
ALTER TABLE categories RENAME COLUMN is_active TO ativo;
ALTER TABLE categories RENAME COLUMN created_at TO criado_em;
ALTER TABLE categories RENAME COLUMN updated_at TO atualizado_em;

ALTER TABLE revenues RENAME COLUMN company_id TO empresa_id;
ALTER TABLE revenues RENAME COLUMN project_id TO projeto_id;
ALTER TABLE revenues RENAME COLUMN category_id TO categoria_id;
ALTER TABLE revenues RENAME COLUMN amount TO valor;
ALTER TABLE revenues RENAME COLUMN total_amount TO valor_total;
ALTER TABLE revenues RENAME COLUMN due_date TO data_vencimento;
ALTER TABLE revenues RENAME COLUMN description TO descricao;
ALTER TABLE revenues RENAME COLUMN installment_group_id TO grupo_parcelamento_id;
ALTER TABLE revenues RENAME COLUMN installment_number TO numero_parcela;
ALTER TABLE revenues RENAME COLUMN installment_count TO quantidade_parcelas;
ALTER TABLE revenues RENAME COLUMN client_id TO cliente_id;
ALTER TABLE revenues RENAME COLUMN created_at TO criado_em;
ALTER TABLE revenues RENAME COLUMN updated_at TO atualizado_em;

ALTER TABLE expenses RENAME COLUMN company_id TO empresa_id;
ALTER TABLE expenses RENAME COLUMN project_id TO projeto_id;
ALTER TABLE expenses RENAME COLUMN category_id TO categoria_id;
ALTER TABLE expenses RENAME COLUMN amount TO valor;
ALTER TABLE expenses RENAME COLUMN total_amount TO valor_total;
ALTER TABLE expenses RENAME COLUMN due_date TO data_vencimento;
ALTER TABLE expenses RENAME COLUMN description TO descricao;
ALTER TABLE expenses RENAME COLUMN installment_group_id TO grupo_parcelamento_id;
ALTER TABLE expenses RENAME COLUMN installment_number TO numero_parcela;
ALTER TABLE expenses RENAME COLUMN installment_count TO quantidade_parcelas;
ALTER TABLE expenses RENAME COLUMN created_at TO criado_em;
ALTER TABLE expenses RENAME COLUMN updated_at TO atualizado_em;

ALTER TABLE plans RENAME COLUMN code TO codigo;
ALTER TABLE plans RENAME COLUMN name TO nome;
ALTER TABLE plans RENAME COLUMN price_cents TO preco_centavos;
ALTER TABLE plans RENAME COLUMN max_users TO limite_usuarios;
ALTER TABLE plans RENAME COLUMN max_clients TO limite_clientes;
ALTER TABLE plans RENAME COLUMN active TO ativo;
ALTER TABLE plans RENAME COLUMN created_at TO criado_em;
ALTER TABLE plans RENAME COLUMN updated_at TO atualizado_em;

ALTER TABLE subscriptions RENAME COLUMN company_id TO empresa_id;
ALTER TABLE subscriptions RENAME COLUMN plan_id TO plano_id;
ALTER TABLE subscriptions RENAME COLUMN starts_at TO inicia_em;
ALTER TABLE subscriptions RENAME COLUMN expires_at TO expira_em;
ALTER TABLE subscriptions RENAME COLUMN created_at TO criado_em;
ALTER TABLE subscriptions RENAME COLUMN updated_at TO atualizado_em;
