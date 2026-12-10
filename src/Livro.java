/**
 * Representa um livro e protege suas invariantes.
 * As mudanças de estado geram um novo objeto, sem alterar o anterior.
 */
public final class Livro {
    static final int LIMITE_TITULO = 200;
    static final int LIMITE_AUTOR = 120;
    static final int LIMITE_CATEGORIA = 120;

    private final int id;
    private final String titulo;
    private final String autor;
    private final String categoria;
    private final boolean emprestado;

    public Livro(int id, String titulo, String autor, String categoria) {
        this(id, titulo, autor, categoria, false);
    }

    /** Reconstitui o estado persistido, aplicando as validações da entidade. */
    static Livro restaurar(int id, String titulo, String autor, String categoria, boolean emprestado) {
        return new Livro(id, titulo, autor, categoria, emprestado);
    }

    private Livro(int id, String titulo, String autor, String categoria, boolean emprestado) {
        DadosCadastro.validarId(id);
        this.id = id;
        this.titulo = DadosCadastro.validarTexto(titulo, "Título", LIMITE_TITULO);
        this.autor = DadosCadastro.validarTexto(autor, "Autor", LIMITE_AUTOR);
        this.categoria = DadosCadastro.validarTexto(categoria, "Categoria", LIMITE_CATEGORIA);
        this.emprestado = emprestado;
    }

    public int getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getAutor() { return autor; }
    public String getCategoria() { return categoria; }
    public boolean isEmprestado() { return emprestado; }

    /** Retorna um novo livro no estado emprestado. */
    public Livro emprestar() {
        validarEmprestimo();
        return new Livro(id, titulo, autor, categoria, true);
    }

    void validarEmprestimo() {
        if (emprestado) {
            throw new IllegalStateException("O livro já está emprestado.");
        }
    }

    /** Retorna um novo livro no estado disponível. */
    public Livro devolver() {
        if (!emprestado) {
            throw new IllegalStateException("O livro não está emprestado.");
        }
        return new Livro(id, titulo, autor, categoria, false);
    }
}
