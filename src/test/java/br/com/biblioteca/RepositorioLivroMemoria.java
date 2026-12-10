package br.com.biblioteca;

import br.com.biblioteca.aplicacao.repositorio.RepositorioLivro;
import br.com.biblioteca.dominio.Livro;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Armazena livros em memória, mantendo a ordem de cadastro. */
public final class RepositorioLivroMemoria implements RepositorioLivro {
    private final Map<String, Livro> livros = new LinkedHashMap<>();

    @Override
    public synchronized void salvar(Livro livro) {
        Objects.requireNonNull(livro, "Livro obrigatório.");
        livros.put(livro.getId(), livro);
    }

    @Override
    public synchronized boolean atualizarDados(Livro livro) {
        Objects.requireNonNull(livro, "Livro obrigatório.");
        return livros.computeIfPresent(livro.getId(),
                (id, atual) -> atual.editar(livro.getTitulo(), livro.getAutor(), livro.getCategoria())) != null;
    }

    @Override
    public synchronized Optional<Livro> buscarPorId(String id) {
        return Optional.ofNullable(livros.get(id));
    }

    @Override
    public synchronized List<Livro> listarTodos() {
        // A lista não expõe o Map interno; os livros também são imutáveis.
        return List.copyOf(livros.values());
    }

    @Override
    public synchronized void excluir(String id) {
        livros.remove(id);
    }
}
