import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Armazena livros em memória, mantendo a ordem de cadastro. */
public final class RepositorioLivroMemoria implements RepositorioLivro {
    private final Map<Integer, Livro> livros = new LinkedHashMap<>();

    @Override
    public synchronized void salvar(Livro livro) {
        Objects.requireNonNull(livro, "Livro obrigatório.");
        livros.put(livro.getId(), livro);
    }

    @Override
    public synchronized Optional<Livro> buscarPorId(int id) {
        return Optional.ofNullable(livros.get(id));
    }

    @Override
    public synchronized List<Livro> listarTodos() {
        // A lista não expõe o Map interno; os livros também são imutáveis.
        return List.copyOf(livros.values());
    }

    @Override
    public synchronized void excluir(int id) {
        livros.remove(id);
    }
}
