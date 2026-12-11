import { isError, type H3Event } from 'h3'
import { criarBiblioteca } from '../biblioteca.ts'
import { ErroBiblioteca } from '../dominio/validacao.ts'

type Biblioteca = ReturnType<typeof criarBiblioteca>
let biblioteca: Biblioteca | undefined

export function fecharBiblioteca() {
  biblioteca?.fechar()
  biblioteca = undefined
}

export function definirApi<T>(operacao: (event: H3Event, biblioteca: Biblioteca) => T | Promise<T>) {
  return defineEventHandler(async (event) => {
    setResponseHeader(event, 'Cache-Control', 'no-store')
    try {
      if (!biblioteca?.aberta()) {
        biblioteca = criarBiblioteca(useRuntimeConfig(event).bibliotecaBanco)
      }
      return await operacao(event, biblioteca)
    } catch (erro) {
      if (erro instanceof ErroBiblioteca) {
        throw createError({
          statusCode: erro.status,
          data: { mensagem: erro.message, campo: erro.campo },
        })
      }
      if (isError(erro)) throw erro
      if (erro instanceof Error && 'errcode' in erro) {
        console.error('Falha SQLite na biblioteca.', erro)
        throw createError({ statusCode: 503, data: { mensagem: 'Não foi possível acessar o acervo. Tente novamente.' } })
      }
      console.error('Falha na API da biblioteca.', erro)
      throw createError({ statusCode: 500, data: { mensagem: 'Não foi possível concluir a operação.' } })
    }
  })
}

export async function lerDados(event: H3Event): Promise<Record<string, unknown>> {
  const tipo = getRequestHeader(event, 'content-type')?.split(';')[0]?.trim().toLowerCase()
  const origem = getRequestHeader(event, 'origin')
  if (origem && origem !== getRequestURL(event).origin) {
    throw createError({ statusCode: 403, data: { mensagem: 'Use a aplicação da biblioteca para fazer alterações.' } })
  }
  if (tipo !== 'application/json') {
    throw createError({ statusCode: 415, data: { mensagem: 'Envie os dados em JSON.' } })
  }
  const dados = await readBody<unknown>(event)
  if (!dados || typeof dados !== 'object' || Array.isArray(dados)) {
    throw new ErroBiblioteca(400, 'Informe os dados da operação.')
  }
  return dados as Record<string, unknown>
}
