import { definirApi, lerDados } from '../utils/api-biblioteca.ts'

export default definirApi(async (event, { circulacao }) => {
  const leitor = circulacao.cadastrarLeitor(await lerDados(event))
  setResponseStatus(event, 201)
  return leitor
})
