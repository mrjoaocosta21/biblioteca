package br.com.biblioteca.aplicacao.repositorio;

/** Indica uma falha de infraestrutura ao acessar o catálogo. */
public final class FalhaArmazenamento extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public FalhaArmazenamento(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
