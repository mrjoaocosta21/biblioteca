import { definirApi } from '../utils/api-biblioteca.ts'

export default definirApi((_event, { catalogo }) => catalogo.listar())
