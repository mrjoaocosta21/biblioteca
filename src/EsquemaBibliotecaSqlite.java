import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Prepara o banco com alterações aditivas compatíveis com o catálogo do Nível 3. */
final class EsquemaBibliotecaSqlite {
    private EsquemaBibliotecaSqlite() { }

    static void inicializar(Connection conexao) throws SQLException {
        try (Statement comando = conexao.createStatement()) {
            comando.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS livros (
                        ordem INTEGER PRIMARY KEY,
                        id INTEGER NOT NULL UNIQUE CHECK (id BETWEEN 1 AND 2147483647),
                        titulo TEXT NOT NULL,
                        autor TEXT NOT NULL,
                        categoria TEXT NOT NULL,
                        emprestado INTEGER NOT NULL CHECK (emprestado IN (0, 1))
                    )
                    """);
            comando.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS leitores (
                        id INTEGER PRIMARY KEY CHECK (id BETWEEN 1 AND 2147483647),
                        nome TEXT NOT NULL
                    )
                    """);
            // O ID e o título guardados no histórico sobrevivem à exclusão do catálogo.
            comando.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS emprestimos (
                        id INTEGER PRIMARY KEY,
                        livro_id INTEGER NOT NULL CHECK (livro_id BETWEEN 1 AND 2147483647),
                        livro_em_catalogo INTEGER REFERENCES livros (id) ON DELETE SET NULL,
                        titulo_livro TEXT NOT NULL,
                        leitor_id INTEGER NOT NULL REFERENCES leitores (id),
                        retirado_em TEXT NOT NULL,
                        devolvido_em TEXT,
                        CHECK (livro_em_catalogo IS NULL OR livro_em_catalogo = livro_id),
                        CHECK (devolvido_em IS NOT NULL OR livro_em_catalogo IS NOT NULL),
                        CHECK (devolvido_em IS NULL OR devolvido_em >= retirado_em)
                    )
                    """);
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
}
