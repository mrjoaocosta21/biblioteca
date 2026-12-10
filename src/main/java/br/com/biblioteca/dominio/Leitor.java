package br.com.biblioteca.dominio;

/** Identifica um leitor cadastrado na biblioteca. */
public record Leitor(int id, String nome) {
    public Leitor {
        DadosCadastro.validarId(id);
        nome = DadosCadastro.validarTexto(nome, "Nome", 120);
    }
}
