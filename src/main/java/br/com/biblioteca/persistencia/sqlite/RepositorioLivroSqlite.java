package br.com.biblioteca.persistencia.sqlite;

import br.com.biblioteca.aplicacao.repositorio.FalhaArmazenamento;
import br.com.biblioteca.aplicacao.repositorio.RepositorioLivro;
import br.com.biblioteca.dominio.Livro;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/** Armazena o catálogo e consulta a disponibilidade dos livros no SQLite. */
public final class RepositorioLivroSqlite implements RepositorioLivro, AutoCloseable {
    private static final String SALVAR = """
            INSERT INTO livros (id, titulo, autor, categoria, emprestado)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                titulo = excluded.titulo,
                autor = excluded.autor,
                categoria = excluded.categoria,
                emprestado = excluded.emprestado
            WHERE NOT EXISTS (
                SELECT 1 FROM emprestimos
                WHERE livro_em_catalogo = livros.id AND devolvido_em IS NULL
            )
            """;
    private static final String CONSULTAR = """
            SELECT l.id, l.titulo, l.autor, l.categoria,
                   l.emprestado OR EXISTS (
                       SELECT 1 FROM emprestimos e
                       WHERE e.livro_em_catalogo = l.id AND e.devolvido_em IS NULL
                   ) AS emprestado
            FROM livros l
            """;

    private final BancoBibliotecaSqlite banco;

    public RepositorioLivroSqlite(Path arquivo) {
        this(new BancoBibliotecaSqlite(arquivo));
    }

    public RepositorioLivroSqlite(BancoBibliotecaSqlite banco) {
        this.banco = Objects.requireNonNull(banco);
    }

    @Override
    public void salvar(Livro livro) {
        Objects.requireNonNull(livro, "Livro obrigatório.");
        banco.acessar("Não foi possível salvar o livro no banco de dados.", conexao -> {
            try (PreparedStatement comando = conexao.prepareStatement(SALVAR)) {
                comando.setString(1, livro.getId());
                comando.setString(2, livro.getTitulo());
                comando.setString(3, livro.getAutor());
                comando.setString(4, livro.getCategoria());
                comando.setBoolean(5, livro.isEmprestado());
                if (comando.executeUpdate() == 0) {
                    throw new IllegalStateException("O livro tem um empréstimo registrado. Use a devolução pelo menu.");
                }
                return null;
            }
        });
    }

    @Override
    public boolean atualizarDados(Livro livro) {
        Objects.requireNonNull(livro, "Livro obrigatório.");
        return banco.acessar("Não foi possível atualizar o livro no banco de dados.", conexao -> {
            try (PreparedStatement comando = conexao.prepareStatement(
                    "UPDATE livros SET titulo = ?, autor = ?, categoria = ? WHERE id = ?")) {
                comando.setString(1, livro.getTitulo());
                comando.setString(2, livro.getAutor());
                comando.setString(3, livro.getCategoria());
                comando.setString(4, livro.getId());
                return comando.executeUpdate() == 1;
            }
        });
    }

    @Override
    public Optional<Livro> buscarPorId(String id) {
        return banco.acessar("Não foi possível buscar o livro no banco de dados.", conexao -> {
            try (PreparedStatement consulta = conexao.prepareStatement(CONSULTAR + " WHERE l.id = ?")) {
                consulta.setString(1, id);
                try (ResultSet registros = consulta.executeQuery()) {
                    return registros.next() ? Optional.of(lerLivro(registros)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public List<Livro> listarTodos() {
        return banco.acessar("Não foi possível listar os livros do banco de dados.", conexao -> {
            List<Livro> livros = new ArrayList<>();
            try (Statement consulta = conexao.createStatement();
                 ResultSet registros = consulta.executeQuery(CONSULTAR + " ORDER BY l.ordem")) {
                while (registros.next()) {
                    livros.add(lerLivro(registros));
                }
            }
            return List.copyOf(livros);
        });
    }

    @Override
    public void excluir(String id) {
        banco.acessar("Não foi possível excluir o livro do banco de dados.", conexao -> {
            try (PreparedStatement comando = conexao.prepareStatement("DELETE FROM livros WHERE id = ?")) {
                comando.setString(1, id);
                comando.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public <T> T executarEscrita(Supplier<T> operacao) {
        return banco.executarEscrita(operacao);
    }

    @Override
    public void close() {
        banco.close();
    }

    private static Livro lerLivro(ResultSet registro) throws SQLException {
        try {
            return Livro.restaurar(registro.getString("id"), registro.getString("titulo"),
                    registro.getString("autor"), registro.getString("categoria"),
                    registro.getBoolean("emprestado"));
        } catch (IllegalArgumentException e) {
            throw new FalhaArmazenamento("O banco de dados contém um livro com dados inválidos.", e);
        }
    }
}
