<script setup lang="ts">
useHead({ title: 'Cadastrar livro' })
</script>

<template>
  <section class="conteudo-formulario">
    <NuxtLink class="voltar" to="/">Voltar ao catálogo</NuxtLink>
    <div class="titulo-pagina"><h1>Cadastrar livro</h1></div>
    <LivroFormulario />
  </section>
</template>
