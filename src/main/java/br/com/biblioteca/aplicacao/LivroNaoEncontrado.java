package br.com.biblioteca.aplicacao;

/** Indica que o ID consultado não pertence ao catálogo. */
public final class LivroNaoEncontrado extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public LivroNaoEncontrado() {
        super("Livro não encontrado.");
    }
}
