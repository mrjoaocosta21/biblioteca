import type { DatabaseSync } from 'node:sqlite'

function criarLivros(banco: DatabaseSync, tabela: 'IF NOT EXISTS livros' | 'livros_ids_texto') {
  banco.exec(`
    CREATE TABLE ${tabela} (
      ordem INTEGER PRIMARY KEY,
      id TEXT NOT NULL UNIQUE CHECK (length(id) > 0),
      titulo TEXT NOT NULL,
      autor TEXT NOT NULL,
      categoria TEXT NOT NULL,
      emprestado INTEGER NOT NULL CHECK (emprestado IN (0, 1))
    )
  `)
}

function criarEmprestimos(banco: DatabaseSync, tabela: 'IF NOT EXISTS emprestimos' | 'emprestimos_ids_texto') {
  const livros = tabela === 'emprestimos_ids_texto' ? 'livros_ids_texto' : 'livros'
  banco.exec(`
    CREATE TABLE ${tabela} (
      id INTEGER PRIMARY KEY,
      livro_id TEXT NOT NULL CHECK (length(livro_id) > 0),
      livro_em_catalogo TEXT REFERENCES ${livros} (id) ON DELETE SET NULL,
      titulo_livro TEXT NOT NULL,
      leitor_id INTEGER NOT NULL REFERENCES leitores (id),
      retirado_em TEXT NOT NULL,
      devolvido_em TEXT,
      CHECK (livro_em_catalogo IS NULL OR livro_em_catalogo = livro_id),
      CHECK (devolvido_em IS NOT NULL OR livro_em_catalogo IS NOT NULL),
      CHECK (devolvido_em IS NULL OR devolvido_em >= retirado_em)
    )
  `)
}

function migrarIdsNumericos(banco: DatabaseSync) {
  criarLivros(banco, 'livros_ids_texto')
  criarEmprestimos(banco, 'emprestimos_ids_texto')
  banco.exec(`
    INSERT INTO livros_ids_texto (ordem, id, titulo, autor, categoria, emprestado)
    SELECT ordem, CAST(id AS TEXT), titulo, autor, categoria, emprestado FROM livros
  `)

  const temEmprestimos = banco.prepare(
    "SELECT 1 FROM sqlite_schema WHERE type = 'table' AND name = 'emprestimos'",
  ).get()
  if (temEmprestimos) {
    banco.exec(`
      INSERT INTO emprestimos_ids_texto
        (id, livro_id, livro_em_catalogo, titulo_livro, leitor_id, retirado_em, devolvido_em)
      SELECT id, CAST(livro_id AS TEXT), CAST(livro_em_catalogo AS TEXT),
             titulo_livro, leitor_id, retirado_em, devolvido_em FROM emprestimos;
      DROP TABLE emprestimos;
    `)
  }

  banco.exec(`
    DROP TABLE livros;
    ALTER TABLE livros_ids_texto RENAME TO livros;
    ALTER TABLE emprestimos_ids_texto RENAME TO emprestimos;
  `)
}

export function prepararEsquema(banco: DatabaseSync) {
  banco.exec(`
    CREATE TABLE IF NOT EXISTS leitores (
      id INTEGER PRIMARY KEY CHECK (id BETWEEN 1 AND 2147483647),
      nome TEXT NOT NULL
    )
  `)
  const id = banco.prepare('PRAGMA table_info(livros)').all().find(coluna => coluna.name === 'id')
  if (String(id?.type).toUpperCase() === 'INTEGER') {
    migrarIdsNumericos(banco)
  } else {
    criarLivros(banco, 'IF NOT EXISTS livros')
    criarEmprestimos(banco, 'IF NOT EXISTS emprestimos')
  }
  banco.exec(`
    CREATE UNIQUE INDEX IF NOT EXISTS emprestimo_ativo_por_livro
    ON emprestimos (livro_em_catalogo) WHERE devolvido_em IS NULL;
    CREATE INDEX IF NOT EXISTS emprestimos_por_livro ON emprestimos (livro_id, id DESC);
    CREATE INDEX IF NOT EXISTS emprestimos_por_leitor ON emprestimos (leitor_id, id DESC);
  `)
}
