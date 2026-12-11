export interface DadosLivro {
  titulo: string
  autor: string
  categoria: string
}

export interface Livro extends DadosLivro {
  id: string
  emprestado: boolean
}

export interface Leitor {
  id: number
  nome: string
}

export interface Emprestimo {
  id: string
  livroId: string
  tituloLivro: string
  leitor: Leitor
  retirada: string
  devolucao: string | null
}
