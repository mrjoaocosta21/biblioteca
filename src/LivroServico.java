import java.util.List;
import java.util.Objects;

/** Coordena o cadastro, a consulta e a exclusão no catálogo. */
public final class LivroServico {
    private final RepositorioLivro repositorio;

    public LivroServico(RepositorioLivro repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "Repositório obrigatório.");
    }

    public Livro cadastrar(int id, String titulo, String autor, String categoria) {
        Livro livro = new Livro(id, titulo, autor, categoria);
        return repositorio.executarEscrita(() -> {
            if (repositorio.buscarPorId(id).isPresent()) {
                throw new IllegalArgumentException("Já existe um livro com esse ID.");
            }
            repositorio.salvar(livro);
            return livro;
        });
    }

    public List<Livro> listar() {
        return repositorio.listarTodos();
    }

    public Livro buscar(int id) {
        DadosCadastro.validarId(id);
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Livro não encontrado."));
    }

    public void excluir(int id) {
        repositorio.executarEscrita(() -> {
            Livro livro = buscar(id);
            if (livro.isEmprestado()) {
                throw new IllegalStateException("Devolva o livro antes de excluí-lo.");
            }
            repositorio.excluir(id);
            return null;
        });
    }
}
