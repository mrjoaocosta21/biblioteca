package br.com.biblioteca.web;

import br.com.biblioteca.aplicacao.LivroNaoEncontrado;
import br.com.biblioteca.aplicacao.LivroServico;
import br.com.biblioteca.aplicacao.repositorio.FalhaArmazenamento;
import br.com.biblioteca.dominio.DadosCadastro;
import br.com.biblioteca.dominio.Livro;
import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Adapta os formulários e as consultas web ao serviço de catálogo. */
@Controller
public final class CatalogoWebController {
    private final LivroServico catalogo;

    public CatalogoWebController(LivroServico catalogo) {
        this.catalogo = catalogo;
    }

    @ModelAttribute("formatoId")
    public String formatoId() {
        return DadosCadastro.FORMATO_ID;
    }

    @GetMapping({"/", "/livros"})
    public String catalogo(@RequestParam(name = "id", defaultValue = "") String busca,
                            Model model, HttpServletResponse resposta) {
        boolean buscaAtiva = !busca.isEmpty();
        model.addAttribute("busca", busca);
        model.addAttribute("buscaAtiva", buscaAtiva);
        List<Livro> livros = List.of();
        try {
            if (buscaAtiva) {
                int id = DadosCadastro.converterId(busca);
                try {
                    livros = List.of(catalogo.buscar(id));
                } catch (LivroNaoEncontrado e) {
                    model.addAttribute("semResultado", true);
                }
            } else {
                livros = catalogo.listar();
            }
        } catch (IllegalArgumentException e) {
            resposta.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("erroBusca", e.getMessage());
        } catch (FalhaArmazenamento e) {
            resposta.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            model.addAttribute("erroGeral", "Não foi possível consultar o catálogo. Tente novamente.");
        }
        model.addAttribute("livros", livros);
        return "catalogo";
    }

    @GetMapping("/livros/novo")
    public String novoLivro(Model model) {
        return exibirFormulario(model, new FormularioLivro("", "", "", ""), Map.of(), false);
    }

    @PostMapping("/livros")
    public String cadastrar(@RequestParam(name = "id", defaultValue = "") String id,
                            @RequestParam(name = "titulo", defaultValue = "") String titulo,
                            @RequestParam(name = "autor", defaultValue = "") String autor,
                            @RequestParam(name = "categoria", defaultValue = "") String categoria,
                            Model model, RedirectAttributes redirecionamento, HttpServletResponse resposta) {
        FormularioLivro formulario = new FormularioLivro(id, titulo, autor, categoria);
        Map<String, String> erros = new LinkedHashMap<>();
        int idLivro = validarId(id, erros);
        validarDados(formulario, erros);
        if (!erros.isEmpty()) {
            resposta.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return exibirFormulario(model, formulario, erros, false);
        }
        try {
            catalogo.cadastrar(idLivro, titulo, autor, categoria);
            redirecionamento.addFlashAttribute("sucesso", "Livro cadastrado com sucesso.");
            return "redirect:/";
        } catch (IllegalArgumentException e) {
            resposta.setStatus(HttpServletResponse.SC_CONFLICT);
            return exibirFormulario(model, formulario, Map.of("id", e.getMessage()), false);
        } catch (FalhaArmazenamento e) {
            resposta.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            model.addAttribute("erroGeral", "Não foi possível salvar o livro. Tente novamente.");
            return exibirFormulario(model, formulario, Map.of(), false);
        }
    }

    @GetMapping("/livros/{id}/editar")
    public String editar(@PathVariable("id") String id, Model model) {
        Livro livro = catalogo.buscar(DadosCadastro.converterId(id));
        FormularioLivro formulario = new FormularioLivro(Integer.toString(livro.getId()),
                livro.getTitulo(), livro.getAutor(), livro.getCategoria());
        return exibirFormulario(model, formulario, Map.of(), true);
    }

