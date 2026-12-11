export interface ErroApi {
  mensagem: string
  campo?: string
  status?: number
}

export function erroApi(erro: unknown, mensagemPadrao: string): ErroApi {
  const resposta = erro as { statusCode?: number, data?: { data?: Partial<ErroApi> } } | null
  return {
    mensagem: resposta?.data?.data?.mensagem ?? mensagemPadrao,
    campo: resposta?.data?.data?.campo,
    status: resposta?.statusCode,
  }
}
