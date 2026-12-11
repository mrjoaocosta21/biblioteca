<script setup lang="ts">
defineProps<{
  rotulo: string
  erro?: string
  limite?: number
  numerico?: boolean
  somenteLeitura?: boolean
  opcional?: boolean
}>()

const valor = defineModel<string>({ required: true })
const id = useId()
</script>

<template>
  <div>
    <label :for="id">{{ rotulo }}</label>
    <input
      :id="id" v-model="valor" type="text" :required="!opcional && !somenteLeitura"
      :maxlength="limite" :inputmode="numerico ? 'numeric' : undefined"
      :pattern="numerico ? '[0-9]+' : undefined" :readonly="somenteLeitura"
      :aria-invalid="erro ? 'true' : undefined" :aria-describedby="erro ? `${id}-erro` : undefined"
    >
    <p v-if="erro" :id="`${id}-erro`" class="erro-campo">{{ erro }}</p>
  </div>
</template>
