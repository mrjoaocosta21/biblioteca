document.querySelector("[data-focar]")?.focus();

const formulario = document.querySelector("[data-envio]");
if (formulario) {
    const salvar = formulario.querySelector("[data-salvar]");
    const progresso = formulario.querySelector("[data-progresso]");
    const rotulo = salvar.textContent;

    formulario.addEventListener("submit", () => {
        salvar.disabled = true;
        salvar.textContent = "Salvando…";
        progresso.textContent = "Salvando livro.";
    });

    window.addEventListener("pageshow", () => {
        salvar.disabled = false;
        salvar.textContent = rotulo;
        progresso.textContent = "";
    });
}
