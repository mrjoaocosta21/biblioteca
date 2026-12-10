import java.time.LocalDate;

/** Registro de circulação. A data de devolução está ausente enquanto o livro está emprestado. */
public record Emprestimo(long id, int livroId, String tituloLivro, Leitor leitor,
                         LocalDate retirada, LocalDate devolucao) { }