    @PostMapping("/livros/{id}/editar")
    public String salvarEdicao(@PathVariable("id") String id,
                               @RequestParam(name = "titulo", defaultValue = "") String titulo,
                               @RequestParam(name = "autor", defaultValue = "") String autor,
                               @RequestParam(name = "categoria", defaultValue = "") String categoria,
                               Model model, RedirectAttributes redirecionamento, HttpServletResponse resposta) {
        int idLivro = DadosCadastro.converterId(id);
        FormularioLivro formulario = new FormularioLivro(Integer.toString(idLivro), titulo, autor, categoria);
        Map<String, String> erros = new LinkedHashMap<>();
        validarDados(formulario, erros);
        if (!erros.isEmpty()) {
            resposta.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return exibirFormulario(model, formulario, erros, true);
        }
        try {
            catalogo.editar(idLivro, titulo, autor, categoria);
            redirecionamento.addFlashAttribute("sucesso", "Livro atualizado com sucesso.");
            return "redirect:/";
        } catch (FalhaArmazenamento e) {
            resposta.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            model.addAttribute("erroGeral", "Não foi possível atualizar o livro. Tente novamente.");
            return exibirFormulario(model, formulario, Map.of(), true);
        }
    }

    @GetMapping("/livros/{id}/excluir")
    public String confirmarExclusao(@PathVariable("id") String id, Model model, HttpServletResponse resposta) {
        Livro livro = catalogo.buscar(DadosCadastro.converterId(id));
        if (livro.isEmprestado()) {
            resposta.setStatus(HttpServletResponse.SC_CONFLICT);
            model.addAttribute("erroGeral", "Devolva o livro antes de excluí-lo.");
        }
        model.addAttribute("livro", livro);
        return "livro-exclusao";
    }

    @PostMapping("/livros/{id}/excluir")
    public String excluir(@PathVariable("id") String id,
                          @RequestParam(name = "tituloConfirmado", defaultValue = "") String tituloConfirmado,
                          Model model, RedirectAttributes redirecionamento, HttpServletResponse resposta) {
        int idLivro = DadosCadastro.converterId(id);
        try {
            catalogo.excluir(idLivro, tituloConfirmado);
            redirecionamento.addFlashAttribute("sucesso", "Livro excluído com sucesso.");
            return "redirect:/";
        } catch (IllegalStateException e) {
            resposta.setStatus(HttpServletResponse.SC_CONFLICT);
            model.addAttribute("erroGeral", e.getMessage());
            model.addAttribute("livro", catalogo.buscar(idLivro));
            return "livro-exclusao";
        }
    }

    @ExceptionHandler(LivroNaoEncontrado.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String livroAusente(Model model) {
        model.addAttribute("mensagem", "Livro não encontrado. Volte ao catálogo para consultar os livros.");
        return "livro-erro";
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String identificadorInvalido(IllegalArgumentException e, Model model) {
        model.addAttribute("mensagem", e.getMessage());
        return "livro-erro";
    }

    @ExceptionHandler(FalhaArmazenamento.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public String falhaArmazenamento(Model model) {
        model.addAttribute("mensagem", "Não foi possível acessar o catálogo. Tente novamente.");
        return "livro-erro";
    }

    private static String exibirFormulario(Model model, FormularioLivro formulario, Map<String, String> erros,
                                           boolean edicao) {
        model.addAttribute("formulario", formulario);
        model.addAttribute("erros", erros);
        model.addAttribute("edicao", edicao);
        model.addAttribute("tituloPagina", edicao ? "Editar livro" : "Cadastrar livro");
        model.addAttribute("limiteTitulo", Livro.LIMITE_TITULO);
        model.addAttribute("limiteAutor", Livro.LIMITE_AUTOR);
        model.addAttribute("limiteCategoria", Livro.LIMITE_CATEGORIA);
        return "livro-formulario";
    }

    private static int validarId(String id, Map<String, String> erros) {
        try {
            return DadosCadastro.converterId(id);
        } catch (IllegalArgumentException e) {
            erros.put("id", e.getMessage());
            return 0;
        }
    }

    private static void validarDados(FormularioLivro formulario, Map<String, String> erros) {
        validarTexto(erros, "titulo", formulario.titulo(), "Título", Livro.LIMITE_TITULO);
        validarTexto(erros, "autor", formulario.autor(), "Autor", Livro.LIMITE_AUTOR);
        validarTexto(erros, "categoria", formulario.categoria(), "Categoria", Livro.LIMITE_CATEGORIA);
    }

    private static void validarTexto(Map<String, String> erros, String chave, String valor, String campo, int limite) {
        try {
            DadosCadastro.validarTexto(valor, campo, limite);
        } catch (IllegalArgumentException e) {
            erros.put(chave, e.getMessage());
        }
    }

    public record FormularioLivro(String id, String titulo, String autor, String categoria) { }
}
