package br.com.biblioteca.dominio;

/**
 * Representa um livro e protege suas invariantes.
 * As mudanças de estado geram um novo objeto, sem alterar o anterior.
 */
public final class Livro {
    public static final int LIMITE_TITULO = 200;
    public static final int LIMITE_AUTOR = 120;
    public static final int LIMITE_CATEGORIA = 120;

    private final String id;
    private final String titulo;
    private final String autor;
    private final String categoria;
    private final boolean emprestado;

    public Livro(String id, String titulo, String autor, String categoria) {
        this(id, titulo, autor, categoria, false);
    }

    /** Reconstitui o estado persistido, aplicando as validações da entidade. */
    public static Livro restaurar(String id, String titulo, String autor, String categoria, boolean emprestado) {
        return new Livro(id, titulo, autor, categoria, emprestado);
    }

    private Livro(String id, String titulo, String autor, String categoria, boolean emprestado) {
        this.id = DadosCadastro.validarIdLivro(id);
        this.titulo = DadosCadastro.validarTexto(titulo, "Título", LIMITE_TITULO);
        this.autor = DadosCadastro.validarTexto(autor, "Autor", LIMITE_AUTOR);
        this.categoria = DadosCadastro.validarTexto(categoria, "Categoria", LIMITE_CATEGORIA);
        this.emprestado = emprestado;
    }

    public String getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getAutor() { return autor; }
    public String getCategoria() { return categoria; }
    public boolean isEmprestado() { return emprestado; }

    public Livro editar(String titulo, String autor, String categoria) {
        return new Livro(id, titulo, autor, categoria, emprestado);
    }

    /** Retorna um novo livro no estado emprestado. */
    public Livro emprestar() {
        validarEmprestimo();
        return new Livro(id, titulo, autor, categoria, true);
    }

    public void validarEmprestimo() {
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
