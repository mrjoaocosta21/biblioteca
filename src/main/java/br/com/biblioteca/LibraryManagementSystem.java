package br.com.biblioteca;

import br.com.biblioteca.aplicacao.CirculacaoServico;
import br.com.biblioteca.aplicacao.LivroServico;
import br.com.biblioteca.aplicacao.repositorio.FalhaArmazenamento;
import br.com.biblioteca.aplicacao.repositorio.RepositorioLivro;
import br.com.biblioteca.console.MenuConsole;
import br.com.biblioteca.persistencia.sqlite.BancoBibliotecaSqlite;
import br.com.biblioteca.persistencia.sqlite.RepositorioCirculacaoSqlite;
import br.com.biblioteca.persistencia.sqlite.RepositorioLivroSqlite;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Scanner;

/** Ponto de entrada e composição das dependências da aplicação. */
public final class LibraryManagementSystem {
    private LibraryManagementSystem() { }

    public static void main(String[] args) {
        try (BancoBibliotecaSqlite banco = new BancoBibliotecaSqlite(caminhoDoBanco());
             Scanner entrada = new Scanner(System.in)) {
            RepositorioLivro livros = new RepositorioLivroSqlite(banco);
            LivroServico servico = new LivroServico(livros);
            CirculacaoServico circulacao = new CirculacaoServico(
                    livros, new RepositorioCirculacaoSqlite(banco), Clock.systemDefaultZone());
            MenuConsole menu = new MenuConsole(servico, circulacao, entrada, System.out);
            menu.executar();
            return;
        } catch (InvalidPathException e) {
            System.err.println("Erro: o caminho informado para o banco de dados é inválido.");
        } catch (FalhaArmazenamento e) {
            System.err.println("Erro: " + e.getMessage());
        }
        System.exit(1);
    }

    private static Path caminhoDoBanco() {
        return Path.of(System.getProperty("biblioteca.banco", "biblioteca.db"));
    }
}
