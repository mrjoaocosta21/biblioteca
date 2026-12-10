package br.com.biblioteca.persistencia.sqlite;

import br.com.biblioteca.aplicacao.repositorio.FalhaArmazenamento;
import br.com.biblioteca.aplicacao.repositorio.RepositorioCirculacao;
import br.com.biblioteca.dominio.Emprestimo;
import br.com.biblioteca.dominio.Leitor;
import br.com.biblioteca.dominio.Livro;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Persiste leitores e empréstimos na mesma conexão do catálogo. */
public final class RepositorioCirculacaoSqlite implements RepositorioCirculacao {
    private static final String CONSULTAR_EMPRESTIMOS = """
            SELECT e.id, e.livro_id, e.titulo_livro, e.leitor_id, l.nome,
                   e.retirado_em, e.devolvido_em
            FROM emprestimos e JOIN leitores l ON l.id = e.leitor_id
            """;
    private final BancoBibliotecaSqlite banco;

    public RepositorioCirculacaoSqlite(BancoBibliotecaSqlite banco) {
        this.banco = Objects.requireNonNull(banco);
    }

    @Override
    public boolean cadastrarLeitor(Leitor leitor) {
        return banco.acessar("Não foi possível cadastrar o leitor.", conexao -> {
            try (PreparedStatement comando = conexao.prepareStatement(
                    "INSERT INTO leitores (id, nome) VALUES (?, ?) ON CONFLICT (id) DO NOTHING")) {
                comando.setInt(1, leitor.id());
                comando.setString(2, leitor.nome());
                return comando.executeUpdate() == 1;
            }
        });
    }

    @Override
    public Optional<Leitor> buscarLeitor(int id) {
        return banco.acessar("Não foi possível consultar o leitor.", conexao -> {
            try (PreparedStatement consulta = conexao.prepareStatement("SELECT nome FROM leitores WHERE id = ?")) {
                consulta.setInt(1, id);
                try (ResultSet registros = consulta.executeQuery()) {
                    return registros.next() ? Optional.of(lerLeitor(id, registros)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public void registrarEmprestimo(Livro livro, Leitor leitor, LocalDate retirada) {
        banco.acessar("Não foi possível registrar o empréstimo.", conexao -> {
            try (PreparedStatement comando = conexao.prepareStatement("""
                    INSERT INTO emprestimos (livro_id, livro_em_catalogo, titulo_livro, leitor_id, retirado_em)
                    VALUES (?, ?, ?, ?, ?)
                    """)) {
                comando.setInt(1, livro.getId());
                comando.setInt(2, livro.getId());
                comando.setString(3, livro.getTitulo());
                comando.setInt(4, leitor.id());
                comando.setString(5, retirada.toString());
                comando.executeUpdate();
                return null;
            }
        });
    }

    @Override
    public Optional<Emprestimo> buscarEmprestimoAtivo(int livroId) {
        return banco.acessar("Não foi possível consultar o empréstimo ativo.", conexao -> {
            try (PreparedStatement consulta = conexao.prepareStatement(CONSULTAR_EMPRESTIMOS
                    + " WHERE e.livro_em_catalogo = ? AND e.devolvido_em IS NULL")) {
                consulta.setInt(1, livroId);
                try (ResultSet registros = consulta.executeQuery()) {
                    return registros.next() ? Optional.of(lerEmprestimo(registros)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public void registrarDevolucao(long emprestimoId, LocalDate devolucao) {
        banco.acessar("Não foi possível registrar a devolução.", conexao -> {
            try (PreparedStatement comando = conexao.prepareStatement(
                    "UPDATE emprestimos SET devolvido_em = ? WHERE id = ? AND devolvido_em IS NULL")) {
                comando.setString(1, devolucao.toString());
                comando.setLong(2, emprestimoId);
                if (comando.executeUpdate() == 0) {
                    throw new IllegalStateException("Empréstimo ativo não encontrado.");
                }
                return null;
            }
        });
    }

    @Override
    public List<Emprestimo> historicoPorLivro(int livroId) {
        return consultarHistorico(" WHERE e.livro_id = ?", livroId);
    }

    @Override
    public List<Emprestimo> historicoPorLeitor(int leitorId) {
        return consultarHistorico(" WHERE e.leitor_id = ?", leitorId);
    }

    private List<Emprestimo> consultarHistorico(String filtro, int id) {
        return banco.acessar("Não foi possível consultar o histórico de empréstimos.", conexao -> {
            List<Emprestimo> emprestimos = new ArrayList<>();
            try (PreparedStatement consulta = conexao.prepareStatement(
                    CONSULTAR_EMPRESTIMOS + filtro + " ORDER BY e.id DESC")) {
                consulta.setInt(1, id);
                try (ResultSet registros = consulta.executeQuery()) {
                    while (registros.next()) {
                        emprestimos.add(lerEmprestimo(registros));
                    }
                }
            }
            return List.copyOf(emprestimos);
        });
    }

    private static Leitor lerLeitor(int id, ResultSet registro) throws SQLException {
        try {
            return new Leitor(id, registro.getString("nome"));
        } catch (IllegalArgumentException e) {
            throw new FalhaArmazenamento("O banco de dados contém um leitor com dados inválidos.", e);
        }
    }

    private static Emprestimo lerEmprestimo(ResultSet registro) throws SQLException {
        try {
            String devolvidoEm = registro.getString("devolvido_em");
            LocalDate devolucao = devolvidoEm == null ? null : LocalDate.parse(devolvidoEm);
            return new Emprestimo(registro.getLong("id"), registro.getInt("livro_id"),
                    registro.getString("titulo_livro"), lerLeitor(registro.getInt("leitor_id"), registro),
                    LocalDate.parse(registro.getString("retirado_em")), devolucao);
        } catch (DateTimeException e) {
            throw new FalhaArmazenamento("O banco de dados contém um empréstimo com data inválida.", e);
        }
    }
}
