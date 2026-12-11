import { definirApi } from '../utils/api-biblioteca.ts'

export default definirApi((event, { catalogo }) => catalogo.buscar(getQuery(event).id))
