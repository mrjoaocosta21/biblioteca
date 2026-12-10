package br.com.biblioteca.persistencia.sqlite;

import br.com.biblioteca.aplicacao.repositorio.FalhaArmazenamento;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.function.Supplier;

/** Mantém a conexão e a transação compartilhadas pelos repositórios SQLite. */
public final class BancoBibliotecaSqlite implements AutoCloseable {
    private final Connection conexao;

    public BancoBibliotecaSqlite(Path arquivo) {
        Path caminho = Objects.requireNonNull(arquivo, "Caminho do banco obrigatório.")
                .toAbsolutePath().normalize();
        conexao = abrir(caminho);
        try {
            executarEscrita(() -> acessar("Não foi possível preparar as tabelas da biblioteca.", banco -> {
                EsquemaBibliotecaSqlite.inicializar(banco);
                return null;
            }));
        } catch (RuntimeException | Error e) {
            fecharAposFalha(conexao, e);
            throw e;
        }
    }

    synchronized <T> T acessar(String mensagem, OperacaoSql<T> operacao) {
        try {
            return operacao.executar(conexao);
        } catch (SQLException e) {
            throw new FalhaArmazenamento(mensagem, e);
        }
    }

    synchronized <T> T executarEscrita(Supplier<T> operacao) {
        try (Statement transacao = conexao.createStatement()) {
            // Reserva a escrita antes das consultas de validação, inclusive entre conexões.
            transacao.execute("BEGIN IMMEDIATE");
            try {
                T resultado = operacao.get();
                transacao.execute("COMMIT");
                return resultado;
            } catch (SQLException | RuntimeException | Error e) {
                try {
                    transacao.execute("ROLLBACK");
                } catch (SQLException falhaAoReverter) {
                    e.addSuppressed(falhaAoReverter);
                    fecharAposFalha(conexao, e);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new FalhaArmazenamento("Não foi possível concluir a gravação no banco de dados.", e);
        }
    }

    @Override
    public synchronized void close() {
        try {
            conexao.close();
        } catch (SQLException e) {
            throw new FalhaArmazenamento("Não foi possível fechar o banco de dados.", e);
        }
    }

    private static Connection abrir(Path caminho) {
        try {
            Connection conexao = DriverManager.getConnection("jdbc:sqlite:" + caminho.toUri().toASCIIString());
            try (Statement comando = conexao.createStatement()) {
                comando.execute("PRAGMA busy_timeout = 5000");
                comando.execute("PRAGMA foreign_keys = ON");
            } catch (SQLException e) {
                fecharAposFalha(conexao, e);
                throw e;
            }
            return conexao;
        } catch (SQLException e) {
            throw new FalhaArmazenamento(
                    "Não foi possível abrir o banco de dados em " + caminho
                            + ". Verifique se a pasta existe e permite gravação.", e);
        }
    }

    private static void fecharAposFalha(Connection conexao, Throwable falha) {
        try {
            conexao.close();
        } catch (SQLException falhaAoFechar) {
            falha.addSuppressed(falhaAoFechar);
        }
    }

    @FunctionalInterface
    interface OperacaoSql<T> {
        T executar(Connection conexao) throws SQLException;
    }
}
