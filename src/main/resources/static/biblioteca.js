document.querySelector("[data-focar]")?.focus();

const formulario = document.querySelector("[data-envio]");
if (formulario) {
    const enviar = formulario.querySelector("[data-enviar]");
    const progresso = formulario.querySelector("[data-progresso]");
    const rotulo = enviar.textContent;

    formulario.addEventListener("submit", () => {
        enviar.disabled = true;
        enviar.textContent = enviar.dataset.pendente;
        progresso.textContent = enviar.dataset.pendente;
    });

    window.addEventListener("pageshow", () => {
        enviar.disabled = false;
        enviar.textContent = rotulo;
        progresso.textContent = "";
    });
}
