package br.com.biblioteca.dominio;

/** Valida os formatos compartilhados pelos cadastros da biblioteca. */
public final class DadosCadastro {
    private DadosCadastro() { }

    public static String validarIdLivro(String id) {
        return normalizarTexto(id, "ID do livro");
    }

    public static void validarId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("O ID deve ser positivo.");
        }
    }

    public static String validarTexto(String valor, String campo, int limite) {
        String texto = normalizarTexto(valor, campo);
        if (texto.length() > limite) {
            throw new IllegalArgumentException(campo + " deve ter até " + limite + " caracteres.");
        }
        return texto;
    }

    private static String normalizarTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " não pode ficar vazio.");
        }
        if (valor.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(campo + " contém caracteres de controle.");
        }
        return valor.strip();
    }
}
