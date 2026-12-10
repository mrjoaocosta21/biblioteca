package br.com.biblioteca.aplicacao.repositorio;

import br.com.biblioteca.dominio.Livro;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Contrato de armazenamento independente de terminal e tecnologia de persistência. */
public interface RepositorioLivro {
    /** Insere ou substitui o livro pelo seu ID, preservando a posição se já existe. */
    void salvar(Livro livro);

    /** Atualiza título, autor e categoria. Retorna falso se o ID estiver ausente. */
    boolean atualizarDados(Livro livro);

    Optional<Livro> buscarPorId(String id);

    /** Retorna um retrato imutável dos livros em ordem de cadastro. */
    List<Livro> listarTodos();

    void excluir(String id);

    /**
     * Executa a consulta de validação e sua gravação sem intercalar outra escrita.
     * O caso de uso deve validar os dados antes de gravar.
     */
    default <T> T executarEscrita(Supplier<T> operacao) {
        synchronized (this) {
            return operacao.get();
        }
    }
}
