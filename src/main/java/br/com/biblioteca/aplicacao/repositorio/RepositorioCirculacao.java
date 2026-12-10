package br.com.biblioteca.aplicacao.repositorio;

import br.com.biblioteca.dominio.Emprestimo;
import br.com.biblioteca.dominio.Leitor;
import br.com.biblioteca.dominio.Livro;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Armazenamento dos leitores e dos registros de circulação. */
public interface RepositorioCirculacao {
    /** Retorna falso se o ID já está cadastrado. */
    boolean cadastrarLeitor(Leitor leitor);

    Optional<Leitor> buscarLeitor(int id);

    void registrarEmprestimo(Livro livro, Leitor leitor, LocalDate retirada);

    Optional<Emprestimo> buscarEmprestimoAtivo(int livroId);

    void registrarDevolucao(long emprestimoId, LocalDate devolucao);

    List<Emprestimo> historicoPorLivro(int livroId);

    List<Emprestimo> historicoPorLeitor(int leitorId);
}
