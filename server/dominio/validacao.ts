import type { DadosLivro } from '../../shared/types/biblioteca.ts'
import { LIMITE_AUTOR, LIMITE_CATEGORIA, LIMITE_TITULO } from '../../shared/utils/limites.ts'

export class ErroBiblioteca extends Error {
  readonly status: 400 | 404 | 409
  readonly campo?: string

  constructor(status: 400 | 404 | 409, mensagem: string, campo?: string) {
    super(mensagem)
    this.status = status
    this.campo = campo
  }
}

export function validarIdNumerico(valor: unknown, campo: string): number {
  const id = typeof valor === 'number' || typeof valor === 'string' && /^[0-9]+$/.test(valor)
    ? Number(valor)
    : NaN

  if (!Number.isInteger(id) || id < 1 || id > 2_147_483_647) {
    throw new ErroBiblioteca(400, 'Informe um ID inteiro positivo de até 2.147.483.647.', campo)
  }
  return id
}

export function validarTexto(valor: unknown, campo: string, rotulo: string, limite = Infinity): string {
  if (typeof valor !== 'string' || !valor.trim()) {
    throw new ErroBiblioteca(400, `${rotulo} não pode ficar vazio.`, campo)
  }
  if (/[\u0000-\u001f\u007f-\u009f]/u.test(valor)) {
    throw new ErroBiblioteca(400, `${rotulo} contém caracteres de controle.`, campo)
  }
  const texto = valor.trim()
  if (texto.length > limite) {
    throw new ErroBiblioteca(400, `${rotulo} deve ter até ${limite} caracteres.`, campo)
  }
  return texto
}

export function validarDadosLivro(dados: Record<string, unknown>): DadosLivro {
  return {
    titulo: validarTexto(dados.titulo, 'titulo', 'Título', LIMITE_TITULO),
    autor: validarTexto(dados.autor, 'autor', 'Autor', LIMITE_AUTOR),
    categoria: validarTexto(dados.categoria, 'categoria', 'Categoria', LIMITE_CATEGORIA),
  }
}

export function validarReferenciaLivro(valor: unknown, campo = 'id'): string {
  return validarTexto(typeof valor === 'number' ? String(valor) : valor, campo, 'ID do livro')
}

export function idCanonico(id: string): string {
  return /^0+[0-9]+$/.test(id) ? id.replace(/^0+(?=\d)/, '') : id
}
