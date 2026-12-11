<script setup lang="ts">
const route = useRoute()
const aviso = useAvisoBiblioteca()

watch(() => route.path, caminho => {
  if (aviso.value?.caminho !== caminho) aviso.value = null
})
</script>

<template>
  <NuxtLoadingIndicator color="#2b7658" />
  <NuxtRouteAnnouncer />
  <a class="pular" href="#conteudo">Pular para o conteúdo</a>
  <header class="cabecalho">
    <div class="container cabecalho-interno">
      <NuxtLink class="marca" to="/">
        <span class="marca-icone" aria-hidden="true"><span /></span>
        Biblioteca
      </NuxtLink>
      <nav class="navegacao" aria-label="Navegação principal">
        <NuxtLink to="/" :aria-current="route.path === '/' || route.path.startsWith('/livros/') ? 'page' : undefined">
          Catálogo
        </NuxtLink>
        <NuxtLink to="/leitores">Leitores</NuxtLink>
        <NuxtLink to="/circulacao">Circulação</NuxtLink>
      </nav>
    </div>
  </header>
  <main id="conteudo" class="container conteudo" tabindex="-1">
    <p v-if="aviso?.caminho === route.path" class="aviso aviso-sucesso" role="status">{{ aviso.mensagem }}</p>
    <NuxtPage />
  </main>
</template>
