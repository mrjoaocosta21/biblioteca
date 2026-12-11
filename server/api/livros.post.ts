import { definirApi, lerDados } from '../utils/api-biblioteca.ts'

export default definirApi(async (event, { catalogo }) => {
  const livro = catalogo.cadastrar(await lerDados(event))
  setResponseStatus(event, 201)
  return livro
})
