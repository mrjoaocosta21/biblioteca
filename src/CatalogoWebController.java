import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Adapta os formulários e as consultas web ao serviço de catálogo. */
@Controller
public final class CatalogoWebController {
    private final LivroServico catalogo;

    public CatalogoWebController(LivroServico catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping({"/", "/livros"})
    public String catalogo(@RequestParam(name = "id", defaultValue = "") String busca,
                            Model model, HttpServletResponse resposta) {
        boolean buscaAtiva = !busca.isBlank();
        model.addAttribute("busca", busca);
        model.addAttribute("buscaAtiva", buscaAtiva);
        List<Livro> livros = List.of();
        try {
            if (buscaAtiva) {
                int id = lerId(busca);
                try {
                    livros = List.of(catalogo.buscar(id));
                } catch (IllegalArgumentException e) {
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
        return exibirFormulario(model, new FormularioLivro("", "", "", ""), Map.of());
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
        validarTexto(erros, "titulo", titulo, "Título", Livro.LIMITE_TITULO);
        validarTexto(erros, "autor", autor, "Autor", Livro.LIMITE_AUTOR);
        validarTexto(erros, "categoria", categoria, "Categoria", Livro.LIMITE_CATEGORIA);
        if (!erros.isEmpty()) {
            resposta.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return exibirFormulario(model, formulario, erros);
        }
        try {
            catalogo.cadastrar(idLivro, titulo, autor, categoria);
            redirecionamento.addFlashAttribute("sucesso", "Livro cadastrado com sucesso.");
            return "redirect:/";
        } catch (IllegalArgumentException e) {
            resposta.setStatus(HttpServletResponse.SC_CONFLICT);
            return exibirFormulario(model, formulario, Map.of("id", e.getMessage()));
        } catch (FalhaArmazenamento e) {
            resposta.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            model.addAttribute("erroGeral", "Não foi possível salvar o livro. Tente novamente.");
            return exibirFormulario(model, formulario, Map.of());
        }
    }

    private static String exibirFormulario(Model model, FormularioLivro formulario, Map<String, String> erros) {
        model.addAttribute("formulario", formulario);
        model.addAttribute("erros", erros);
        model.addAttribute("limiteTitulo", Livro.LIMITE_TITULO);
        model.addAttribute("limiteAutor", Livro.LIMITE_AUTOR);
        model.addAttribute("limiteCategoria", Livro.LIMITE_CATEGORIA);
        return "livro-formulario";
    }

    private static int lerId(String id) {
        try {
            int valor = Integer.parseInt(id.strip());
            DadosCadastro.validarId(valor);
            return valor;
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Informe um ID inteiro positivo de até 2.147.483.647.", e);
        }
    }

    private static int validarId(String id, Map<String, String> erros) {
        try {
            return lerId(id);
        } catch (IllegalArgumentException e) {
            erros.put("id", e.getMessage());
            return 0;
        }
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
