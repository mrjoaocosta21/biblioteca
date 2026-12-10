/** Valida os formatos compartilhados pelos cadastros da biblioteca. */
final class DadosCadastro {
    private DadosCadastro() { }

    static void validarId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("O ID deve ser positivo.");
        }
    }

    static String validarTexto(String valor, String campo, int limite) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " não pode ficar vazio.");
        }
        if (valor.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(campo + " contém caracteres de controle.");
        }
        String texto = valor.strip();
        if (texto.length() > limite) {
            throw new IllegalArgumentException(campo + " deve ter até " + limite + " caracteres.");
        }
        return texto;
    }
}
