package br.com.biblioteca.persistencia.sqlite;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Prepara o banco e migra acervos criados com IDs numéricos. */
final class EsquemaBibliotecaSqlite {
    private EsquemaBibliotecaSqlite() { }

    static void inicializar(Connection conexao) throws SQLException {
        try (Statement comando = conexao.createStatement()) {
            comando.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS leitores (
                        id INTEGER PRIMARY KEY CHECK (id BETWEEN 1 AND 2147483647),
                        nome TEXT NOT NULL
                    )
                    """);
            if (idEraInteiro(comando)) {
                migrarIdsParaTexto(comando);
            } else {
                criarLivros(comando, "IF NOT EXISTS livros");
                criarEmprestimos(comando, "IF NOT EXISTS emprestimos", "livros");
            }
            comando.executeUpdate("""
                    CREATE UNIQUE INDEX IF NOT EXISTS emprestimo_ativo_por_livro
                    ON emprestimos (livro_em_catalogo) WHERE devolvido_em IS NULL
                    """);
            comando.executeUpdate("""
                    CREATE INDEX IF NOT EXISTS emprestimos_por_livro
                    ON emprestimos (livro_id, id DESC)
                    """);
            comando.executeUpdate("""
                    CREATE INDEX IF NOT EXISTS emprestimos_por_leitor
                    ON emprestimos (leitor_id, id DESC)
                    """);
        }
    }

    private static boolean idEraInteiro(Statement comando) throws SQLException {
        try (ResultSet colunas = comando.executeQuery("PRAGMA table_info(livros)")) {
            while (colunas.next()) {
                if ("id".equals(colunas.getString("name"))) {
                    return "INTEGER".equalsIgnoreCase(colunas.getString("type"));
                }
            }
            return false;
        }
    }

    private static void migrarIdsParaTexto(Statement comando) throws SQLException {
        criarLivros(comando, "livros_ids_texto");
        criarEmprestimos(comando, "emprestimos_ids_texto", "livros_ids_texto");
        comando.executeUpdate("""
                INSERT INTO livros_ids_texto (ordem, id, titulo, autor, categoria, emprestado)
                SELECT ordem, CAST(id AS TEXT), titulo, autor, categoria, emprestado FROM livros
                """);
        if (temTabelaEmprestimos(comando)) {
            comando.executeUpdate("""
                    INSERT INTO emprestimos_ids_texto
                        (id, livro_id, livro_em_catalogo, titulo_livro, leitor_id, retirado_em, devolvido_em)
                    SELECT id, CAST(livro_id AS TEXT), CAST(livro_em_catalogo AS TEXT),
                           titulo_livro, leitor_id, retirado_em, devolvido_em
                    FROM emprestimos
                    """);
            comando.executeUpdate("DROP TABLE emprestimos");
        }
        comando.executeUpdate("DROP TABLE livros");
        // Ao renomear a tabela de livros, o SQLite ajusta a chave estrangeira dos novos empréstimos.
        comando.executeUpdate("ALTER TABLE livros_ids_texto RENAME TO livros");
        comando.executeUpdate("ALTER TABLE emprestimos_ids_texto RENAME TO emprestimos");
    }

    private static boolean temTabelaEmprestimos(Statement comando) throws SQLException {
        try (ResultSet tabela = comando.executeQuery(
                "SELECT 1 FROM sqlite_schema WHERE type = 'table' AND name = 'emprestimos'")) {
            return tabela.next();
        }
    }

    private static void criarLivros(Statement comando, String tabela) throws SQLException {
        comando.executeUpdate("""
                CREATE TABLE %s (
                    ordem INTEGER PRIMARY KEY,
                    id TEXT NOT NULL UNIQUE CHECK (length(id) > 0),
                    titulo TEXT NOT NULL,
                    autor TEXT NOT NULL,
                    categoria TEXT NOT NULL,
                    emprestado INTEGER NOT NULL CHECK (emprestado IN (0, 1))
                )
                """.formatted(tabela));
    }

    private static void criarEmprestimos(Statement comando, String tabela, String tabelaLivros) throws SQLException {
        // O ID e o título guardados no histórico sobrevivem à exclusão do catálogo.
        comando.executeUpdate("""
                CREATE TABLE %s (
                    id INTEGER PRIMARY KEY,
                    livro_id TEXT NOT NULL CHECK (length(livro_id) > 0),
                    livro_em_catalogo TEXT REFERENCES %s (id) ON DELETE SET NULL,
                    titulo_livro TEXT NOT NULL,
                    leitor_id INTEGER NOT NULL REFERENCES leitores (id),
                    retirado_em TEXT NOT NULL,
                    devolvido_em TEXT,
                    CHECK (livro_em_catalogo IS NULL OR livro_em_catalogo = livro_id),
                    CHECK (devolvido_em IS NOT NULL OR livro_em_catalogo IS NOT NULL),
                    CHECK (devolvido_em IS NULL OR devolvido_em >= retirado_em)
                )
                """.formatted(tabela, tabelaLivros));
    }
}
